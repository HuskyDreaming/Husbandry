package com.huskydreaming.husbandry.bukkit.ledger;

import net.kyori.adventure.inventory.Book;
import org.jspecify.annotations.Nullable;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** A test player that remembers the last book it opened, which MockBukkit's own players ignore. */
final class ReadingPlayer extends PlayerMock {

    private volatile @Nullable Book openedBook;

    ReadingPlayer(ServerMock server) {
        super(server, "Reader");
    }

    @Override
    public void openBook(Book book) {
        openedBook = book;
    }

    @Nullable Book openedBook() {
        return openedBook;
    }
}
