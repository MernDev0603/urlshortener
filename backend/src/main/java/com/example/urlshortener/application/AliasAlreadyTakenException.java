package com.example.urlshortener.application;

import com.example.urlshortener.domain.Alias;

public class AliasAlreadyTakenException extends RuntimeException {

    private final Alias alias;

    public AliasAlreadyTakenException(Alias alias) {
        super("Alias '" + alias.value() + "' is already taken");
        this.alias = alias;
    }

    public Alias alias() {
        return alias;
    }
}
