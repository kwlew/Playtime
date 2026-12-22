package dev.kwlew.playtime.managers.playtime;

import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.files.PlayerFileManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class PlaytimeTracker implements LifecycleComponent {

    private static final long TICKS_PER_MINUTE = 20L * 60L;

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final PlayerFileManager files;
    private final Map<UUID, PlayerStats> stats = new ConcurrentHashMap<>();

    public PlaytimeTracker(JavaPlugin plugin, ConfigManager config, PlayerFileManager files) {
        this.plugin = plugin;
        this.config = config;
        this.files = files;
    }

    @Override
    public void start() {
        plugin.getServer().getOnlinePlayers().forEach(player -> startSession(player.getUniqueId()));
        scheduleAutosave();
    }

    @Override
    public void shutdown() {
        saveOnline();
    }

    public void startSession(UUID uuid) {
        stats.put(uuid, getStats(uuid).startSession());
    }

    public void endSession(UUID uuid) {
        endSession(uuid, System.nanoTime());
    }

    public void endSession(UUID uuid, long endTime) {
        PlayerStats ended = getStats(uuid).endSession(endTime);
        stats.put(uuid, ended);
        files.save(uuid, ended);
    }

    public void saveOnline() {
        stats.forEach((uuid, current) -> {
            if (current.isOnline()) files.save(uuid, current);
        });
    }

    public PlayerStats getStats(UUID uuid) {
        return stats.computeIfAbsent(uuid, files::load);
    }

    public long getSessionTime(UUID uuid) {
        return getStats(uuid).getSessionTime();
    }

    public long getPlaytime(UUID uuid) {
        return getStats(uuid).getTotalPlaytime();
    }

    public long getPlaytimeToday(UUID uuid) {
        return getStats(uuid).getPlaytimeSince(LocalDate.now());
    }

    public long getPlaytimeThisWeek(UUID uuid) {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return getStats(uuid).getPlaytimeSince(monday);
    }

    public long getPlaytimeThisMonth(UUID uuid) {
        return getStats(uuid).getPlaytimeSince(LocalDate.now().withDayOfMonth(1));
    }

    public long getPlaytimeThisYear(UUID uuid) {
        return getStats(uuid).getPlaytimeSince(LocalDate.now().withDayOfYear(1));
    }

    public long getPlaytimeSeconds(UUID uuid) {
        return TimeUnit.NANOSECONDS.toSeconds(getPlaytime(uuid));
    }

    private void scheduleAutosave() {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            saveOnline();
            scheduleAutosave();
        }, config.getAutosaveMinutes() * TICKS_PER_MINUTE);
    }

}
