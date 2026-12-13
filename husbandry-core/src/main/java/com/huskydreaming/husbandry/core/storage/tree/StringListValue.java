package com.huskydreaming.husbandry.core.storage.tree;

import java.util.List;

public record StringListValue(List<String> values) implements DataValue {

    public StringListValue {
        values = List.copyOf(values);
    }
}
