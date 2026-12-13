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

    static String format(Genome genome) {
        var traits = Arrays.stream(Trait.values())
                .filter(genome.traits()::containsKey)
                .map(trait -> {
                    var gene = genome.traits().get(trait);
                    return trait.id() + "=" + gene.first() + "/" + gene.second();
                })
                .collect(Collectors.joining(","));
        if (genome.rareTraits().isEmpty()) {
            return traits;
        }
        var rareTraits = genome.rareTraits().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(","));
        return traits + ";" + rareTraits;
    }

    static Genome parse(String text) {
        var sections = text.split(";", -1);
        if (sections.length > 2) {
            throw new CorruptDataException("A genome has at most one ';', but got '" + text + "'");
        }
        var genome = Genome.builder();
        forEachPair(sections[0], text, (id, value) ->
                Trait.fromId(id).ifPresent(trait -> genome.trait(trait, parseGene(value, text))));
        if (sections.length == 2) {
            forEachPair(sections[1], text, (id, value) -> genome.rareTrait(id, parseNumber(value, text)));
        }
        return genome.build();
    }

    private static void forEachPair(String section, String text, BiConsumer<String, String> action) {
        if (section.isEmpty()) {
            return;
        }
        for (var pair : section.split(",")) {
            var parts = pair.split("=", -1);
            if (parts.length != 2) {
                throw new CorruptDataException("Expected 'id=value' but got '" + pair + "' in genome '" + text + "'");
            }
            action.accept(parts[0], parts[1]);
        }
    }

    private static GenePair parseGene(String value, String text) {
        var copies = value.split("/", -1);
        if (copies.length != 2) {
            throw new CorruptDataException("Expected 'copy/copy' but got '" + value + "' in genome '" + text + "'");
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
