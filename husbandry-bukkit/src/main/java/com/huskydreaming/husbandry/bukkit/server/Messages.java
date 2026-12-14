package com.huskydreaming.husbandry.bukkit.server;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Sends Husbandry's text to players, in each player's own language. Only call these on the player's own thread. */
public interface Messages {

    /** Shows the text above the player's hotbar. */
    void actionBar(Player player, Component text);

    /** Opens the book for the player to read. */
    void openBook(Player reader, Book book);
}
