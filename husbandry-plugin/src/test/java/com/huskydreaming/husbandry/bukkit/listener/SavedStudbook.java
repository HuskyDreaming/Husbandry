package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.repository.sql.SqlStudbookRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.helpers.NOPLogger;

/** Reads the studbook a plugin saved to its SQLite file. */
public final class SavedStudbook {

    private SavedStudbook() {
    }

    /** Stops the plugin, which finishes its studbook changes, then reads these animals' entries by id. */
    public static Map<UUID, StudbookEntry> stopAndRead(HusbandryPlugin plugin, UUID... ids) {
        plugin.getServer().getPluginManager().disablePlugin(plugin);
        try (var database = Database.connect(DatabaseSettings.DEFAULT, plugin.getDataFolder().toPath())) {
            var studbook = new SqlStudbookRepository(database, new SafeDecoder(NOPLogger.NOP_LOGGER));
            return studbook.findAll(List.of(ids)).stream()
                    .collect(Collectors.toMap(StudbookEntry::id, Function.identity()));
        }
    }
}
