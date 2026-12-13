package com.huskydreaming.husbandry.core;

import java.nio.file.Path;
import java.util.concurrent.Executor;
import org.slf4j.Logger;

/** A platform for tests: files go in a temporary folder. */
record TestPlatform(Path dataFolder, Logger logger, Executor backgroundExecutor) implements Platform {
}
