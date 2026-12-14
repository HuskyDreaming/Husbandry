package com.huskydreaming.husbandry.core.repository.sql;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import java.util.Arrays;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;

/**
 * Writes a genome as short, readable text for the database:
 * <pre>{@code
 * size=5/3,yield=4/2,fertility=5/5;golden_fleece=1
 * }</pre>
 * Graded traits come first as {@code trait=copy/copy}, then rare traits after a semicolon as {@code id=copies}. Traits
 * this version doesn't know are skipped when reading.
 */
@UtilityClass
class GenomeText {

    /** Between the genes and the rare traits. */
    private static final String SECTIONS = ";";
    /** Between one gene or rare trait and the next. */
    private static final String PAIRS = ",";
    /** Between a gene's or rare trait's id and its value. */
    private static final String ID_AND_VALUE = "=";
    /** Between a gene's two copies. */
    private static final String COPIES = "/";
    /** An id and its value. */
    private static final int PARTS_OF_A_PAIR = 2;
    /** One copy of a gene from each parent. */
    private static final int COPIES_OF_A_GENE = 2;
    /** The genes, then the rare traits if it has any. */
    private static final int MOST_SECTIONS = 2;
    /** Makes {@link String#split(String, int)} keep empty parts, so a mistake in the text isn't silently dropped. */
    private static final int KEEP_EMPTY_PARTS = -1;

    static String format(Genome genome) {
        var traits = Arrays.stream(Trait.values())
                .filter(genome.traits()::containsKey)
                .map(trait -> {
                    var gene = genome.traits().get(trait);
                    return trait.id() + ID_AND_VALUE + gene.first() + COPIES + gene.second();
                })
                .collect(Collectors.joining(PAIRS));
        if (genome.rareTraits().isEmpty()) {
            return traits;
        }
        var rareTraits = genome.rareTraits().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + ID_AND_VALUE + entry.getValue())
                .collect(Collectors.joining(PAIRS));
        return traits + SECTIONS + rareTraits;
    }

    static Genome parse(String text) {
        var sections = text.split(SECTIONS, KEEP_EMPTY_PARTS);
        if (sections.length > MOST_SECTIONS) {
            throw new CorruptDataException("A genome has at most one '" + SECTIONS + "', but got '" + text + "'");
        }
        var genome = Genome.builder();
        forEachPair(sections[0], text, (id, value) ->
                Trait.fromId(id).ifPresent(trait -> genome.trait(trait, parseGene(value, text))));
        if (sections.length == MOST_SECTIONS) {
            forEachPair(sections[1], text, (id, value) -> genome.rareTrait(id, parseNumber(value, text)));
        }
        return genome.build();
    }

    private static void forEachPair(String section, String text, BiConsumer<String, String> action) {
        if (section.isEmpty()) {
            return;
        }
        for (var pair : section.split(PAIRS)) {
            var parts = pair.split(ID_AND_VALUE, KEEP_EMPTY_PARTS);
            if (parts.length != PARTS_OF_A_PAIR) {
                throw new CorruptDataException("Expected 'id" + ID_AND_VALUE + "value' but got '" + pair
                        + "' in genome '" + text + "'");
            }
            action.accept(parts[0], parts[1]);
        }
    }

    private static GenePair parseGene(String value, String text) {
        var copies = value.split(COPIES, KEEP_EMPTY_PARTS);
        if (copies.length != COPIES_OF_A_GENE) {
            throw new CorruptDataException("Expected 'copy" + COPIES + "copy' but got '" + value + "' in genome '"
                    + text + "'");
        }
        return GenePair.of(parseNumber(copies[0], text), parseNumber(copies[1], text));
    }

    private static int parseNumber(String value, String text) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new CorruptDataException("'" + value + "' isn't a number, in genome '" + text + "'", exception);
        }
    }
}
