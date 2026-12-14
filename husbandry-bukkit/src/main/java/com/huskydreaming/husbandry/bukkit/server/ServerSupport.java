package com.huskydreaming.husbandry.bukkit.server;

import com.huskydreaming.husbandry.core.service.effect.EffectService;
import java.util.List;
import java.util.Locale;
import org.bukkit.event.Listener;
import org.slf4j.Logger;

/**
 * What Husbandry does its own way on each kind of server. Paper and Folia have what Spigot lacks, such as Adventure
 * text in items and a scheduler for each entity, so husbandry-paper and husbandry-spigot each give one of these, and
 * everything else is the same on every server.
 */
public interface ServerSupport {

    /** The kind of server, for the log, such as Paper. */
    String name();

    /** Where Husbandry writes its log messages. */
    Logger logger();

    Scheduling scheduling();

    Messages messages();

    /** Names and lore for Husbandry's items. On a server that can't translate them, they are in this language. */
    ItemText itemText(Locale serverLanguage);

    EggTimer eggTimer(EffectService effects);

    /** Listens for what this kind of server reports its own way, and hands it to these handlers. */
    List<Listener> listeners(ServerEvents events);
}
