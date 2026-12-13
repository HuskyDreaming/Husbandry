package com.huskydreaming.husbandry.core.service.studbook;

import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.concurrent.SerialExecutor;
import com.huskydreaming.husbandry.core.repository.StudbookRepository;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Reads and writes the studbook on the platform's background scheduler, so the server never waits for the database.
 *
 * <p>Work runs one task at a time, in the order it was asked for, so a read always sees every write asked for before
 * it. A write that fails is logged; nothing that waits for it could fix it.
 *
 * <p>The futures complete on a background thread. To change the world with a result, hand it back to the thread that
 * owns that part of the world.
 */
public final class StudbookService implements AutoCloseable {

    /** How long {@link #close()} waits for the studbook task running at the time to finish. */
    private static final Duration SHUTDOWN_WAIT = Duration.ofSeconds(30);

    private final StudbookRepository repository;
    private final Logger logger;
    private final SerialExecutor executor;

    /** @param background the platform's background scheduler. Work is handed to it one task at a time. */
    public StudbookService(StudbookRepository repository, Executor background, Logger logger) {
        this.repository = repository;
        this.logger = logger;
        this.executor = new SerialExecutor(background);
    }

    /**
     * Adds an animal to the studbook: a newborn, or a founder about to have young. If the studbook already has an
     * entry with its id, that entry is kept, since it is already there or holds the true history of an animal whose
     * own data was lost.
     *
     * @param name its name tag, or null if it has none
     */
    public CompletableFuture<Void> register(Livestock animal, @Nullable String name) {
        return write("register " + animal.id(), () -> {
            if (repository.find(animal.id()).isEmpty()) {
                repository.save(StudbookEntry.of(animal).withName(name));
            }
        });
    }

    /**
     * Keeps a living animal's name up to date, so its young can show it. Nothing is written when the name is
     * unchanged, and a dead animal's name stays as it was when it died. A named animal missing from the studbook is
     * added; one with no name isn't, since it has nothing to record yet.
     *
     * @param name its name tag now, or null if it has none
     */
    public CompletableFuture<Void> recordName(Livestock animal, @Nullable String name) {
        return write("record the name of " + animal.id(), () -> {
            var recorded = repository.find(animal.id());
            if (recorded.isEmpty()) {
                if (name != null) {
                    repository.save(StudbookEntry.of(animal).withName(name));
                }
            } else if (recorded.get().isAlive() && !Objects.equals(recorded.get().name(), name)) {
                repository.save(recorded.get().withName(name));
            }
        });
    }

    /**
     * Marks an animal dead. Its entry stays, so its young still know it.
     *
     * <p>A founder missing from the studbook that dies without a name never bred or got one, so its death isn't
     * recorded either. A founder that has a name, such as one given by a command, is added with it. A bred animal is
     * always in the studbook, unless the database lost its entry, so a missing one is added back.
     *
     * @param name its name when it died, or null to keep the name the studbook has
     */
    public CompletableFuture<Void> recordDeath(Livestock animal, @Nullable String name, DeadStatus status) {
        return write("record the death of " + animal.id(), () -> {
            var recorded = repository.find(animal.id());
            if (recorded.isEmpty() && name == null && !(animal.origin() instanceof BredOrigin)) {
                return;
            }
            var entry = recorded.orElseGet(() -> StudbookEntry.of(animal));
            repository.save(entry.withName(name == null ? entry.name() : name).withStatus(status));
        });
    }

    public CompletableFuture<Optional<StudbookEntry>> find(UUID id) {
        return read(() -> repository.find(id));
    }

    /** The entries for these ids, in no particular order. Ids with no entry are left out. */
    public CompletableFuture<List<StudbookEntry>> findAll(Collection<UUID> ids) {
        var copy = List.copyOf(ids);
        return read(() -> repository.findAll(copy));
    }

    /** Every animal with this parent, oldest first. */
    public CompletableFuture<List<StudbookEntry>> findChildren(UUID parentId) {
        return read(() -> repository.findChildren(parentId));
    }

    /**
     * Stops taking work and finishes the work already asked for. Anything the scheduler hasn't got to yet runs on the
     * calling thread, because a server cancels a plugin's scheduled tasks as it stops.
     */
    @Override
    public void close() {
        try {
            if (!executor.close(SHUTDOWN_WAIT)) {
                logger.warn("The studbook was still busy after {} seconds; its last changes are lost",
                        SHUTDOWN_WAIT.toSeconds());
            }
        } catch (InterruptedException exception) {
            logger.warn("Stopped while finishing studbook changes; the last ones may be lost");
            Thread.currentThread().interrupt();
        }
    }

    private CompletableFuture<Void> write(String what, Runnable work) {
        return CompletableFuture.runAsync(work, executor).whenComplete((_, failure) -> {
            if (failure != null) {
                logger.error("Couldn't {} in the studbook", what, failure);
            }
        });
    }

    private <T> CompletableFuture<T> read(Supplier<T> work) {
        return CompletableFuture.supplyAsync(work, executor);
    }
}
