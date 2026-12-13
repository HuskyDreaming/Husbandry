-- The studbook: a permanent record of every animal Husbandry has tracked, alive or dead.
-- Ids are UUID text. Times are milliseconds since 1970. grandparents is a comma-separated list of up to four ids.
-- Used by both MySQL and MariaDB.
CREATE TABLE {prefix}studbook (
    id           CHAR(36)     NOT NULL PRIMARY KEY,
    species      VARCHAR(64)  NOT NULL,
    name         VARCHAR(256),
    generation   INT          NOT NULL,
    born_at      BIGINT       NOT NULL,
    mother_id    CHAR(36),
    father_id    CHAR(36),
    grandparents VARCHAR(160) NOT NULL DEFAULT '',
    genome       VARCHAR(512) NOT NULL,
    died_at      BIGINT,
    death_cause  VARCHAR(32),
    INDEX {prefix}studbook_mother (mother_id),
    INDEX {prefix}studbook_father (father_id),
    CONSTRAINT {prefix}studbook_parents CHECK ((mother_id IS NULL) = (father_id IS NULL)),
    CONSTRAINT {prefix}studbook_death CHECK ((died_at IS NULL) = (death_cause IS NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
