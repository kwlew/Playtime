package dev.kwlew.playtime.managers.afk;

import dev.kwlew.playtime.listener.ListenerComponent;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.message.Messages;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AfkManager implements ListenerComponent {

    private static final long CHECK_TICKS = 20L;

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final Messages messages;
    private final PlaytimeTracker playtimes;
    private final Map<UUID, ActivityHistory> histories = new HashMap<>();
    private final Set<UUID> afk = new HashSet<>();

    public AfkManager(JavaPlugin plugin, ConfigManager config, Messages messages, PlaytimeTracker playtimes) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.playtimes = playtimes;
    }

    @Override
    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getServer().getScheduler().runTaskTimer(plugin,
                () -> plugin.getServer().getOnlinePlayers().forEach(this::check), CHECK_TICKS, CHECK_TICKS);
    }

    public boolean isAfk(UUID uuid) {
        return afk.contains(uuid);
    }

    private void check(Player player) {
        UUID uuid = player.getUniqueId();
        long now = System.nanoTime();
        ActivityHistory history = histories.computeIfAbsent(uuid, id -> new ActivityHistory(now));

        if (player.getVehicle() instanceof Minecart) {
            history.forgetLook();
        } else {
            Location location = player.getLocation();
            history.recordLook(location.getYaw(), location.getPitch(), now);
        }

        long timeout = config.getAfkTimeoutNanos();
        boolean idle = timeout > 0 && now - history.lastActive() > timeout;

        if (idle && afk.add(uuid)) {
            playtimes.endSession(uuid, history.lastActive());
            messages.send(player, "afk.paused");
        } else if (!idle && afk.remove(uuid)) {
            playtimes.startSession(uuid);
            messages.send(player, "afk.resumed");
        }
    }

    private void recordAction(UUID uuid, Object action) {
        ActivityHistory history = histories.get(uuid);
        if (history != null) history.recordAction(action, System.nanoTime());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncChatEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        String letters = PlainTextComponentSerializer.plainText().serialize(event.originalMessage())
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}]", "");

        plugin.getServer().getScheduler().runTask(plugin, () -> recordAction(uuid, letters));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String label = event.getMessage().split(" ", 2)[0].toLowerCase(Locale.ROOT);
        recordAction(event.getPlayer().getUniqueId(), label);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        recordAction(event.getWhoClicked().getUniqueId(),
                List.of(event.getView().getType(), event.getRawSlot(), event.getClick()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        forgetLook(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        forgetLook(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        histories.remove(uuid);
        afk.remove(uuid);
    }

    private void forgetLook(Player player) {
        ActivityHistory history = histories.get(player.getUniqueId());
        if (history != null) history.forgetLook();
    }

}
