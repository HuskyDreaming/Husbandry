package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;

/** The soil of each block of farmland, stored on it. */
public interface SoilRepository {

    /**
     * The farmland's soil as it was last saved. Every block of farmland has soil: one nobody has harvested, or with
     * damaged data, is {@link SoilPatch#UNTOUCHED}.
     */
    SoilPatch find(SoilHolder farmland);

    void save(SoilHolder farmland, SoilPatch soil);
}
