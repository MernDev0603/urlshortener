package com.example.urlshortener.persistence;

import com.example.urlshortener.domain.Alias;
import com.example.urlshortener.domain.FullUrl;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

/**
 * One shortened URL.
 *
 * <p>The {@code id} is sourced from the {@code short_url_id_seq} sequence and
 * is the row's primary key. The {@code alias} (the public-facing path
 * segment) is a deterministic base62 encoding of {@code id} for
 * auto-generated aliases, or whatever the user requested for custom
 * aliases. Both columns are unique, but only the alias is exposed.
 */
@Entity
@Table(
        name = "short_urls",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_short_urls_alias", columnNames = "alias"))
public class ShortUrlEntity implements Persistable<Long> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "alias", length = Alias.MAX_LENGTH, nullable = false, updatable = false)
    private String alias;

    @Column(name = "full_url", length = FullUrl.MAX_LENGTH, nullable = false)
    private String fullUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ShortUrlEntity() {
    }

    public ShortUrlEntity(Long id, String alias, String fullUrl) {
        this.id = id;
        this.alias = alias;
        this.fullUrl = fullUrl;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    @Override
    @Transient
    public Long getId() {
        return id;
    }

    @Override
    @Transient
    public boolean isNew() {
        return createdAt == null;
    }

    public String getAlias() {
        return alias;
    }

    public String getFullUrl() {
        return fullUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
