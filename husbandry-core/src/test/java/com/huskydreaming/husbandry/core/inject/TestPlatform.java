package com.huskydreaming.husbandry.core.inject;

import com.huskydreaming.husbandry.core.Platform;
import java.nio.file.Path;
import org.slf4j.Logger;

/** A platform for tests: files go in a temporary folder. */
record TestPlatform(Path dataFolder, Logger logger) implements Platform {
}
