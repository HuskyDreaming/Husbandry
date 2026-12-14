package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.EggTimer;
import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import com.huskydreaming.husbandry.bukkit.server.ServerSupport;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import java.util.List;
import java.util.Locale;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.slf4j.Logger;

/** Husbandry on Spigot. Spigot lacks some of what Paper has, so a few things work in other ways: see each part. */
public final class SpigotSupport implements ServerSupport {

    private static final String SPIGOT = "Spigot";

    private final Plugin plugin;
    private final Logger logger;
    private final SpigotScheduling scheduling;
    private final Messages messages = new SpigotMessages();

    private SpigotSupport(Plugin plugin) {
        this.plugin = plugin;
        this.logger = new PluginLog(plugin.getLogger());
        this.scheduling = new SpigotScheduling(plugin);
    }

    public static ServerSupport create(Plugin plugin) {
        return new SpigotSupport(plugin);
    }

    @Override
    public String name() {
        return SPIGOT;
    }

    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    public Scheduling scheduling() {
        return scheduling;
    }

    @Override
    public Messages messages() {
        return messages;
    }

    @Override
    public ItemText itemText(Locale serverLanguage) {
        return new SpigotItemText(serverLanguage);
    }

    @Override
    public EggTimer eggTimer(EffectService effects) {
        return new SpigotEggTimer(effects);
    }

    @Override
    public List<Listener> listeners(ServerEvents events) {
        return List.of(scheduling, new SpigotListener(plugin, events));
    }
}
