package dev.kwlew.playtime.listener.player;

import dev.kwlew.playtime.listener.ListenerComponent;
import dev.kwlew.playtime.managers.afk.AfkManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class PlayerAFKMonitor implements ListenerComponent {

    private final JavaPlugin plugin;
    private final AfkManager afk;

    public PlayerAFKMonitor(JavaPlugin plugin, AfkManager afk) {
        this.plugin = plugin;
        this.afk = afk;
    }

    @Override
    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncChatEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        String letters = PlainTextComponentSerializer.plainText().serialize(event.originalMessage())
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}]", "");

        plugin.getServer().getScheduler().runTask(plugin, () -> afk.recordAction(uuid, letters));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String label = event.getMessage().split(" ", 2)[0].toLowerCase(Locale.ROOT);
        afk.recordAction(event.getPlayer().getUniqueId(), label);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        afk.recordAction(event.getWhoClicked().getUniqueId(),
                List.of(event.getView().getType(), event.getRawSlot(), event.getClick()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        afk.forgetLook(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        afk.forgetLook(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        afk.forget(event.getPlayer().getUniqueId());
    }

}
