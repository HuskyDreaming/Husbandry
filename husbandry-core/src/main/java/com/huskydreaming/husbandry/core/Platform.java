package com.huskydreaming.husbandry.core;

import java.nio.file.Path;
import java.util.concurrent.Executor;
import org.slf4j.Logger;

/** What Husbandry needs from the server platform it runs on. Each platform module provides one. */
public interface Platform {

    /** The folder for Husbandry's own files, such as its database. */
    Path dataFolder();

    /** Where Husbandry writes its log messages. */
    Logger logger();

    /**
     * Runs work off the server's main thread, on the platform's own scheduler. Husbandry never starts threads of its
     * own. Tasks may run in parallel; Husbandry keeps its own work in order.
     */
    Executor backgroundExecutor();
}
