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
 * small and a server only downloads the one driver it uses. Paper and Folia run it because paper-plugin.yml names it
 * as the {@code loader}; Spigot never sees it. A server that changes its database type gets the new driver on its next
 * start.
 *
 * <p>A library the server already has isn't downloaded: the server's classes come before a plugin's, so the copy
 * would never be used. Paper ships MySQL and SQLite drivers, so only MariaDB and PostgreSQL need one downloaded.
 *
 * <p>The libraries are downloaded without their own dependencies. None of them needs any for what Husbandry does:
 * HikariCP's one is SLF4J, which Paper has, and MySQL's protobuf is only for its X DevAPI.
 */
public final class HusbandryLoader implements PluginLoader {

    static final String CONFIG_FILE = "config.yml";

    /** Matches every group, artifact, classifier and extension. */
    private static final String ANY = "*";
    private static final List<Exclusion> NO_DEPENDENCIES = List.of(new Exclusion(ANY, ANY, ANY, ANY));
    /** Paper's mirror of Maven Central, under Maven Central's usual id and layout. */
    private static final String REPOSITORY_ID = "central";
    private static final String REPOSITORY_LAYOUT = "default";

    @Override
    public void classloader(PluginClasspathBuilder classpath) {
        var context = classpath.getContext();
        var type = DatabaseLibraries.configuredType(context.getDataDirectory().resolve(CONFIG_FILE));
        var server = HusbandryLoader.class.getClassLoader();
        if (canLoad(server, type.driverClass())) {
            context.getLogger().info("Using the {} driver that comes with the server", type.displayName());
        }

        var libraries = DatabaseLibraries.load().toDownload(type, className -> canLoad(server, className));
        if (libraries.isEmpty()) {
            return;
        }
        var resolver = new MavenLibraryResolver();
        // Paper asks plugins to download through its mirror of Maven Central, rather than from Maven Central itself.
        resolver.addRepository(new RemoteRepository.Builder(
                REPOSITORY_ID, REPOSITORY_LAYOUT, MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        for (var coordinates : libraries) {
            resolver.addDependency(new Dependency(new DefaultArtifact(coordinates), null, false, NO_DEPENDENCIES));
        }
        classpath.addLibrary(resolver);
    }

    /** Whether the class can be found, without running any of its code. */
    private static boolean canLoad(ClassLoader loader, String className) {
        try {
            Class.forName(className, false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError exception) {
            return false;
        }
    }
}
