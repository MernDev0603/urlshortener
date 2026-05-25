package com.example.urlshortener.web;

import com.example.urlshortener.config.AppProperties;
import com.example.urlshortener.persistence.ShortUrlEntity;

public record ShortUrlResponse(String alias, String fullUrl, String shortUrl) {

    public static ShortUrlResponse from(ShortUrlEntity entity, AppProperties properties) {
        return new ShortUrlResponse(
                entity.getAlias(),
                entity.getFullUrl(),
                properties.buildShortUrl(entity.getAlias()));
    }
}
