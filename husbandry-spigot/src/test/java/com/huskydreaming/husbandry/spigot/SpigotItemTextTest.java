package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Paper, which these tests run on, deprecates the plain strings Spigot keeps an item's text as. */
@SuppressWarnings("deprecation")
class SpigotItemTextTest {

    private static final String GERMAN = "de_de";
    private static final String LEDGER_IN_GERMAN = "Bauernbuch";
    private static final Component LEDGER = Text.onItem(TextKeys.LEDGER_NAME);

    private Languages languages;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        if (languages != null) {
            languages.close();
        }
        MockBukkit.unmock();
    }

    @Test
    void namesAnItemInTheServersLanguage() {
        languages = Languages.english();
        var meta = book();

        new SpigotItemText(Locale.US).name(meta, LEDGER);

        assertThat(ChatColor.stripColor(meta.getItemName())).isEqualTo(TestText.english(LEDGER));
    }

    @Test
    void aGermanServerNamesItInGerman() {
        languages = Languages.start(GERMAN, Map.of(GERMAN, Map.of(TextKeys.LEDGER_NAME, LEDGER_IN_GERMAN)));
        var meta = book();

        new SpigotItemText(languages.serverLocale()).name(meta, LEDGER);

        assertThat(ChatColor.stripColor(meta.getItemName())).isEqualTo(LEDGER_IN_GERMAN);
    }

    @Test
    void writesEachLineOfLore() {
        languages = Languages.english();
        var meta = book();

        new SpigotItemText(Locale.US).lore(meta, List.of(Component.text("one"), Component.text("two")));

        assertThat(meta.getLore()).extracting(ChatColor::stripColor).containsExactly("one", "two");
    }

    @Test
    void anItemIsNamedSoIfItHasTheSameWords() {
        languages = Languages.english();
        var text = new SpigotItemText(Locale.US);
        var meta = book();

        assertThat(text.isNamed(meta, LEDGER)).as("no name yet").isFalse();

        text.name(meta, LEDGER);
        assertThat(text.isNamed(meta, LEDGER)).isTrue();
        assertThat(text.isNamed(meta, Component.text("Another book"))).isFalse();
    }

    private static ItemMeta book() {
        return new ItemStack(Material.BOOK).getItemMeta();
    }
}
