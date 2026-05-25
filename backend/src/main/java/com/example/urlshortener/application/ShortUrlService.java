package com.example.urlshortener.application;

import com.example.urlshortener.domain.Alias;
import com.example.urlshortener.domain.Base62AliasEncoder;
import com.example.urlshortener.domain.FullUrl;
import com.example.urlshortener.persistence.ShortUrlEntity;
import com.example.urlshortener.persistence.ShortUrlRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implements the shorten flow from the design diagram:
 *
 * <pre>
 *  1. input: longURL
 *  2. longURL in DB?  ─yes─►  3. return existing shortURL
 *           │ no
 *           ▼
 *  4. generate a new ID (DB sequence)
 *  5. convert ID to shortURL (base62)
 *  6. save (ID, shortURL, longURL) in DB
 * </pre>
 *
 * <p>The sequence + bijective base62 encoding rule out random collisions
 * between auto-generated aliases entirely. Custom aliases share the same
 * column and are still validated against the unique index.
 */
public class ShortUrlService {

    private final ShortUrlRepository repository;
    private final Base62AliasEncoder encoder;

    public ShortUrlService(ShortUrlRepository repository, Base62AliasEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Transactional
    public ShortUrlEntity shorten(FullUrl fullUrl, Optional<Alias> customAlias) {
        if (customAlias.isPresent()) {
            return shortenWithCustomAlias(fullUrl, customAlias.get());
        }
        return shortenWithGeneratedAlias(fullUrl);
    }

    private ShortUrlEntity shortenWithGeneratedAlias(FullUrl fullUrl) {
        // Step 2-3: long URL already shortened? Return the existing entry.
        Optional<ShortUrlEntity> existing =
                repository.findFirstByFullUrlOrderByCreatedAtAsc(fullUrl.value());
        if (existing.isPresent()) {
            return existing.get();
        }

        // Step 4-6: pull the next id, encode it, persist.
        IdAlias minted = nextAvailableAlias(repository.nextAliasId());
        return repository.save(new ShortUrlEntity(
                minted.id(), minted.alias().value(), fullUrl.value()));
    }

    private ShortUrlEntity shortenWithCustomAlias(FullUrl fullUrl, Alias alias) {
        if (repository.existsByAlias(alias.value())) {
            throw new AliasAlreadyTakenException(alias);
        }
        // Custom-alias rows still need a primary key. We borrow the same
        // sequence so every row has a stable monotonic id.
        long id = repository.nextAliasId();
        return repository.save(new ShortUrlEntity(id, alias.value(), fullUrl.value()));
    }

    /**
     * Encodes {@code id} to a base62 alias. If the encoded value happens to
     * collide with an alias the user reserved as a custom alias (or with a
     * value that fails alias validation, e.g. a reserved word), we skip
     * forward in the sequence until we find a free slot. Each {@code nextId}
     * call is unique, so the loop is bounded.
     */
    private IdAlias nextAvailableAlias(long startId) {
        long id = startId;
        while (true) {
            try {
                Alias candidate = encoder.encode(id);
                if (!repository.existsByAlias(candidate.value())) {
                    return new IdAlias(id, candidate);
                }
            } catch (IllegalArgumentException ignored) {
                // Encoded value violates Alias rules (e.g. equals a reserved word);
                // try the next id.
            }
            id = repository.nextAliasId();
        }
    }

    @Transactional(readOnly = true)
    public Optional<ShortUrlEntity> findByAlias(Alias alias) {
        return repository.findByAlias(alias.value());
    }

    @Transactional(readOnly = true)
    public List<ShortUrlEntity> findAll() {
        return repository.findAll();
    }

    @Transactional
    public boolean deleteByAlias(Alias alias) {
        return repository.deleteByAlias(alias.value()) > 0;
    }

    private record IdAlias(long id, Alias alias) {
    }
}
