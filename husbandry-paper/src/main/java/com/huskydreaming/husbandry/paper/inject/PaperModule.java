package com.huskydreaming.husbandry.paper.inject;

import com.google.inject.AbstractModule;
import com.huskydreaming.husbandry.core.Platform;
import com.huskydreaming.husbandry.core.inject.CoreModule;
import com.huskydreaming.husbandry.paper.PaperPlatform;
import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.Plugin;

/** Binds what Husbandry needs from Paper. Use it together with {@link CoreModule}. */
@RequiredArgsConstructor
public final class PaperModule extends AbstractModule {

    private final Plugin plugin;

    @Override
    protected void configure() {
        bind(Plugin.class).toInstance(plugin);
        bind(Platform.class).to(PaperPlatform.class);
    }
}
