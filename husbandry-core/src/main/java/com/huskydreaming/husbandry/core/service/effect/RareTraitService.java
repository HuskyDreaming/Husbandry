package com.huskydreaming.husbandry.core.service.effect;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.livestock.RareTraits;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.util.Optional;
import java.util.random.RandomGenerator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What the rare traits do in the world, for the animals that show them. An animal that only carries its rare trait,
 * or that Husbandry doesn't track, behaves as in vanilla. Reading an animal here never starts tracking it.
 */
@RequiredArgsConstructor
public final class RareTraitService {

    private final SpeciesCatalog catalog;
    private final LivestockService livestock;
    @Getter
    private final RareTraitRules rules;
    private final RandomGenerator random;

    /** Whether it shows this rare trait. */
    public boolean shows(AnimalHolder animal, String rareTrait) {
        if (!livestock.keeps(animal)) {
            return false;
        }
        return livestock.find(animal).map(found -> shows(found, rareTrait)).orElse(false);
    }

    /** Whether an animal with these genes shows this rare trait, for when its data has just been read anyway. */
    public boolean shows(Livestock animal, String rareTrait) {
        return catalog.find(animal.species())
                .map(species -> animal.genome().shows(rareTrait, species.chromosomes().copies(animal.sex())))
                .orElse(false);
    }

    /** Whether its milk is rich milk, which fills hunger. */
    public boolean givesRichMilk(AnimalHolder cow) {
        return shows(cow, RareTraits.RICH_MILK);
    }

    /** Rolls how many gold nuggets shearing it gives this time, besides its wool: none, most times. */
    public int goldNuggets(AnimalHolder sheep) {
        if (!shows(sheep, RareTraits.GOLDEN_FLEECE) || !roll(rules.goldenFleeceChance())) {
            return 0;
        }
        return 1 + random.nextInt(rules.goldNuggets());
    }

    /** Whether its eggs are double-yolked, and so hatch more chicks. */
    public boolean laysDoubleYolks(AnimalHolder hen) {
        return shows(hen, RareTraits.DOUBLE_YOLK);
    }

    /** Rolls whether it lays two eggs this time instead of one. */
    public boolean laysTwoEggs(AnimalHolder hen) {
        return laysDoubleYolks(hen) && roll(rules.doubleYolkChance());
    }

    /** Rolls whether a double-yolked egg hatches, where vanilla's own roll said this. */
    public boolean hatches(boolean vanillaHatches) {
        return vanillaHatches || roll(rules.hatchChance());
    }

    /** How many chicks a double-yolked egg hatches, where vanilla's own roll said this many. */
    public int chicks(int vanillaChicks) {
        return Math.max(vanillaChicks, rules.chicks());
    }

    /** Rolls whether it drops a rabbit's foot this time, when vanilla's own roll said it doesn't. */
    public boolean dropsLuckyFoot(AnimalHolder rabbit) {
        return shows(rabbit, RareTraits.LUCKY_FOOT) && roll(rules.luckyFootChance());
    }

    /** Whether it digs, so is worth checking on every {@link RareTraitRules#digInterval()}. */
    public boolean digs(Livestock pig) {
        return shows(pig, RareTraits.TRUFFLE_SNOUT);
    }

    /** Rolls what it digs up this time it tries, if anything. */
    public Optional<DigFind> dig(AnimalHolder pig) {
        if (!shows(pig, RareTraits.TRUFFLE_SNOUT) || !roll(rules.digChance())) {
            return Optional.empty();
        }
        if (roll(rules.treasureChance())) {
            return Optional.of(DigFind.TREASURE);
        }
        return Optional.of(random.nextBoolean() ? DigFind.BROWN_MUSHROOM : DigFind.RED_MUSHROOM);
    }

    /** Whether it never takes fall damage and regrows its horns. */
    public boolean isSureFooted(AnimalHolder goat) {
        return shows(goat, RareTraits.SURE_FOOT);
    }

    /** Whether an animal with these genes is sure-footed, for when its data has just been read anyway. */
    public boolean isSureFooted(Livestock goat) {
        return shows(goat, RareTraits.SURE_FOOT);
    }

    private boolean roll(double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }
}
