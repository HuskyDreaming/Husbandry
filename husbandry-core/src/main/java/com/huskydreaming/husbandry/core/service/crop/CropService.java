package com.huskydreaming.husbandry.core.service.crop;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import lombok.RequiredArgsConstructor;

/**
 * Looks after crop strains: starts new ones, carries them from seeds to crops and back to seeds, crosses neighbouring
 * strains, and says what a strain's star grades do. Seeds and crops without a strain behave as in vanilla.
 *
 * <p>Call it on the thread that owns the crop or the seeds' holder.
 */
@RequiredArgsConstructor
public final class CropService {

    /** A crop grows one stage each time vanilla grows it, unless its strain changes that. */
    private static final int VANILLA_STAGES = 1;
    /** A strain's yield never takes a harvest below this, when vanilla gives some. */
    private static final double FEWEST_FROM_STRAIN = 1;
    /** A crop whose harvest is also its seeds always gives this many, so it can be planted again. */
    private static final int FEWEST_TO_REPLANT = 1;

    private final CropStrainRepository strains;
    private final Inheritance inheritance;
    private final CropRules rules;
    private final RandomGenerator random;

    /** The strain of these seeds or this planted crop, or empty if it has none or has another crop's. */
    public Optional<CropStrain> find(CropHolder holder, String crop) {
        return strains.find(holder).filter(strain -> strain.crop().equals(crop));
    }

    /** A new strain with random genes, for the first crop planted from a stack of ordinary seeds. */
    public CropStrain found(String crop) {
        return new CropStrain(crop, inheritance.founderStrain());
    }

    /** Gives the seeds or planted crop this strain, in place of any it had. */
    public void give(CropHolder holder, CropStrain strain) {
        strains.save(holder, strain);
    }

    /** Takes a planted crop's strain away, once it is harvested or gone. */
    public void forget(CropHolder crop) {
        strains.delete(crop);
    }

    /**
     * The strain of the seeds a ripe crop gives. A neighbour of another strain of the same crop pollinates it, so its
     * seeds are a cross of the two; with several, one of them at random. Otherwise they are the crop's own strain, so a
     * field of one strain stays one strain and its seeds stack.
     *
     * @param neighbours the strains of the crops growing beside it
     */
    public CropStrain seeds(CropStrain crop, List<CropStrain> neighbours) {
        var pollinators = neighbours.stream()
                .filter(neighbour -> neighbour.crop().equals(crop.crop()))
                .filter(neighbour -> !neighbour.genome().equals(crop.genome()))
                .toList();
        if (pollinators.isEmpty()) {
            return crop;
        }
        var pollen = pollinators.get(random.nextInt(pollinators.size()));
        return crop.withGenome(inheritance.cross(crop.genome(), pollen.genome()));
    }

    /**
     * How much a ripe crop gives, where vanilla would give this much. Its strain's yield never takes it below 1 when
     * vanilla gives some, but worn soil can, so a crop in poor soil sometimes gives none of its harvest.
     *
     * @param strain  the crop's strain, or empty for a crop without one, which gives as in vanilla
     * @param soil    how much of its harvest the soil it grew in allows, as a share
     * @param replant whether the harvest is also the crop's seeds, as with carrots, so it always leaves one to plant
     */
    public int harvest(Optional<CropStrain> strain, double soil, int vanillaCount, boolean replant) {
        if (vanillaCount <= 0) {
            return vanillaCount;
        }
        double strained = strain.flatMap(crop -> grade(crop, Trait.YIELD))
                .map(grade -> Math.max(FEWEST_FROM_STRAIN, vanillaCount * rules.harvest(grade)))
                .orElse((double) vanillaCount);
        int count = scale(strained * soil);
        return replant ? Math.max(FEWEST_TO_REPLANT, count) : count;
    }

    /** How many stages a crop of this strain grows each time vanilla would grow it one. 0 holds it back this time. */
    public int growthStages(CropStrain strain) {
        return grade(strain, Trait.GROWTH)
                .map(grade -> scale(VANILLA_STAGES * rules.growthSpeed(grade)))
                .orElse(VANILLA_STAGES);
    }

    private static Optional<Integer> grade(CropStrain strain, Trait trait) {
        return strain.genome().gene(trait).map(GenePair::grade);
    }

    /** Rounds up or down at random, so that on average it comes out exactly. */
    private int scale(double amount) {
        int whole = (int) Math.floor(amount);
        return random.nextDouble() < amount - whole ? whole + 1 : whole;
    }
}
