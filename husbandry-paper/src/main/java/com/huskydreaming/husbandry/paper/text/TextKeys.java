package com.huskydreaming.husbandry.paper.text;

import lombok.experimental.UtilityClass;

/**
 * The keys of Husbandry's words in the language files, without {@link Text#PREFIX}, and the names of the tags in them
 * that Husbandry fills in. Every key here is in {@code lang/en_us.yml}.
 */
@UtilityClass
public class TextKeys {

    private static final String ITEMS = "items.";
    public static final String RICH_MILK_NAME = ITEMS + "rich-milk.name";
    public static final String RICH_MILK_LORE = ITEMS + "rich-milk.lore";
    public static final String DOUBLE_YOLK_EGG_LORE = ITEMS + "double-yolk-egg.lore";
}
