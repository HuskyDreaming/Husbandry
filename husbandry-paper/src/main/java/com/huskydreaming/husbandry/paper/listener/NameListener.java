package com.huskydreaming.husbandry.paper.listener;

import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.text.PlainNames;
import io.papermc.paper.event.player.PlayerNameEntityEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/** Records new name tags in the studbook, so an animal's young show its name in the Ledger. */
@RequiredArgsConstructor
public final class NameListener implements Listener {

    private final LivestockService livestock;
    private final PaperHolders holders;

    /** Runs last, so a name another plugin cancels or changes is recorded as it ends up. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onName(PlayerNameEntityEvent event) {
        livestock.recordName(holders.animal(event.getEntity()), PlainNames.of(event.getName()));
    }
}
