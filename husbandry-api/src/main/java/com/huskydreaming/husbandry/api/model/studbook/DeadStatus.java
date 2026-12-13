package com.huskydreaming.husbandry.api.model.studbook;

import java.time.Instant;
import java.util.Objects;

/** The status of an animal that has died. Its studbook entry is kept, so its descendants still know it. */
public record DeadStatus(Instant diedAt, DeathCause cause) implements LifeStatus {

    public DeadStatus {
        Objects.requireNonNull(diedAt, "diedAt");
        Objects.requireNonNull(cause, "cause");
    }
}
