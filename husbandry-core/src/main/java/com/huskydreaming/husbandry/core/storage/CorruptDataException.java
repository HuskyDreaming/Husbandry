package com.huskydreaming.husbandry.core.storage;

import lombok.experimental.StandardException;

/** Stored data that can't be read: a value is missing or the wrong kind, or the format is one this version doesn't know. */
@StandardException
public final class CorruptDataException extends RuntimeException {
}
