package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.Genome;

/** What the Ledger tells a player about an animal's rare trait, without showing genes. */
public enum RareTraitState {

    /** It doesn't carry the trait. The Ledger says nothing. */
    NONE,

    /** It carries a hidden copy on one of its two X or Z chromosomes, so its young may show the trait. */
    CARRIED,

    /** Every X or Z chromosome it has carries the trait, so the trait shows. */
    SHOWN;

    /** The state of the rare trait in this genome, for an animal with this many X or Z chromosomes. */
    public static RareTraitState of(Genome genome, String rareTrait, int chromosomes) {
        if (genome.shows(rareTrait, chromosomes)) {
            return SHOWN;
        }
        return genome.carries(rareTrait) ? CARRIED : NONE;
    }
}
