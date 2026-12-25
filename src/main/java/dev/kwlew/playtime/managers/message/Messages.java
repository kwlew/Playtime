package dev.kwlew.playtime.managers.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.logging.Level;
import java.util.regex.Pattern;

public class Messages {

    private static final String FILE_NAME = "messages.yml";
    private static final Pattern COLOR = Pattern.compile("\\{([a-z]+)}");

    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private YamlConfiguration messages;

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), FILE_NAME);
        if (!file.exists()) plugin.saveResource(FILE_NAME, false);

        YamlConfiguration loaded = new YamlConfiguration();
        try (Reader bundled = new InputStreamReader(Objects.requireNonNull(plugin.getResource(FILE_NAME)), StandardCharsets.UTF_8)) {
            loaded.load(file);
            loaded.setDefaults(YamlConfiguration.loadConfiguration(bundled));
        } catch (IOException | InvalidConfigurationException ex) {
            throw new IllegalStateException("Cannot load " + FILE_NAME, ex);
        }
        messages = loaded;
    }

    public void send(CommandSender audience, String key, TagResolver... placeholders) {
        String raw = getString(key, "<missing message: " + key + ">");
        if (raw.isEmpty()) return;

        audience.sendMessage(render(key, raw, placeholders));
    }

    private Component render(String key, String raw, TagResolver... placeholders) {
        try {
            Component prefix = miniMessage.deserialize(expandColors(getString("prefix", "")));
            return miniMessage.deserialize(expandColors(raw),
                    TagResolver.resolver(placeholders), Placeholder.component("prefix", prefix));
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not render message '" + key + "'", ex);
            return Component.text(raw);
        }
    }

    private String getString(String key, String fallback) {
        String value = messages.getString(key);
        return value == null ? fallback : value;
    }

    private String expandColors(String raw) {
        return COLOR.matcher(raw).replaceAll(match -> getString("colors." + match.group(1), "white"));
    }

}
