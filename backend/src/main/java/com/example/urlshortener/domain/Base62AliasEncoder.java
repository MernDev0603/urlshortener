package com.example.urlshortener.domain;

/**
 * Encodes a strictly-positive numeric id into a base62 {@link Alias}.
 *
 * <p>The encoding is a bijection onto the set of non-empty base62 strings,
 * so two distinct ids always produce two distinct aliases. Combined with a
 * monotonic id source (a database sequence), this removes the possibility
 * of "random collision" between auto-generated aliases entirely.
 */
public class Base62AliasEncoder {

    private static final char[] BASE62 = (
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            "abcdefghijklmnopqrstuvwxyz" +
            "0123456789").toCharArray();

    private static final int BASE = BASE62.length;

    public Alias encode(long id) {
        if (id < 0) {
            throw new IllegalArgumentException("id must be non-negative, was " + id);
        }
        if (id == 0) {
            return Alias.of(String.valueOf(BASE62[0]));
        }
        StringBuilder sb = new StringBuilder();
        long remaining = id;
        while (remaining > 0) {
            sb.append(BASE62[(int) (remaining % BASE)]);
            remaining /= BASE;
        }
        return Alias.of(sb.reverse().toString());
    }
}
