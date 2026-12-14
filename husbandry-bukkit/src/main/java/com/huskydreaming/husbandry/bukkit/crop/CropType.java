package com.huskydreaming.husbandry.bukkit.crop;

import com.huskydreaming.husbandry.bukkit.text.GameIds;
import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;

/** The crops Husbandry keeps strains of: the ones grown on farmland from seeds. */
@Getter
@RequiredArgsConstructor
public enum CropType {

    WHEAT(Material.WHEAT, Material.WHEAT_SEEDS, Material.WHEAT),
    CARROTS(Material.CARROTS, Material.CARROT, Material.CARROT),
    POTATOES(Material.POTATOES, Material.POTATO, Material.POTATO),
    BEETROOTS(Material.BEETROOTS, Material.BEETROOT_SEEDS, Material.BEETROOT);

    /** The planted crop. */
    private final Material block;
    /** What it is planted from. For carrots and potatoes, that is the harvest itself. */
    private final Material seeds;
    /** What a ripe crop gives, besides seeds. */
    private final Material harvest;

    /** The crop's id in stored data, such as {@code wheat}: its block's own id. */
    public String id() {
        return GameIds.of(block);
    }

    public boolean isSeeds(Material material) {
        return material == seeds;
    }

    /** The crop planted as this block, or empty if Husbandry keeps no strains of it. */
    public static Optional<CropType> ofBlock(Material block) {
        return Arrays.stream(values()).filter(crop -> crop.block == block).findFirst();
    }

    /** The crop with this {@link #id()}, such as {@code wheat}. */
    public static Optional<CropType> ofId(String id) {
        return Arrays.stream(values()).filter(crop -> crop.id().equals(id)).findFirst();
    }

    /** Whether its harvest is also its seeds, as with carrots and potatoes. */
    public boolean harvestIsSeeds() {
        return harvest == seeds;
    }
}
