package dev.kwlew.playtime.managers.afk;

import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.message.Messages;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import org.bukkit.Location;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AfkManager implements LifecycleComponent {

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

    public void recordAction(UUID uuid, Object action) {
        ActivityHistory history = histories.get(uuid);
        if (history != null) history.recordAction(action, System.nanoTime());
    }

    public void forget(UUID uuid) {
        histories.remove(uuid);
        afk.remove(uuid);
    }

    public void forgetLook(UUID uuid) {
        ActivityHistory history = histories.get(uuid);
        if (history != null) history.forgetLook();
    }

}
