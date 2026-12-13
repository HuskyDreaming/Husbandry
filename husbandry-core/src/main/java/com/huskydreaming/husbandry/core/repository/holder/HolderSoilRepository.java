package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.format.SoilFormat;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.ChunkHolder;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

/**
 * Stores each chunk's soil on the chunk, through its {@link ChunkHolder}. Untouched soil isn't stored at all, so only
 * chunks someone has farmed carry soil data.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class HolderSoilRepository implements SoilRepository {

    private final SafeDecoder decoder;

    @Override
    public SoilPatch find(ChunkHolder chunk) {
        return decoder.read(chunk::describe, () -> chunk.read(SoilFormat.NAME).map(SoilFormat::read))
                .orElse(SoilPatch.UNTOUCHED);
    }

    @Override
    public void save(ChunkHolder chunk, SoilPatch soil) {
        if (soil.equals(SoilPatch.UNTOUCHED)) {
            chunk.remove(SoilFormat.NAME);
        } else {
            chunk.write(SoilFormat.NAME, SoilFormat.write(soil));
        }
    }
}
