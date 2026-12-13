package com.huskydreaming.husbandry.paper.loader;

import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import io.papermc.paper.plugin.configuration.PluginMeta;
import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.library.ClassPathLibrary;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

/** Stands in for Paper while a loader runs: remembers the libraries the loader adds, without downloading them. */
final class RecordingClasspath implements PluginClasspathBuilder, PluginProviderContext {

    private final Path dataDirectory;
    private final List<ClassPathLibrary> libraries = new ArrayList<>();

    RecordingClasspath(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    List<ClassPathLibrary> libraries() {
        return libraries;
    }

    @Override
    public PluginClasspathBuilder addLibrary(ClassPathLibrary library) {
        libraries.add(library);
        return this;
    }

    @Override
    public PluginProviderContext getContext() {
        return this;
    }

    @Override
    public Path getDataDirectory() {
        return dataDirectory;
    }

    @Override
    public PluginMeta getConfiguration() {
        throw new UnsupportedOperationException();
    }

    @Override
    public ComponentLogger getLogger() {
        return ComponentLogger.logger("Husbandry");
    }

    @Override
    public Path getPluginSource() {
        throw new UnsupportedOperationException();
    }
}
