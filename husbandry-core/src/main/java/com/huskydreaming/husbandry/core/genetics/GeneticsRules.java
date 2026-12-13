package com.huskydreaming.husbandry.core.genetics;

import lombok.With;

/**
 * The chances behind inheritance. Each is from 0 (never) to 1 (always).
 *
 * @param mutationChance       how often an inherited gene copy shifts one grade up or down. This is how a line can
 *                             breed past the best genes its founders had.
 * @param closeKinPenalty      how often each copy drops a grade when the parents are {@link Kinship#CLOSE close kin}
 * @param distantKinPenalty    the same, when the parents are {@link Kinship#DISTANT distant kin}
 * @param founderCarrierChance how often a founder secretly carries its species' rare trait
 */
@With
public record GeneticsRules(
        double mutationChance, double closeKinPenalty, double distantKinPenalty, double founderCarrierChance) {

    /**
     * Careful breeding pays off over a few generations, no single birth is a jackpot, and breeding relatives is
     * clearly worse.
     */
    public static final GeneticsRules DEFAULT = new GeneticsRules(0.05, 0.5, 0.25, 0.1);

    public GeneticsRules {
        requireChance(mutationChance, "mutationChance");
        requireChance(closeKinPenalty, "closeKinPenalty");
        requireChance(distantKinPenalty, "distantKinPenalty");
        requireChance(founderCarrierChance, "founderCarrierChance");
    }

    private static void requireChance(double chance, String name) {
        if (!(chance >= 0 && chance <= 1)) {
            throw new IllegalArgumentException(name + " must be from 0 to 1, but was " + chance);
        }
    }
}
