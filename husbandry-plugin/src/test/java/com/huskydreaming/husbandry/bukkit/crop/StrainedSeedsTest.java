package com.huskydreaming.husbandry.bukkit.crop;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.slf4j.helpers.NOPLogger;

class StrainedSeedsTest {

    private HusbandryCore core;
    private Languages languages;
    private StrainedSeeds seeds;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        languages = Languages.english();
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(), CoreSettings.DEFAULT);
        seeds = new StrainedSeeds(core.crops(), new BukkitHolders(new PdcTrees(plugin)),
                PaperSupport.create(plugin).itemText(Locale.ROOT));
    }

    @AfterEach
    void tearDown() {
        core.close();
        languages.close();
        MockBukkit.unmock();
    }

    @Test
    void labelledSeedsCarryTheirStrain() {
        var strain = strain(4, 2);

        var labelled = labelled(Material.WHEAT_SEEDS, strain);

        assertThat(seeds.strainOf(labelled, CropType.WHEAT)).contains(strain);
    }

    @Test
    void labelledSeedsShowTheirStars() {
        var labelled = labelled(Material.WHEAT_SEEDS, strain(4, 2));

        assertThat(labelled.lore()).extracting(TestText::english)
                .containsExactly("Yield ★★★★☆", "Growth ★★☆☆☆");
    }

    /**
     * Seeds stack when their item data is the same: their strain and their stars. MockBukkit compares the data containers
     * a strain is saved in by identity rather than by what they hold, so the stacks can't be compared whole here, as
     * the server does.
     */
    @Test
    void seedsOfOneStrainAreAlikeAndUnlikeAnyOthers() {
        var labelled = labelled(Material.WHEAT_SEEDS, strain(4, 2));
        var sameStrain = labelled(Material.WHEAT_SEEDS, strain(4, 2));
        var otherStrain = labelled(Material.WHEAT_SEEDS, strain(2, 4));

        assertThat(seeds.strainOf(sameStrain, CropType.WHEAT)).isEqualTo(seeds.strainOf(labelled, CropType.WHEAT));
        assertThat(sameStrain.lore()).isEqualTo(labelled.lore());
        assertThat(seeds.strainOf(otherStrain, CropType.WHEAT)).isNotEqualTo(seeds.strainOf(labelled, CropType.WHEAT));
        assertThat(labelled.isSimilar(ItemStack.of(Material.WHEAT_SEEDS))).isFalse();
    }

    @Test
    void ordinarySeedsAndOtherItemsHaveNoStrain() {
        var labelled = labelled(Material.WHEAT_SEEDS, strain(4, 2));

        assertThat(seeds.strainOf(ItemStack.of(Material.WHEAT_SEEDS), CropType.WHEAT)).isEmpty();
        assertThat(seeds.strainOf(labelled, CropType.BEETROOTS)).isEmpty();
    }

    private ItemStack labelled(Material material, CropStrain strain) {
        var stack = ItemStack.of(material);
        seeds.label(stack, strain);
        return stack;
    }

    private static CropStrain strain(int yield, int growth) {
        return new CropStrain(CropType.WHEAT.id(), Genome.builder()
                .trait(Trait.YIELD, GenePair.of(yield, yield))
                .trait(Trait.GROWTH, GenePair.of(growth, growth))
                .build());
    }
}
