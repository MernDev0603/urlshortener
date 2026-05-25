-- The application service drives id allocation explicitly via this sequence
-- (see ShortUrlRepository.nextAliasId), so each shortened URL has a stable,
-- monotonic numeric id that the base62 encoder turns into a unique alias.
-- IF NOT EXISTS keeps this safe under ddl-auto=update across restarts.
CREATE SEQUENCE IF NOT EXISTS short_url_id_seq
    START WITH 1
    INCREMENT BY 1;
