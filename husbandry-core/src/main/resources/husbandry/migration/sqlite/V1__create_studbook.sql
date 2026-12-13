-- The studbook: a permanent record of every animal Husbandry has tracked, alive or dead.
-- Ids are UUID text. Times are milliseconds since 1970. grandparents is a comma-separated list of ids.
CREATE TABLE {prefix}studbook (
    id           TEXT    PRIMARY KEY,
    species      TEXT    NOT NULL,
    name         TEXT,
    generation   INTEGER NOT NULL,
    born_at      INTEGER NOT NULL,
    mother_id    TEXT,
    father_id    TEXT,
    grandparents TEXT    NOT NULL DEFAULT '',
    genome       TEXT    NOT NULL,
    died_at      INTEGER,
    death_cause  TEXT,
    CHECK ((mother_id IS NULL) = (father_id IS NULL)),
    CHECK ((died_at IS NULL) = (death_cause IS NULL))
);

CREATE INDEX {prefix}studbook_mother ON {prefix}studbook (mother_id);
CREATE INDEX {prefix}studbook_father ON {prefix}studbook (father_id);
