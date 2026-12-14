package com.huskydreaming.husbandry.bukkit.text;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** A star grade as players see it, such as ★★★☆☆ for 3 stars. */
@UtilityClass
public class Stars {

    private static final String STAR = "★";
    private static final String NO_STAR = "☆";

    /** A darker gold than Minecraft's, which is hard to read on a book's pale page. */
    private static final TextColor PAGE_STAR = TextColor.color(0xB07800);
    private static final TextColor PAGE_NO_STAR = NamedTextColor.GRAY;
    /** Minecraft's own gold reads best on an item's dark tooltip. */
    private static final TextColor ITEM_STAR = NamedTextColor.GOLD;
    private static final TextColor ITEM_NO_STAR = NamedTextColor.DARK_GRAY;

    /** The grade on a page of the Ledger. 0 shows no stars filled in. */
    public static Component onPage(int grade) {
        return of(grade, PAGE_STAR, PAGE_NO_STAR);
    }

    /** The grade on an item's tooltip. 0 shows no stars filled in. */
    public static Component onItem(int grade) {
        return of(grade, ITEM_STAR, ITEM_NO_STAR);
    }

    private static Component of(int grade, TextColor star, TextColor noStar) {
        var filled = Math.clamp(grade, 0, GenePair.MAX_GRADE);
        return Component.text()
                .append(Component.text(STAR.repeat(filled), star))
                .append(Component.text(NO_STAR.repeat(GenePair.MAX_GRADE - filled), noStar))
                .build();
    }
}
