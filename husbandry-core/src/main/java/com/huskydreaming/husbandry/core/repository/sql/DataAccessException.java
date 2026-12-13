package com.huskydreaming.husbandry.core.repository.sql;

import lombok.experimental.StandardException;

/** The database couldn't do what was asked: it couldn't be opened, or a query failed. */
@StandardException
public final class DataAccessException extends RuntimeException {
}
