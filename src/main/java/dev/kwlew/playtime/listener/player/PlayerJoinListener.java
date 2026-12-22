package dev.kwlew.playtime.listener.player;

import dev.kwlew.playtime.listener.ListenerComponent;
import dev.kwlew.playtime.managers.PlaytimeTracker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public class PlayerJoinListener implements ListenerComponent {

    private final JavaPlugin plugin;
    private final PlaytimeTracker playtimes;

    public PlayerJoinListener(JavaPlugin plugin, PlaytimeTracker playtimes) {
        this.plugin = plugin;
        this.playtimes = playtimes;
    }

    @Override
    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        playtimes.putSession(uuid, System.nanoTime());
    }

}
