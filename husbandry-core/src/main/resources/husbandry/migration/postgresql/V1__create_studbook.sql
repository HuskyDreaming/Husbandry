-- The studbook: a permanent record of every animal Husbandry has tracked, alive or dead.
-- Ids are UUID text. Times are milliseconds since 1970. grandparents is a comma-separated list of up to four ids.
CREATE TABLE {prefix}studbook (
    id           CHAR(36)     PRIMARY KEY,
    species      VARCHAR(64)  NOT NULL,
    name         VARCHAR(256),
    generation   INTEGER      NOT NULL,
    born_at      BIGINT       NOT NULL,
    mother_id    CHAR(36),
    father_id    CHAR(36),
    grandparents VARCHAR(160) NOT NULL DEFAULT '',
    genome       VARCHAR(512) NOT NULL,
    died_at      BIGINT,
    death_cause  VARCHAR(32),
    CHECK ((mother_id IS NULL) = (father_id IS NULL)),
    CHECK ((died_at IS NULL) = (death_cause IS NULL))
);

CREATE INDEX {prefix}studbook_mother ON {prefix}studbook (mother_id);
CREATE INDEX {prefix}studbook_father ON {prefix}studbook (father_id);
