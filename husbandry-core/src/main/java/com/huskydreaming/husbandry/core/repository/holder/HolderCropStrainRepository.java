package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.core.format.CropStrainFormat;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/** Stores crop strains on seed items and planted crops, through their {@link CropHolder}. */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class HolderCropStrainRepository implements CropStrainRepository {

    private final SafeDecoder decoder;

    @Override
    public Optional<CropStrain> find(CropHolder holder) {
        return decoder.read(holder::describe, () -> holder.read(CropStrainFormat.NAME).map(CropStrainFormat::read));
    }

    @Override
    public void save(CropHolder holder, CropStrain strain) {
        holder.write(CropStrainFormat.NAME, CropStrainFormat.write(strain));
    }

    @Override
    public void delete(CropHolder holder) {
        holder.remove(CropStrainFormat.NAME);
    }
}
