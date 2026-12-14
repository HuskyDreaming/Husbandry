package com.huskydreaming.husbandry.paper;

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

/** Husbandry on Paper and Folia, and the servers built on them. */
public final class PaperSupport implements ServerSupport {

    /** A class only Folia has. */
    private static final String FOLIA_ONLY_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";
    private static final String PAPER = "Paper";
    private static final String FOLIA = "Folia";

    private final Plugin plugin;
    private final boolean folia;
    private final Scheduling scheduling;
    private final Messages messages = new PaperMessages();
    private final ItemText itemText = new PaperItemText();

    private PaperSupport(Plugin plugin, boolean folia) {
        this.plugin = plugin;
        this.folia = folia;
        this.scheduling = new PaperScheduling(plugin, folia);
    }

    /** Typed as the interface, so a class that names this method only loads this one if it calls it, on Paper. */
    public static ServerSupport create(Plugin plugin) {
        return new PaperSupport(plugin, isFolia());
    }

    @Override
    public String name() {
        return folia ? FOLIA : PAPER;
    }

    @Override
    public Logger logger() {
        return plugin.getSLF4JLogger();
    }

    @Override
    public Scheduling scheduling() {
        return scheduling;
    }

    @Override
    public Messages messages() {
        return messages;
    }

    /** Paper keeps the words on items as keys, so the language is never needed. */
    @Override
    public ItemText itemText(Locale serverLanguage) {
        return itemText;
    }

    @Override
    public EggTimer eggTimer(EffectService effects) {
        return new PaperEggTimer(plugin, effects);
    }

    @Override
    public List<Listener> listeners(ServerEvents events) {
        return List.of(new PaperListener(events));
    }

    private static boolean isFolia() {
        try {
            Class.forName(FOLIA_ONLY_CLASS);
            return true;
        } catch (ClassNotFoundException notFolia) {
            return false;
        }
    }
}
