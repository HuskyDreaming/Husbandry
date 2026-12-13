package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.List;
import java.util.TreeMap;
import lombok.experimental.UtilityClass;

/**
 * The layout of a {@link Genome}:
 * <pre>{@code
 * { size: [5, 3], yield: [4, 2], fertility: [5, 5], rare_traits: { golden_fleece: 1 } }
 * }</pre>
 * Each trait's two gene copies are stored as a list. Traits this version doesn't know are skipped when reading, so a
 * trait removed in a later version doesn't make old data unreadable.
 */
@UtilityClass
public class GenomeFormat {

    private static final String RARE_TRAITS = "rare_traits";

    public static DataTree write(Genome genome) {
        var tree = DataTree.builder();
        for (var trait : Trait.values()) {
            genome.gene(trait).ifPresent(gene -> tree.putIntList(trait.id(), List.of(gene.first(), gene.second())));
        }
        if (!genome.rareTraits().isEmpty()) {
            var rareTraits = DataTree.builder();
            new TreeMap<>(genome.rareTraits()).forEach(rareTraits::putInt);
            tree.putTree(RARE_TRAITS, rareTraits.build());
        }
        return tree.build();
    }

    public static Genome read(DataTree tree) {
        var genome = Genome.builder();
        for (var trait : Trait.values()) {
            if (tree.has(trait.id())) {
                genome.trait(trait, readGene(tree, trait));
            }
        }
        tree.findTree(RARE_TRAITS).ifPresent(rareTraits ->
                rareTraits.keys().forEach(id -> genome.rareTrait(id, rareTraits.getInt(id))));
        return genome.build();
    }

    private static GenePair readGene(DataTree tree, Trait trait) {
        var copies = tree.getIntList(trait.id());
        if (copies.size() != 2) {
            throw new CorruptDataException("'" + trait.id() + "' should have 2 gene copies, but has " + copies.size());
        }
        return GenePair.of(copies.get(0), copies.get(1));
    }
}
