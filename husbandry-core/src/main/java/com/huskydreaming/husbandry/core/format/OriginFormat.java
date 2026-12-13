package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.FounderOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;

/**
 * The layout of an {@link Origin}:
 * <pre>{@code
 * { kind: "founder" }
 * { kind: "bred", mother: "<uuid>", father: "<uuid>", grandparents: ["<uuid>", ...] }
 * }</pre>
 * {@code grandparents} is left out when there are none.
 */
@UtilityClass
public class OriginFormat {

    private static final String KIND = "kind";
    private static final String FOUNDER = "founder";
    private static final String BRED = "bred";
    private static final String MOTHER = "mother";
    private static final String FATHER = "father";
    private static final String GRANDPARENTS = "grandparents";

    public static DataTree write(Origin origin) {
        return switch (origin) {
            case FounderOrigin _ -> DataTree.builder().putString(KIND, FOUNDER).build();
            case BredOrigin bred -> {
                var tree = DataTree.builder()
                        .putString(KIND, BRED)
                        .putString(MOTHER, bred.mother().toString())
                        .putString(FATHER, bred.father().toString());
                if (!bred.grandparents().isEmpty()) {
                    tree.putStringList(GRANDPARENTS, bred.grandparents().stream().map(UUID::toString).sorted().toList());
                }
                yield tree.build();
            }
        };
    }

    public static Origin read(DataTree tree) {
        var kind = tree.getString(KIND);
        return switch (kind) {
            case FOUNDER -> Origin.FOUNDER;
            case BRED -> new BredOrigin(
                    UUID.fromString(tree.getString(MOTHER)),
                    UUID.fromString(tree.getString(FATHER)),
                    tree.findStringList(GRANDPARENTS).orElse(List.of()).stream()
                            .map(UUID::fromString)
                            .collect(Collectors.toUnmodifiableSet()));
            default -> throw new CorruptDataException("Unknown origin kind '" + kind + "'");
        };
    }
}
