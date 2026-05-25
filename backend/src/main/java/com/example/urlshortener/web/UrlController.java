package com.example.urlshortener.web;

import com.example.urlshortener.application.ShortUrlService;
import com.example.urlshortener.config.AppProperties;
import com.example.urlshortener.domain.Alias;
import com.example.urlshortener.domain.FullUrl;
import com.example.urlshortener.persistence.ShortUrlEntity;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
public class UrlController {

    private final ShortUrlService service;
    private final AppProperties properties;

    public UrlController(ShortUrlService service, AppProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @PostMapping("/shorten")
    public ResponseEntity<ShortenResponse> shorten(@Valid @RequestBody ShortenRequest request) {
        FullUrl fullUrl = FullUrl.of(request.fullUrl());
        Optional<Alias> customAlias = Optional.ofNullable(request.customAlias())
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Alias::of);

        ShortUrlEntity saved = service.shorten(fullUrl, customAlias);

        ShortenResponse body = new ShortenResponse(properties.buildShortUrl(saved.getAlias()));
        return ResponseEntity.status(201).body(body);
    }

    @GetMapping("/{alias}")
    public ResponseEntity<Void> redirect(@PathVariable("alias") String alias) {
        Alias parsed = Alias.of(alias);
        return service.findByAlias(parsed)
                .map(entity -> ResponseEntity.status(302)
                        .header(HttpHeaders.LOCATION, entity.getFullUrl())
                        .<Void>build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{alias}")
    public ResponseEntity<Void> delete(@PathVariable("alias") String alias) {
        Alias parsed = Alias.of(alias);
        boolean deleted = service.deleteByAlias(parsed);
        return deleted
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/urls")
    public List<ShortUrlResponse> list() {
        return service.findAll().stream()
                .map(entity -> ShortUrlResponse.from(entity, properties))
                .toList();
    }
}
