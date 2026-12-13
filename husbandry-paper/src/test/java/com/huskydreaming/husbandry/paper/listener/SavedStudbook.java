package com.huskydreaming.husbandry.paper.listener;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import com.huskydreaming.husbandry.core.repository.sql.SqliteStudbookRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.HusbandryPlugin;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.helpers.NOPLogger;

/** Reads the studbook a plugin saved to its file. */
final class SavedStudbook {

    private SavedStudbook() {
    }

    /** Stops the plugin, which finishes its studbook changes, then reads these animals' entries by id. */
    static Map<UUID, StudbookEntry> stopAndRead(HusbandryPlugin plugin, UUID... ids) {
        plugin.getServer().getPluginManager().disablePlugin(plugin);
        try (var database = Database.open(plugin.getDataFolder().toPath().resolve(HusbandryCore.DATABASE_FILE))) {
            var studbook = new SqliteStudbookRepository(database, new SafeDecoder(NOPLogger.NOP_LOGGER));
            return studbook.findAll(List.of(ids)).stream()
                    .collect(Collectors.toMap(StudbookEntry::id, Function.identity()));
        }
    }
}
