package com.example.urlshortener.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ShortUrlRepositoryTest {

    @Autowired
    private ShortUrlRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void savesAndFindsByAlias() {
        repository.save(new ShortUrlEntity(1L, "hello", "https://example.com"));
        entityManager.flush();
        entityManager.clear();

        Optional<ShortUrlEntity> found = repository.findByAlias("hello");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(1L);
        assertThat(found.get().getAlias()).isEqualTo("hello");
        assertThat(found.get().getFullUrl()).isEqualTo("https://example.com");
    }

    @Test
    void rejectsDuplicateAlias() {
        repository.saveAndFlush(new ShortUrlEntity(10L, "taken", "https://first.com"));
        entityManager.clear();

        assertThatThrownBy(() ->
                repository.saveAndFlush(new ShortUrlEntity(11L, "taken", "https://second.com"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deleteByAliasRemovesTheRow() {
        repository.save(new ShortUrlEntity(20L, "temp", "https://example.com"));
        entityManager.flush();
        entityManager.clear();

        long deleted = repository.deleteByAlias("temp");
        entityManager.flush();

        assertThat(deleted).isEqualTo(1L);
        assertThat(repository.findByAlias("temp")).isEmpty();
    }

    @Test
    void deleteByMissingAliasReturnsZero() {
        long deleted = repository.deleteByAlias("does-not-exist");

        assertThat(deleted).isZero();
    }

    @Test
    void existsByAliasIsTrueOnlyForKnownAliases() {
        repository.save(new ShortUrlEntity(30L, "known", "https://example.com"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.existsByAlias("known")).isTrue();
        assertThat(repository.existsByAlias("unknown")).isFalse();
    }

    @Test
    void findsAllSavedUrls() {
        repository.save(new ShortUrlEntity(40L, "first", "https://first.com"));
        repository.save(new ShortUrlEntity(41L, "second", "https://second.com"));
        entityManager.flush();
        entityManager.clear();

        List<ShortUrlEntity> all = repository.findAll();

        assertThat(all).extracting(ShortUrlEntity::getAlias)
                .containsExactlyInAnyOrder("first", "second");
    }

    @Test
    void setsCreatedAtAutomaticallyOnInsert() {
        Instant before = Instant.now();
        ShortUrlEntity saved = repository.save(
                new ShortUrlEntity(50L, "with-timestamp", "https://example.com"));
        entityManager.flush();
        Instant after = Instant.now();

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getCreatedAt()).isBetween(before, after);
    }

    @Test
    void findsFirstByFullUrlReturnsEmptyWhenUrlAbsent() {
        assertThat(repository.findFirstByFullUrlOrderByCreatedAtAsc("https://nope.com"))
                .isEmpty();
    }

    @Test
    void findsFirstByFullUrlReturnsEntryWhenUrlPresent() {
        repository.save(new ShortUrlEntity(60L, "only", "https://example.com"));
        entityManager.flush();
        entityManager.clear();

        Optional<ShortUrlEntity> found =
                repository.findFirstByFullUrlOrderByCreatedAtAsc("https://example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getAlias()).isEqualTo("only");
    }

    @Test
    void findsFirstByFullUrlReturnsOldestWhenMultipleEntriesExist() throws InterruptedException {
        repository.saveAndFlush(new ShortUrlEntity(70L, "first", "https://dup.com"));
        Thread.sleep(10);
        repository.saveAndFlush(new ShortUrlEntity(71L, "second", "https://dup.com"));
        entityManager.clear();

        Optional<ShortUrlEntity> found =
                repository.findFirstByFullUrlOrderByCreatedAtAsc("https://dup.com");

        assertThat(found).isPresent();
        assertThat(found.get().getAlias()).isEqualTo("first");
    }

    @Test
    void nextAliasIdReturnsMonotonicallyIncreasingValues() {
        long first = repository.nextAliasId();
        long second = repository.nextAliasId();
        long third = repository.nextAliasId();

        assertThat(second).isGreaterThan(first);
        assertThat(third).isGreaterThan(second);
    }
}
