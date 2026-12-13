package com.huskydreaming.husbandry.core.storage.holder;

import java.util.UUID;

/** An animal that can carry Husbandry's data. */
public interface AnimalHolder extends DataHolder {

    /** The animal's entity UUID. */
    UUID id();
}
