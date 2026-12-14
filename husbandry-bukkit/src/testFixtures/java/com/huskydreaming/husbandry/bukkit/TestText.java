package com.huskydreaming.husbandry.bukkit;

import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;

/** Reads text the way Paper hands it to a player, with Husbandry's words put in. */
@UtilityClass
public class TestText {

    /** The plain words an English-speaking player sees. */
    public static String english(Component text) {
        return in(Locale.US, text);
    }

    /** The plain words a player who speaks this language sees. */
    public static String in(Locale language, Component text) {
        return PlainTextComponentSerializer.plainText().serialize(GlobalTranslator.render(text, language));
    }
}
