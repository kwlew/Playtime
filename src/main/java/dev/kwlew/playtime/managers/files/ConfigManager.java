package dev.kwlew.playtime.managers.files;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;

public class ConfigManager {

    private final JavaPlugin plugin;
    private long autosaveMinutes;
    private long afkTimeoutNanos;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        autosaveMinutes = Math.max(1, plugin.getConfig().getLong("autosave-minutes"));
        afkTimeoutNanos = TimeUnit.MINUTES.toNanos(plugin.getConfig().getLong("afk-timeout-minutes"));
    }

    public long getAutosaveMinutes() {
        return autosaveMinutes;
    }

    public long getAfkTimeoutNanos() {
        return afkTimeoutNanos;
    }

}
