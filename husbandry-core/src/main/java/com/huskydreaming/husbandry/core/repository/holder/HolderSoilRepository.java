package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.format.SoilFormat;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;
import lombok.RequiredArgsConstructor;

/**
 * Stores each block of farmland's soil on it, through its {@link SoilHolder}. {@link SoilPatch#untouched() Untouched}
 * soil isn't stored at all, so only farmland someone has harvested carries soil data.
 */
@RequiredArgsConstructor
public final class HolderSoilRepository implements SoilRepository {

    private final SafeDecoder decoder;

    @Override
    public SoilPatch find(SoilHolder farmland) {
        return decoder.read(farmland::describe, () -> farmland.read(SoilFormat.NAME).map(SoilFormat::read))
                .orElse(SoilPatch.UNTOUCHED);
    }

    @Override
    public void save(SoilHolder farmland, SoilPatch soil) {
        if (soil.untouched()) {
            farmland.remove(SoilFormat.NAME);
        } else {
            farmland.write(SoilFormat.NAME, SoilFormat.write(soil));
        }
    }
}
