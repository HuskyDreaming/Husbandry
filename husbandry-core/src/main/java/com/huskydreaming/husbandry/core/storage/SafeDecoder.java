package com.huskydreaming.husbandry.core.storage;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;

/**
 * Reads stored data without letting a damaged entry break the caller.
 *
 * <p>Data can be damaged by a crash in the middle of a save, by someone editing it by hand, or by another plugin. When
 * that happens the entry is logged and treated as missing, so one bad animal can't stop a chunk from loading.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class SafeDecoder {

    private final Logger logger;

    /**
     * Runs {@code reader}. If the data it reads turns out to be damaged, logs a warning naming {@code where} and returns
     * empty, as if nothing were stored.
     */
    public <T> Optional<T> read(Supplier<String> where, Supplier<Optional<T>> reader) {
        try {
            return reader.get();
        } catch (CorruptDataException | IllegalArgumentException exception) {
            logger.warn("Ignoring damaged Husbandry data on {}: {}", where.get(), exception.getMessage());
            return Optional.empty();
        }
    }
}
