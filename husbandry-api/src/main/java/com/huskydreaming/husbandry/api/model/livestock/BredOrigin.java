package com.huskydreaming.husbandry.api.model.livestock;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The origin of an animal bred from two recorded parents.
 *
 * <p>Ancestors are kept here as ids only. Their full records live in the studbook, which keeps them after they die,
 * so a family tree never loses its ancestors.
 *
 * @param grandparents up to four ids. Fewer when a parent was a founder.
 */
public record BredOrigin(UUID mother, UUID father, Set<UUID> grandparents) implements Origin {

    public static final int MAX_GRANDPARENTS = 4;

    public BredOrigin {
        Objects.requireNonNull(mother, "mother");
        Objects.requireNonNull(father, "father");
        if (mother.equals(father)) {
            throw new IllegalArgumentException("An animal can't be both of its own parents: " + mother);
        }
        grandparents = Set.copyOf(grandparents);
        if (grandparents.size() > MAX_GRANDPARENTS) {
            throw new IllegalArgumentException(
                    "An animal has at most " + MAX_GRANDPARENTS + " grandparents, but got " + grandparents.size());
        }
    }

    @Override
    public Set<UUID> parents() {
        return Set.of(mother, father);
    }

    @Override
    public Set<UUID> ancestors() {
        var ancestors = new HashSet<>(grandparents);
        ancestors.add(mother);
        ancestors.add(father);
        return Set.copyOf(ancestors);
    }
}
