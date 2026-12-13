package com.huskydreaming.husbandry.paper.text;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jspecify.annotations.Nullable;

/** Turns name tags into the plain text Husbandry stores. */
@UtilityClass
public class PlainNames {

    /** The name as plain text without surrounding spaces, or null if there is none or it is blank. */
    public static @Nullable String of(@Nullable Component name) {
        if (name == null) {
            return null;
        }
        var text = PlainTextComponentSerializer.plainText().serialize(name).strip();
        return text.isEmpty() ? null : text;
    }
}
