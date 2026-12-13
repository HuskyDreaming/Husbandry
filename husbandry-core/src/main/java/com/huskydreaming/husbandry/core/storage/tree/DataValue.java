package com.huskydreaming.husbandry.core.storage.tree;

/**
 * One value in a {@link DataTree}. These six kinds are all Husbandry ever stores, so a platform only has to know how to
 * store these.
 */
public sealed interface DataValue permits IntValue, LongValue, StringValue, IntListValue, StringListValue, TreeValue {
}
