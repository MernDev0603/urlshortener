package com.example.urlshortener.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface ShortUrlRepository extends JpaRepository<ShortUrlEntity, Long> {

    Optional<ShortUrlEntity> findByAlias(String alias);

    boolean existsByAlias(String alias);

    @Modifying
    @Transactional
    long deleteByAlias(String alias);

    /**
     * Returns the oldest entry pointing at {@code fullUrl}, if any.
     *
     * <p>Used by the application service for step 2 of the shorten flow:
     * if the same long URL has already been shortened (without a custom
     * alias), we return the existing alias rather than minting a new one.
     */
    Optional<ShortUrlEntity> findFirstByFullUrlOrderByCreatedAtAsc(String fullUrl);

    /**
     * Returns the next value from the {@code short_url_id_seq} sequence.
     *
     * <p>This is the deterministic, monotonic source the service feeds into
     * the base62 encoder. Two distinct calls return two distinct values, so
     * two distinct calls produce two distinct aliases.
     */
    @Query(value = "SELECT nextval('short_url_id_seq')", nativeQuery = true)
    long nextAliasId();
}
