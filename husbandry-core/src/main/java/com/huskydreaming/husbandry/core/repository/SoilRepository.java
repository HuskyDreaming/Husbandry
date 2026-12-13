package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.storage.holder.ChunkHolder;

/** The soil of each chunk, stored on the chunk. */
public interface SoilRepository {

    /** The chunk's soil. Every chunk has soil: one never farmed, or with damaged data, is {@link SoilPatch#UNTOUCHED}. */
    SoilPatch find(ChunkHolder chunk);

    void save(ChunkHolder chunk, SoilPatch soil);
}
