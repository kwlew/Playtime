package dev.kwlew.playtime.managers.files;

import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.playtime.PlayerStats;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class PlayerFileManager implements LifecycleComponent {

    private static final String DAYS = "days";

    private final JavaPlugin plugin;
    private final Path folder;
    private final ExecutorService writer = Executors.newSingleThreadExecutor();

    public PlayerFileManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("players");
    }

    @Override
    public void shutdown() {
        writer.close();
    }

    public PlayerStats load(UUID uuid) {
        Path file = fileOf(uuid);
        if (Files.notExists(file)) return PlayerStats.EMPTY;

        try {
            return read(file);
        } catch (IOException | InvalidConfigurationException | DateTimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not read " + file + ", moving it aside", ex);
            moveAside(file);
            return PlayerStats.EMPTY;
        }
    }

    public void save(UUID uuid, PlayerStats stats) {
        YamlConfiguration yaml = new YamlConfiguration();
        new TreeMap<>(stats.getDays()).forEach((day, nanos) ->
                yaml.set(DAYS + "." + day, TimeUnit.NANOSECONDS.toMillis(nanos)));

        String content = yaml.saveToString();
        writer.execute(() -> write(fileOf(uuid), content));
    }

    private PlayerStats read(Path file) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(Files.readString(file));

        Map<LocalDate, Long> days = new HashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection(DAYS);
        if (section != null) {
            for (String day : section.getKeys(false)) {
                days.put(LocalDate.parse(day), TimeUnit.MILLISECONDS.toNanos(section.getLong(day)));
            }
        }
        return new PlayerStats(days);
    }

    private void write(Path file, String content) {
        try {
            Files.createDirectories(folder);
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, content);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + file, ex);
        }
    }

    private void moveAside(Path file) {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis()));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private Path fileOf(UUID uuid) {
        return folder.resolve(uuid + ".yml");
    }

}
