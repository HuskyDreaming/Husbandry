package com.huskydreaming.husbandry.core.storage.tree;

import java.util.Objects;

public record StringValue(String value) implements DataValue {

    public StringValue {
        Objects.requireNonNull(value, "value");
    }
}
