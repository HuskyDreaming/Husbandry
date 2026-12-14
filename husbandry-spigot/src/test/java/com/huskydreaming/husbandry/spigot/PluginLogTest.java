package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PluginLogTest {

    private final List<LogRecord> records = new ArrayList<>();
    private Logger logger;
    private PluginLog log;

    @BeforeEach
    void setUp() {
        logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.INFO);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord logRecord) {
                records.add(logRecord);
            }

            @Override
            public void flush() {
                // Nothing is buffered.
            }

            @Override
            public void close() {
                // Nothing to release.
            }
        });
        log = new PluginLog(logger);
    }

    @Test
    void writesEachLineToThePluginsLoggerWithItsArgumentsFilledIn() {
        log.info("Running on {} with {} languages", "Spigot", 2);

        assertThat(records).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.INFO);
            assertThat(line.getMessage()).isEqualTo("Running on Spigot with 2 languages");
        });
    }

    @Test
    void keepsTheErrorThatCausedALine() {
        var cause = new IllegalStateException("no database");

        log.error("Husbandry can't use its database: {}", cause.getMessage(), cause);

        assertThat(records).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.SEVERE);
            assertThat(line.getMessage()).isEqualTo("Husbandry can't use its database: no database");
            assertThat(line.getThrown()).isSameAs(cause);
        });
    }

    @Test
    void leavesOutWhatThePluginsLoggerWouldnt() {
        log.debug("details");
        log.warn("careful");

        assertThat(log.isDebugEnabled()).isFalse();
        assertThat(log.isWarnEnabled()).isTrue();
        assertThat(records).extracting(LogRecord::getLevel).containsExactly(Level.WARNING);
    }
}
