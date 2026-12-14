package com.huskydreaming.husbandry.bukkit.text;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslationStore;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.slf4j.Logger;

/**
 * Husbandry's words in every language it has, handed to Adventure's global translator while Husbandry runs. Husbandry
 * sends its text as keys (see {@link Text}), and the words from each player's own Minecraft language are put in as it
 * reaches them: Paper does that itself, and on Spigot Husbandry does (see
 * {@link com.huskydreaming.husbandry.bukkit.server.Messages}). A player whose language Husbandry has only for another
 * country, such as de_at when there is only de_de, gets that one. A player whose language Husbandry hasn't got at all gets the
 * server's language, and English fills in anything the server's language leaves out.
 *
 * <p>Each language is a file in the {@value #FOLDER} folder, named after its code in Minecraft, such as
 * {@code de_de.yml}. Its words are MiniMessage, under keys such as {@code ledger.item.name}.
 */
public final class Languages implements AutoCloseable {

    /** The folder of language files, in Husbandry's own folder. */
    public static final String FOLDER = "lang";
    /** The language Husbandry comes with. */
    public static final String ENGLISH = "en_us";
    /** The end of every language file's name. */
    public static final String EXTENSION = ".yml";
    /** Where Husbandry keeps its English, in the plugin jar. */
    public static final String ENGLISH_RESOURCE = FOLDER + "/" + ENGLISH + EXTENSION;
    /** The setting in config.yml for the server's language. */
    public static final String CONFIG_LANGUAGE = "language";
    /** The setting in config.yml for whether players see their own language. */
    public static final String CONFIG_PLAYER_LANGUAGES = "player-languages";
    private static final Key NAME = Key.key("husbandry", "languages");
    private static final Map<String, String> BUNDLED_ENGLISH = readBundledEnglish();

    private final MiniMessageTranslationStore store;
    private final Locale serverLocale;

    private Languages(MiniMessageTranslationStore store, Locale serverLocale) {
        this.store = store;
        this.serverLocale = serverLocale;
    }

    /**
     * Reads the language files and starts handing their words to the global translator. A file that can't be read is
     * left out, with a warning, and so is a server language with no file, in which case Husbandry speaks English.
     *
     * @param folder the {@value #FOLDER} folder
     * @param serverLanguage the code of the language for players whose own language has no file, such as en_us
     * @param playerLanguages whether players see their own language when it has a file, or always the server's
     */
    public static Languages load(Path folder, String serverLanguage, boolean playerLanguages, Logger logger) {
        var server = serverLanguage.toLowerCase(Locale.ROOT);
        var languages = new TreeMap<String, Map<String, String>>();
        for (var code : playerLanguages ? codesIn(folder, logger) : List.of(server)) {
            read(folder, code, logger).ifPresent(words -> languages.put(code, words));
        }
        if (!languages.containsKey(server) && !server.equals(ENGLISH)) {
            logger.warn("config.yml sets the language to '{}', but {}/{}{} is missing or can't be read, so Husbandry "
                    + "speaks English", server, FOLDER, server, EXTENSION);
            server = ENGLISH;
            if (!playerLanguages) {
                read(folder, ENGLISH, logger).ifPresent(words -> languages.put(ENGLISH, words));
            }
        }
        if (playerLanguages) {
            var spoken = new TreeSet<>(languages.keySet());
            spoken.add(server);
            logger.info("Husbandry speaks each player's own language if it is one of {}, and {} otherwise",
                    String.join(", ", spoken), server);
        } else {
            logger.info("Husbandry speaks {} to every player", server);
        }
        return start(server, languages);
    }

    /**
     * Starts handing these languages' words to the global translator.
     *
     * @param serverLanguage the code of the language for players whose own language isn't one of these
     * @param languages the words of each language, by key, under its code
     */
    public static Languages start(String serverLanguage, Map<String, Map<String, String>> languages) {
        var serverLocale = locale(serverLanguage).orElseThrow(
                () -> new IllegalArgumentException("'" + serverLanguage + "' isn't a language code"));
        var serverWords = new HashMap<>(BUNDLED_ENGLISH);
        serverWords.putAll(languages.getOrDefault(serverLanguage, Map.of()));
        var byLocale = new TreeMap<Locale, Map<String, String>>(Comparator.comparing(Locale::toString));
        byLocale.put(serverLocale, serverWords);
        languages.forEach((code, words) -> locale(code).ifPresent(locale -> byLocale.putIfAbsent(locale, words)));
        // A player whose language has a file only for another country, such as de_at with only de_de, gets that one.
        var files = List.copyOf(byLocale.keySet());
        for (var file : files) {
            byLocale.putIfAbsent(Locale.of(file.getLanguage()), byLocale.get(homeOf(file.getLanguage(), files)));
        }

        var store = MiniMessageTranslationStore.create(NAME);
        store.defaultLocale(serverLocale);
        byLocale.forEach((locale, words) -> store.registerAll(locale, prefixed(words)));
        GlobalTranslator.translator().addSource(store);
        return new Languages(store, serverLocale);
    }

