package com.huskydreaming.husbandry.core.database;

import java.time.Duration;
import java.util.Objects;
import lombok.With;

/**
 * How many connections Husbandry keeps open to a MySQL, MariaDB or PostgreSQL database. SQLite always uses one.
 *
 * <p>Husbandry writes in the background, one change at a time, so a few connections are plenty.
 *
 * @param maximumSize       the most connections open at once
 * @param minimumIdle       how many to keep open while unused
 * @param connectionTimeout how long to wait for a free connection before giving up
 * @param maxLifetime       how long a connection is used before it's replaced. Keep it a little shorter than the
 *                          database's own limit, such as MySQL's {@code wait_timeout}. 0 keeps connections forever.
 */
@With
public record PoolSettings(int maximumSize, int minimumIdle, Duration connectionTimeout, Duration maxLifetime) {

    // HikariCP's own lower limits. Declared before DEFAULT, which is checked against them.
    private static final Duration MIN_CONNECTION_TIMEOUT = Duration.ofMillis(250);
    private static final Duration MIN_LIFETIME = Duration.ofSeconds(30);

    public static final PoolSettings DEFAULT =
            new PoolSettings(4, 1, Duration.ofSeconds(30), Duration.ofMinutes(30));

    public PoolSettings {
        Objects.requireNonNull(connectionTimeout, "connectionTimeout");
        Objects.requireNonNull(maxLifetime, "maxLifetime");
        if (maximumSize < 1) {
            throw new IllegalArgumentException("The pool needs at least 1 connection, not " + maximumSize);
        }
        if (minimumIdle < 0 || minimumIdle > maximumSize) {
            throw new IllegalArgumentException(
                    "minimumIdle must be from 0 to maximumSize (" + maximumSize + "), not " + minimumIdle);
        }
        if (connectionTimeout.compareTo(MIN_CONNECTION_TIMEOUT) < 0) {
            throw new IllegalArgumentException("connectionTimeout must be at least 250 ms, not " + connectionTimeout);
        }
        if (!maxLifetime.isZero() && maxLifetime.compareTo(MIN_LIFETIME) < 0) {
            throw new IllegalArgumentException("maxLifetime must be 0 or at least 30 seconds, not " + maxLifetime);
        }
    }
}
