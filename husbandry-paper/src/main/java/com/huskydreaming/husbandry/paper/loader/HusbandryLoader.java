package com.huskydreaming.husbandry.paper.loader;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import java.util.List;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.graph.Exclusion;
import org.eclipse.aether.repository.RemoteRepository;

/**
 * Downloads HikariCP and the driver for the database in config.yml before the plugin loads, so the plugin jar stays
 * small and a server only downloads the one driver it uses. Paper runs it because plugin.yml names it as
 * {@code paper-plugin-loader}. A server that changes its database type gets the new driver on its next start.
 *
 * <p>The libraries are downloaded without their own dependencies. None of them needs any for what Husbandry does:
 * HikariCP's one is SLF4J, which Paper has, and MySQL's protobuf is only for its X DevAPI.
 */
public final class HusbandryLoader implements PluginLoader {

    static final String CONFIG_FILE = "config.yml";

    private static final List<Exclusion> NO_DEPENDENCIES = List.of(new Exclusion("*", "*", "*", "*"));

    @Override
    public void classloader(PluginClasspathBuilder classpath) {
        var resolver = new MavenLibraryResolver();
        // Paper asks plugins to download through its mirror of Maven Central, rather than from Maven Central itself.
        resolver.addRepository(new RemoteRepository.Builder(
                "central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        var configFile = classpath.getContext().getDataDirectory().resolve(CONFIG_FILE);
        for (var coordinates : DatabaseLibraries.load().forConfig(configFile)) {
            resolver.addDependency(new Dependency(new DefaultArtifact(coordinates), null, false, NO_DEPENDENCIES));
        }
        classpath.addLibrary(resolver);
    }
}