    /** Only the English Husbandry comes with. */
    public static Languages english() {
        return start(ENGLISH, Map.of());
    }

    /** The server's language, which players whose own language Husbandry hasn't got see. */
    public Locale serverLocale() {
        return serverLocale;
    }

    /** Stops handing Husbandry's words to the global translator. */
    @Override
    public void close() {
        GlobalTranslator.translator().removeSource(store);
    }

    /** The English under this key, without its colors and styles. */
    static String plainEnglish(String key) {
        var words = BUNDLED_ENGLISH.get(key);
        if (words == null) {
            throw new IllegalArgumentException("Husbandry's English has no '" + key + "'");
        }
        return MiniMessage.miniMessage().stripTags(words);
    }

    /** The codes of the languages in the folder, from their files' names. */
    private static List<String> codesIn(Path folder, Logger logger) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (var files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(EXTENSION))
                    .map(name -> name.substring(0, name.length() - EXTENSION.length()).toLowerCase(Locale.ROOT))
                    .filter(code -> {
                        if (locale(code).isPresent()) {
                            return true;
                        }
                        logger.warn("{}/{}{} isn't named after a language code, such as en_us, so it's left out",
                                FOLDER, code, EXTENSION);
                        return false;
                    })
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            logger.warn("Husbandry can't look in its {} folder, so it speaks English: {}", FOLDER,
                    exception.getMessage());
            return List.of();
        }
    }

    /** The words in the language's file, or nothing if it has no file or the file can't be read. */
    private static Optional<Map<String, String>> read(Path folder, String code, Logger logger) {
        var file = folder.resolve(code + EXTENSION);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            var words = parse(reader);
            var unused = words.keySet().stream()
                    .filter(key -> !BUNDLED_ENGLISH.containsKey(key))
                    .sorted()
                    .collect(Collectors.joining(", "));
            if (!unused.isEmpty()) {
                logger.warn("{}/{}{} has words Husbandry doesn't use, so check their keys for mistakes: {}", FOLDER,
                        code, EXTENSION, unused);
            }
            return Optional.of(words);
        } catch (IOException | InvalidConfigurationException exception) {
            logger.warn("Husbandry can't read {}/{}{}, so it's left out: {}", FOLDER, code, EXTENSION,
                    exception.getMessage());
            return Optional.empty();
        }
    }

    /** Every word in a language file, under its whole key, such as {@code ledger.item.name}. */
    private static Map<String, String> parse(Reader reader) throws IOException, InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.load(reader);
        var words = new HashMap<String, String>();
        for (var key : yaml.getKeys(true)) {
            if (!yaml.isConfigurationSection(key)) {
                words.put(key, String.valueOf(yaml.get(key)));
            }
        }
        return words;
    }

    private static Map<String, String> readBundledEnglish() {
        var stream = Languages.class.getClassLoader().getResourceAsStream(ENGLISH_RESOURCE);
        Objects.requireNonNull(stream, () -> ENGLISH_RESOURCE + " is missing from the plugin jar");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return Map.copyOf(parse(reader));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (InvalidConfigurationException exception) {
            throw new IllegalStateException(ENGLISH_RESOURCE + " isn't valid YAML", exception);
        }
    }

    /**
     * Of the files for a language, the one for the country it is named after, such as de_de for German, or else the
     * first.
     */
    private static Locale homeOf(String language, List<Locale> files) {
        var ofLanguage = files.stream().filter(file -> file.getLanguage().equals(language)).toList();
        return ofLanguage.stream()
                .filter(file -> file.getCountry().equalsIgnoreCase(language))
                .findFirst()
                .orElse(ofLanguage.getFirst());
    }

    /** A language code as the server reads the one each player's game sends, such as en_us. */
    private static Optional<Locale> locale(String code) {
        return Optional.ofNullable(Translator.parseLocale(code)).filter(locale -> !locale.getLanguage().isEmpty());
    }

    private static Map<String, String> prefixed(Map<String, String> words) {
        var keys = new HashMap<String, String>();
        words.forEach((key, value) -> keys.put(Text.PREFIX + key, value));
        return keys;
    }
}
