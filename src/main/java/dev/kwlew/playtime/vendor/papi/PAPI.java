package dev.kwlew.playtime.vendor.papi;

import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import org.bukkit.plugin.java.JavaPlugin;

public class PAPI implements LifecycleComponent {

    private final JavaPlugin plugin;
    private final PlaytimeTracker playtimes;

    public PAPI(JavaPlugin plugin, PlaytimeTracker playtimes) {
        this.plugin = plugin;
        this.playtimes = playtimes;
    }

    @Override
    public void start() {
        plugin.getLogger().info("Starting PlaceholderAPI hook.");

        if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaytimeExpansion(plugin, playtimes).register();
            plugin.getLogger().info("PlaceholderAPI hook enabled.");
            return;
        }

        plugin.getLogger().warning("PlaceholderAPI is not installed!");
    }

}
