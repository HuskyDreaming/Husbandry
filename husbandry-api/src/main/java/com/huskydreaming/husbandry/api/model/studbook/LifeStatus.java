package com.huskydreaming.husbandry.api.model.studbook;

/** Whether an animal in the studbook is {@link AliveStatus alive}, or {@link DeadStatus dead} and how it died. */
public sealed interface LifeStatus permits AliveStatus, DeadStatus {

    /** The status every living animal shares. */
    AliveStatus ALIVE = new AliveStatus();

    default boolean isAlive() {
        return this instanceof AliveStatus;
    }
}
