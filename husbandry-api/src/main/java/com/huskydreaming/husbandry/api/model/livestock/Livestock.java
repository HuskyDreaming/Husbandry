package com.huskydreaming.husbandry.api.model.livestock;

import com.huskydreaming.husbandry.api.model.Identifiers;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Builder;

/**
 * A living animal Husbandry tracks. This is stored on the animal itself, so it loads and unloads with it.
 *
 * @param id         the animal's entity UUID
 * @param species    the animal's entity type, such as {@code sheep}
 * @param sex        female or male, for life
 * @param generation 0 for founders, otherwise one more than the higher of its parents' generations
 * @param bornAt     when it was born, or for founders, when Husbandry first saw it
 */
@Builder(toBuilder = true)
public record Livestock(
        UUID id, String species, Sex sex, Genome genome, Origin origin, int generation, Instant bornAt) {

    public Livestock {
        Objects.requireNonNull(id, "id");
        Identifiers.require(species, "Species");
        Objects.requireNonNull(sex, "sex");
        Objects.requireNonNull(genome, "genome");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(bornAt, "bornAt");
        switch (origin) {
            case FounderOrigin _ when generation != 0 ->
                    throw new IllegalArgumentException("Founders are generation 0, not " + generation);
            case BredOrigin _ when generation < 1 ->
                    throw new IllegalArgumentException("Bred animals are generation 1 or later, not " + generation);
            default -> { }
        }
    }
}
