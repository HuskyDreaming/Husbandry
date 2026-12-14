package com.huskydreaming.husbandry.core.service.livestock;

import lombok.experimental.UtilityClass;

/** The ids of the rare traits, one for each species Husbandry keeps. */
@UtilityClass
public class RareTraits {

    /** A cow's: its milk fills hunger. */
    public static final String RICH_MILK = "rich_milk";
    /** A sheep's: shearing it sometimes also gives gold nuggets. */
    public static final String GOLDEN_FLEECE = "golden_fleece";
    /** A pig's: it digs up mushrooms, and now and then treasure. */
    public static final String TRUFFLE_SNOUT = "truffle_snout";
    /** A chicken's: it sometimes lays two eggs at once, and its eggs hatch more chicks. */
    public static final String DOUBLE_YOLK = "double_yolk";
    /** A goat's: it never takes fall damage, and regrows the horns it sheds. */
    public static final String SURE_FOOT = "sure_foot";
    /** A rabbit's: it drops a rabbit's foot far more often. */
    public static final String LUCKY_FOOT = "lucky_foot";
}
