package com.huskydreaming.husbandry.core.genetics;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * How closely two animals are related, judged from the parents and grandparents each one records. Young of related
 * parents are weaker, as set by {@link GeneticsRules}.
 */
public enum Kinship {

    /** No shared parent or grandparent. */
    NONE,

    /** Grandparent and grandchild, aunt or uncle and niece or nephew, or cousins. */
    DISTANT,

    /** Parent and child, or siblings, including half siblings. */
    CLOSE;

    public static Kinship between(Livestock first, Livestock second) {
        var firstParents = first.origin().parents();
        var secondParents = second.origin().parents();
        if (firstParents.contains(second.id())
                || secondParents.contains(first.id())
                || !Collections.disjoint(firstParents, secondParents)) {
            return CLOSE;
        }
        return Collections.disjoint(family(first), family(second)) ? NONE : DISTANT;
    }

    /** The animal and every ancestor it records. */
    private static Set<UUID> family(Livestock animal) {
        var family = new HashSet<>(animal.origin().ancestors());
        family.add(animal.id());
        return family;
    }
}
