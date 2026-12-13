package com.huskydreaming.husbandry.api.model.studbook;

/** How an animal left the world. */
public enum DeathCause {

    /** Killed by a player. */
    PLAYER,

    /** Killed by another mob. */
    MOB,

    /** Killed by the world: falling, fire, drowning, suffocation and so on. */
    ENVIRONMENT,

    /** Taken out of the world without dying, for example by a command or another plugin. */
    REMOVED,

    /** The cause wasn't recorded. */
    UNKNOWN
}
