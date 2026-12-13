package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import java.util.Optional;

/** Crop strains, stored on seed items and on planted crops. */
public interface CropStrainRepository {

    /** The strain, or empty for ordinary seeds and crops, or if the data is damaged. */
    Optional<CropStrain> find(CropHolder holder);

    void save(CropHolder holder, CropStrain strain);

    void delete(CropHolder holder);
}
