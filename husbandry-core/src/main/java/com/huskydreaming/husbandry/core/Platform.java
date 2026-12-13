package com.huskydreaming.husbandry.core;

import java.nio.file.Path;
import org.slf4j.Logger;

/** What Husbandry needs from the server platform it runs on. Each platform module binds one. */
public interface Platform {

    /** The folder for Husbandry's own files, such as its database. */
    Path dataFolder();

    /** Where Husbandry writes its log messages. */
    Logger logger();
}
