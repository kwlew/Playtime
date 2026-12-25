package dev.kwlew.playtime;

import dev.kwlew.playtime.command.PlaytimeCommand;
import dev.kwlew.playtime.kernel.Bootstrap;
import dev.kwlew.playtime.listener.player.PlayerAFKMonitor;
import dev.kwlew.playtime.listener.player.PlayerJoinListener;
import dev.kwlew.playtime.listener.player.PlayerQuitListener;
import dev.kwlew.playtime.managers.afk.AfkManager;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import dev.kwlew.playtime.vendor.Telemetry;
import dev.kwlew.playtime.vendor.papi.PAPI;
import org.bukkit.plugin.java.JavaPlugin;

public final class Playtime extends JavaPlugin {

    private long start;
    private Bootstrap bootstrap;

    @Override
    public void onEnable() {
        start = System.currentTimeMillis();
        if (!VersionSupport.supports(getServer().getBukkitVersion())) {
            getLogger().severe("This version is not supported by Playtime!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            bootstrap = new Bootstrap(this.getLogger());
            bootstrap.init(services -> {
                services.register(JavaPlugin.class, this);
                services.register(Playtime.class, this);
                services.resolve(Telemetry.class);
                services.resolve(PAPI.class);
                services.resolve(PlayerJoinListener.class);
                services.resolve(PlayerQuitListener.class);
                services.resolve(PlaytimeCommand.class);

                services.resolve(PlaytimeTracker.class);
                services.resolve(AfkManager.class);
                services.resolve(PlayerAFKMonitor.class);
            });
        } catch (Throwable ex) {
            getLogger().severe(ex.getMessage());

            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        logStartupTime();
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling Playtime!");
        if (bootstrap != null) bootstrap.shutdown();
    }

    private void logStartupTime() {
        long time = System.currentTimeMillis() - start;

        getLogger().info("Playtime enabled! (Took " + time + "ms)");
    }
}
