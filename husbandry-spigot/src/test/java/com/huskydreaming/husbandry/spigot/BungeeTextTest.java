package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.KeybindComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.junit.jupiter.api.Test;

/** Paper, which these tests run on, deprecates BungeeCord's text, which is what Spigot sends. */
@SuppressWarnings("deprecation")
class BungeeTextTest {

    @Test
    void keepsTheWordsColorsAndStyles() {
        var text = Component.text("Farmer's ", NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text("Ledger", TextColor.color(0x12AB34)).decoration(TextDecoration.ITALIC, false));

        var converted = BungeeText.of(text);

        assertThat(converted).isInstanceOf(TextComponent.class);
        assertThat(((TextComponent) converted).getText()).isEqualTo("Farmer's ");
        assertThat(converted.getColorRaw()).isEqualTo(ChatColor.GOLD);
        assertThat(converted.isBoldRaw()).isTrue();
        assertThat(converted.isItalicRaw()).as("not set, so taken from the text it is in").isNull();
        var child = converted.getExtra().getFirst();
        assertThat(child.getColorRaw()).isEqualTo(ChatColor.of("#12AB34"));
        assertThat(child.isItalicRaw()).isFalse();
        assertThat(BungeeText.plain(text)).isEqualTo("Farmer's Ledger");
    }

    @Test
    void everyNamedColorKeepsItsName() {
        for (var color : NamedTextColor.NAMES.values()) {
            var converted = BungeeText.of(Component.text("x", color));

            assertThat(converted.getColorRaw().getName()).isEqualTo(NamedTextColor.NAMES.key(color));
        }
    }

    @Test
    void theGamesOwnWordsStayKeysForThePlayersGameToPutIn() {
        var wheat = Component.translatable().key("item.minecraft.wheat").fallback("Wheat")
                .arguments(Component.text("3")).build();

        var converted = BungeeText.of(wheat);

        assertThat(converted).isInstanceOf(TranslatableComponent.class);
        var translatable = (TranslatableComponent) converted;
        assertThat(translatable.getTranslate()).isEqualTo("item.minecraft.wheat");
        assertThat(translatable.getFallback()).isEqualTo("Wheat");
        assertThat(translatable.getWith()).hasSize(1);
        assertThat(translatable.getWith().getFirst().toPlainText()).isEqualTo("3");
    }

    @Test
    void keysOnTheKeyboardStayKeys() {
        var converted = BungeeText.of(Component.keybind("key.use"));

        assertThat(converted).isInstanceOf(KeybindComponent.class);
        assertThat(((KeybindComponent) converted).getKeybind()).isEqualTo("key.use");
    }

    @Test
    void keepsTheFontAndWhatShiftClickingInserts() {
        var text = Component.text("a").font(Key.key("minecraft", "uniform")).insertion("seeds");

        var converted = BungeeText.of(text);

        assertThat(converted.getFontRaw()).isEqualTo("minecraft:uniform");
        assertThat(converted.getInsertion()).isEqualTo("seeds");
    }

    @Test
    void legacyTextHasSectionSignCodes() {
        var text = Component.text("Ledger", NamedTextColor.GOLD);

        assertThat(BungeeText.legacy(text)).contains("§6").endsWith("Ledger");
    }
}
