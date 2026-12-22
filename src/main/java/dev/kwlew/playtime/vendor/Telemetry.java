package dev.kwlew.playtime.vendor;

import dev.kwlew.playtime.kernel.LifecycleComponent;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

public class Telemetry implements LifecycleComponent {

    private final JavaPlugin plugin;
    private final int bStats_ID;

    public Telemetry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.bStats_ID = 36190;
    }

    @Override
    public void start() {
        plugin.getLogger().info("Telemetry started");
        Metrics metrics = new Metrics(plugin, bStats_ID);
    }

}
