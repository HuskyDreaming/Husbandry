package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.Genome;

/** What the Ledger tells a player about an animal's rare trait, without showing genes. */
public enum RareTraitState {

    /** It doesn't carry the trait. The Ledger says nothing. */
    NONE,

    /** It carries one hidden copy, so its young may show the trait. */
    CARRIED,

    /** It has two copies, so the trait shows. */
    SHOWN;

    /** The state for this many copies of the trait's gene. */
    public static RareTraitState of(int copies) {
        if (copies >= Genome.SHOWS) {
            return SHOWN;
        }
        return copies >= Genome.CARRIER ? CARRIED : NONE;
    }
}
