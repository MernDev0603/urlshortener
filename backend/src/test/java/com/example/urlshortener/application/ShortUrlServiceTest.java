package com.example.urlshortener.application;

import com.example.urlshortener.domain.Alias;
import com.example.urlshortener.domain.Base62AliasEncoder;
import com.example.urlshortener.domain.FullUrl;
import com.example.urlshortener.persistence.ShortUrlEntity;
import com.example.urlshortener.persistence.ShortUrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private ShortUrlRepository repository;

    private final Base62AliasEncoder encoder = new Base62AliasEncoder();

    private ShortUrlService service;

    @BeforeEach
    void setUp() {
        service = new ShortUrlService(repository, encoder);
    }

    @Nested
    class ShortenWithCustomAlias {

        @Test
        void persistsEntityWithCustomAliasAndAllocatesAnId() {
            FullUrl url = FullUrl.of("https://example.com/foo");
            Alias alias = Alias.of("my-alias");
            when(repository.existsByAlias("my-alias")).thenReturn(false);
            when(repository.nextAliasId()).thenReturn(42L);
            when(repository.save(any(ShortUrlEntity.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            ShortUrlEntity result = service.shorten(url, Optional.of(alias));

            ArgumentCaptor<ShortUrlEntity> captor = ArgumentCaptor.forClass(ShortUrlEntity.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getId()).isEqualTo(42L);
            assertThat(captor.getValue().getAlias()).isEqualTo("my-alias");
            assertThat(captor.getValue().getFullUrl()).isEqualTo("https://example.com/foo");
            assertThat(result.getAlias()).isEqualTo("my-alias");
        }

        @Test
        void doesNotDeduplicateOnCustomAliasPath() {
            // The user explicitly asked for this alias even though the URL
            // is already shortened, so we must create a new entry (or fail
            // with AliasAlreadyTaken) rather than returning the existing
            // one. The dedup check (step 2 of the diagram) only fires on
            // the auto-generated alias path.
            FullUrl url = FullUrl.of("https://example.com");
            Alias alias = Alias.of("brand-new");
            when(repository.existsByAlias("brand-new")).thenReturn(false);
            when(repository.nextAliasId()).thenReturn(7L);
            when(repository.save(any(ShortUrlEntity.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            ShortUrlEntity result = service.shorten(url, Optional.of(alias));

            assertThat(result.getAlias()).isEqualTo("brand-new");
            verify(repository, never()).findFirstByFullUrlOrderByCreatedAtAsc(any());
            verify(repository).save(any());
        }

        @Test
        void throwsAliasAlreadyTakenWhenCustomAliasExists() {
            FullUrl url = FullUrl.of("https://example.com");
            Alias alias = Alias.of("taken");
            when(repository.existsByAlias("taken")).thenReturn(true);

            assertThatThrownBy(() -> service.shorten(url, Optional.of(alias)))
                    .isInstanceOf(AliasAlreadyTakenException.class)
                    .hasMessageContaining("taken");

            verify(repository, never()).save(any());
            verify(repository, never()).nextAliasId();
        }
    }

    @Nested
    class ShortenWithGeneratedAlias {

        @Test
        void encodesNextSequenceIdAsAliasAndPersists() {
            FullUrl url = FullUrl.of("https://example.com");
            when(repository.findFirstByFullUrlOrderByCreatedAtAsc("https://example.com"))
                    .thenReturn(Optional.empty());
            when(repository.nextAliasId()).thenReturn(1L);
            when(repository.existsByAlias("B")).thenReturn(false);
            when(repository.save(any(ShortUrlEntity.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            ShortUrlEntity result = service.shorten(url, Optional.empty());

            ArgumentCaptor<ShortUrlEntity> captor = ArgumentCaptor.forClass(ShortUrlEntity.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getId()).isEqualTo(1L);
            assertThat(captor.getValue().getAlias()).isEqualTo("B");
            assertThat(result.getFullUrl()).isEqualTo("https://example.com");
        }

        @Test
        void returnsExistingEntryWhenSameUrlIsShortenedTwice() {
            FullUrl url = FullUrl.of("https://example.com");
            ShortUrlEntity existing = new ShortUrlEntity(1L, "B", "https://example.com");
            when(repository.findFirstByFullUrlOrderByCreatedAtAsc("https://example.com"))
                    .thenReturn(Optional.of(existing));

            ShortUrlEntity result = service.shorten(url, Optional.empty());

            assertThat(result).isSameAs(existing);
            verify(repository, never()).nextAliasId();
            verify(repository, never()).save(any());
        }

        @Test
        void skipsIdsWhoseEncodingShadowsAnExistingCustomAlias() {
            // Sanity: the bijective encoding rules out auto-vs-auto
            // collisions; the only way the encoded alias can clash is if a
            // user previously claimed it as a custom alias. We just walk
            // forward in the sequence until we find a free slot.
            FullUrl url = FullUrl.of("https://example.com");
            when(repository.findFirstByFullUrlOrderByCreatedAtAsc("https://example.com"))
                    .thenReturn(Optional.empty());
            when(repository.nextAliasId())
                    .thenReturn(1L)   // -> "B" (taken)
                    .thenReturn(2L)   // -> "C" (taken)
                    .thenReturn(3L);  // -> "D" (free)
            when(repository.existsByAlias("B")).thenReturn(true);
            when(repository.existsByAlias("C")).thenReturn(true);
            when(repository.existsByAlias("D")).thenReturn(false);
            when(repository.save(any(ShortUrlEntity.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            ShortUrlEntity result = service.shorten(url, Optional.empty());

            assertThat(result.getAlias()).isEqualTo("D");
            assertThat(result.getId()).isEqualTo(3L);
            verify(repository, times(3)).nextAliasId();
        }
    }

    @Nested
    class FindByAlias {

        @Test
        void returnsEntityWhenPresent() {
            ShortUrlEntity entity = new ShortUrlEntity(1L, "hello", "https://example.com");
            when(repository.findByAlias("hello")).thenReturn(Optional.of(entity));

            assertThat(service.findByAlias(Alias.of("hello"))).contains(entity);
        }

        @Test
        void returnsEmptyWhenMissing() {
            when(repository.findByAlias("missing")).thenReturn(Optional.empty());

            assertThat(service.findByAlias(Alias.of("missing"))).isEmpty();
        }
    }

    @Nested
    class FindAll {

        @Test
        void returnsAllEntitiesFromRepository() {
            ShortUrlEntity a = new ShortUrlEntity(1L, "a", "https://a.com");
            ShortUrlEntity b = new ShortUrlEntity(2L, "b", "https://b.com");
            when(repository.findAll()).thenReturn(List.of(a, b));

            assertThat(service.findAll()).containsExactly(a, b);
        }
    }

    @Nested
    class Delete {

        @Test
        void returnsTrueWhenAliasWasDeleted() {
            when(repository.deleteByAlias("here")).thenReturn(1L);

            boolean deleted = service.deleteByAlias(Alias.of("here"));

            assertThat(deleted).isTrue();
        }

        @Test
        void returnsFalseWhenAliasMissing() {
            when(repository.deleteByAlias("gone")).thenReturn(0L);

            boolean deleted = service.deleteByAlias(Alias.of("gone"));

            assertThat(deleted).isFalse();
        }
    }
}
