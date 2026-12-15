package com.huskydreaming.husbandry.core;

import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderCropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderMoodRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.repository.sql.SqlStudbookRepository;
import com.huskydreaming.husbandry.core.service.breeding.BreedingService;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.core.service.ledger.LedgerService;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.mood.MoodService;
import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.core.service.studbook.StudbookService;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.util.concurrent.Executor;
import lombok.AccessLevel;
import lombok.Getter;
import org.slf4j.Logger;

/**
 * Everything in Husbandry that works the same on every platform, built and wired together.
 *
 * <p>This is the only place objects are wired. Every other class gets what it needs through its constructor, so the
 * compiler checks the wiring and no injection library is needed. A platform calls
 * {@link #start(Platform, DatabaseSettings)} when it starts and {@link #close()} when it shuts down.
 */
@Getter
public final class HusbandryCore implements AutoCloseable {

    @Getter(AccessLevel.NONE)
    private final Database database;
    private final CropStrainRepository cropStrains;
    private final StudbookService studbook;
    private final LivestockService livestock;
    private final BreedingService breeding;
    private final CropService crops;
    private final SoilService soil;
    private final MoodService moods;
    private final LedgerService ledger;
    private final EffectService effects;
    private final RareTraitService rareTraits;

    /** @param background the platform's background scheduler, as {@link Platform#backgroundExecutor()} gives it */
    public HusbandryCore(Logger logger, Executor background, Database database, CoreSettings settings) {
        this.database = database;
        var decoder = new SafeDecoder(logger);
        var inheritance = new Inheritance(settings.genetics(), settings.random());

        cropStrains = new HolderCropStrainRepository(decoder);
        studbook = new StudbookService(new SqlStudbookRepository(database, decoder), background, logger);
        livestock = new LivestockService(settings.species(), new HolderLivestockRepository(decoder), studbook,
                inheritance, settings.clock());
        breeding = new BreedingService(settings.species(), livestock, inheritance, settings.clock());
        crops = new CropService(cropStrains, inheritance, settings.crops(), settings.random());
        soil = new SoilService(new HolderSoilRepository(decoder), settings.soil());
        moods = new MoodService(livestock, new HolderMoodRepository(decoder), settings.mood(), settings.random());
        ledger = new LedgerService(settings.species(), livestock, studbook, crops, soil, moods);
        effects = new EffectService(livestock, moods, settings.effects(), settings.random());
        rareTraits = new RareTraitService(settings.species(), livestock, settings.rareTraits(), settings.random());
    }

    /**
     * Connects to the database, brings its tables up to date, and builds everything with these settings.
     *
     * @param settings the rules Husbandry plays by, such as {@link CoreSettings#DEFAULT} with a server's own balance
     *
     * @throws com.huskydreaming.husbandry.core.database.DataAccessException if the database can't be reached or is
     *         from a newer version. Better to stop the platform from starting than to fail in the middle of play.
     */
    public static HusbandryCore start(Platform platform, DatabaseSettings database, CoreSettings settings) {
        var connected = Database.connect(database, platform.dataFolder());
        return new HusbandryCore(platform.logger(), platform.backgroundExecutor(), connected, settings);
    }

    /** Finishes the studbook changes already asked for, then closes the database. */
    @Override
    public void close() {
        try {
            studbook.close();
        } finally {
            database.close();
        }
    }
}
