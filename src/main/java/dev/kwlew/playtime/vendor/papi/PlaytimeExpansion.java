package dev.kwlew.playtime.vendor.papi;

import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.UUID;

public class PlaytimeExpansion extends PlaceholderExpansion {

    private final JavaPlugin plugin;
    private final PlaytimeTracker playtimes;

    public PlaytimeExpansion(JavaPlugin plugin, PlaytimeTracker playtimes) {
        this.plugin = plugin;
        this.playtimes = playtimes;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "playtime";
    }

    @Override
    public @NotNull String getAuthor() {
        return "kwlew";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return null;

        UUID uuid = player.getUniqueId();

        return switch (params.toLowerCase(Locale.ROOT)) {
            case "total" -> "placeholder";
            case "days" -> "placeholder";
            case "hours" -> "placeholder";
            case "seconds" -> Long.toString(playtimes.getPlaytimeSeconds(uuid));
            default -> null;
        };
    }
}
