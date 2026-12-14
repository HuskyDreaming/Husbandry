package com.huskydreaming.husbandry.api.model.genetics;

/**
 * The chromosomes that set a species' sex. One sex has two copies of a shared sex chromosome, X or Z. The other has one
 * copy, and a small chromosome of its own, Y or W, in place of the second.
 *
 * <p>A species' rare trait is on the X or Z chromosome, and shows when every copy an animal has carries it. So the sex
 * with one copy shows the trait as soon as it inherits it, while the sex with two needs it on both and otherwise only
 * carries it.
 */
public enum SexChromosomes {

    /** As in mammals: females are XX and males are XY. */
    XY(Sex.FEMALE),
    /** As in birds: males are ZZ and females are ZW. */
    ZW(Sex.MALE);

    private final Sex paired;

    SexChromosomes(Sex paired) {
        this.paired = paired;
    }

    /** How many X or Z chromosomes an animal of this sex has: 2 for the sex with a pair, 1 for the other. */
    public int copies(Sex sex) {
        return sex == paired ? 2 : 1;
    }
}
