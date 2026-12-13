package com.huskydreaming.husbandry.core.storage.tree;

import java.util.List;

public record IntListValue(List<Integer> values) implements DataValue {

    public IntListValue {
        values = List.copyOf(values);
    }
}
