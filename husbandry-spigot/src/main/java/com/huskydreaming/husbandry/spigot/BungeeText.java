package com.huskydreaming.husbandry.spigot;

import java.awt.Color;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.KeybindComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import org.jspecify.annotations.Nullable;

/**
 * Turns Adventure's text, which Husbandry's words are written in, into BungeeCord's, which Spigot sends. It keeps the
 * words, the game's own translated names, colors and styles. Clicks and hovers have nothing to do in Husbandry's text,
 * so they are left out.
 */
@UtilityClass
public class BungeeText {

    /** The text, with its children, as one BungeeCord component. */
    public static BaseComponent of(Component text) {
        var converted = switch (text) {
            case TextComponent words -> new net.md_5.bungee.api.chat.TextComponent(words.content());
            case TranslatableComponent translatable -> translatable(translatable);
            case KeybindComponent keybind -> new net.md_5.bungee.api.chat.KeybindComponent(keybind.keybind());
            // Scores, selectors and the like name things only the server can fill in, which Husbandry never sends.
            default -> new net.md_5.bungee.api.chat.TextComponent();
        };
        style(converted, text);
        text.children().forEach(child -> converted.addExtra(of(child)));
        return converted;
    }

    /** The text as an item's name or lore holds it on Spigot: with § codes for its colors and styles. */
    public static String legacy(Component text) {
        return of(text).toLegacyText();
    }

    /** The words alone, without colors or styles. */
    public static String plain(Component text) {
        return of(text).toPlainText();
    }

    private static BaseComponent translatable(TranslatableComponent text) {
        var arguments = text.arguments().stream().map(TranslationArgument::asComponent).map(BungeeText::of).toArray();
        var converted = new net.md_5.bungee.api.chat.TranslatableComponent(text.key(), arguments);
        converted.setFallback(text.fallback());
        return converted;
    }

    private static void style(BaseComponent converted, Component text) {
        var color = text.color();
        if (color != null) {
            converted.setColor(color(color));
        }
        var shadow = text.shadowColor();
        if (shadow != null) {
            converted.setShadowColor(new Color(shadow.value(), true));
        }
        converted.setBold(state(text, TextDecoration.BOLD));
        converted.setItalic(state(text, TextDecoration.ITALIC));
        converted.setUnderlined(state(text, TextDecoration.UNDERLINED));
        converted.setStrikethrough(state(text, TextDecoration.STRIKETHROUGH));
        converted.setObfuscated(state(text, TextDecoration.OBFUSCATED));
        var font = text.font();
        if (font != null) {
            converted.setFont(font.asString());
        }
        converted.setInsertion(text.insertion());
    }

    /** One of the game's 16 named colors by its name, which old clients and § codes know, or else by its hex code. */
    private static ChatColor color(TextColor color) {
        if (color instanceof NamedTextColor named) {
            return ChatColor.of(NamedTextColor.NAMES.keyOrThrow(named).toUpperCase(Locale.ROOT));
        }
        return ChatColor.of(color.asHexString());
    }

    /** True or false where the text sets the style, and null where it takes it from the text it is in. */
    private static @Nullable Boolean state(Component text, TextDecoration decoration) {
        return switch (text.decoration(decoration)) {
            case TRUE -> true;
            case FALSE -> false;
            case NOT_SET -> null;
        };
    }
}
