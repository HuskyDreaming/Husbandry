package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class SpigotMessagesTest {

    private static final String GERMAN = "de_de";
    private static final String DRY_IN_GERMAN = "Diesmal keine Milch.";

    private ServerMock server;
    private Languages languages;
    private final SpigotMessages messages = new SpigotMessages();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        languages = Languages.start(Languages.ENGLISH, Map.of(GERMAN, Map.of(TextKeys.MILKING_DRY, DRY_IN_GERMAN)));
    }

    @AfterEach
    void tearDown() {
        languages.close();
        MockBukkit.unmock();
    }

    @Test
    void putsInTheWordsOfThePlayersOwnLanguage() {
        var player = server.addPlayer();
        player.setLocale(Locale.GERMANY);

        messages.actionBar(player, Text.of(TextKeys.MILKING_DRY));

        assertThat(plain(player.nextComponentMessage())).isEqualTo(DRY_IN_GERMAN);
    }

    @Test
    void readsTheLanguageEachPlayersGameReports() {
        var player = server.addPlayer();

        player.setLocale(Locale.GERMANY);
        assertThat(SpigotMessages.localeOf(player)).isEqualTo(Locale.GERMANY);

        player.setLocale(Locale.US);
        assertThat(SpigotMessages.localeOf(player)).isEqualTo(Locale.US);
    }

    /** Paper, which these tests run on, deprecates BungeeCord's text, which is what Spigot sends. */
    @SuppressWarnings("deprecation")
    @Test
    void aBooksPagesHaveTheReadersWordsInThem() {
        var book = Book.book(Component.text("Ledger"), Component.text("Husbandry"),
                List.of(Text.of(TextKeys.MILKING_DRY), Component.text("Page two")));

        var pages = SpigotMessages.pages(book, Locale.GERMANY);

        assertThat(pages).hasSize(2);
        assertThat(pages.getFirst()[0].toPlainText()).isEqualTo(DRY_IN_GERMAN);
        assertThat(pages.get(1)[0].toPlainText()).isEqualTo("Page two");
    }

    @Test
    void aPlayerWhoseLanguageHusbandryHasntGotReadsTheServersLanguage() {
        var player = server.addPlayer();
        player.setLocale(Locale.JAPAN);

        messages.actionBar(player, Text.of(TextKeys.MILKING_DRY));

        assertThat(plain(player.nextComponentMessage())).isEqualTo("No milk this time.");
    }

    /** MockBukkit shows Spigot's messages as chat, without their colors here. */
    private static String plain(Component message) {
        return PlainTextComponentSerializer.plainText().serialize(message);
    }
}
