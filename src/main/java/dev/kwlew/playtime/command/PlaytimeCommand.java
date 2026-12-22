package dev.kwlew.playtime.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.message.Messages;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.UUID;
import java.util.function.ToLongFunction;
import java.util.logging.Level;

public class PlaytimeCommand implements LifecycleComponent {

    private final JavaPlugin plugin;
    private final PlaytimeTracker playtimes;
    private final ConfigManager config;
    private final Messages messages;

    public PlaytimeCommand(JavaPlugin plugin, PlaytimeTracker playtimes, ConfigManager config, Messages messages) {
        this.plugin = plugin;
        this.playtimes = playtimes;
        this.config = config;
        this.messages = messages;
    }

    @Override
    public void start() {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(build(), "Shows your playtime"));
    }

    private LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("playtime")
                .executes(show("playtime.total", playtimes::getPlaytime))
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("playtime.reload"))
                        .executes(this::reload))
                .build();
    }

    private int reload(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        try {
            messages.reload();
            config.reload();
            messages.send(sender, "admin.reloaded");
            return Command.SINGLE_SUCCESS;
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Reload failed", ex);
            messages.send(sender, "admin.reload-failed",
                    Placeholder.unparsed("reason", String.valueOf(ex.getMessage())));
            return 0;
        }
    }

    private Command<CommandSourceStack> show(String messageKey, ToLongFunction<UUID> lookup) {
        return context -> {
            CommandSourceStack source = context.getSource();
            if (!(source.getExecutor() instanceof Player player)) {
                messages.send(source.getSender(), "general.players-only");
                return 0;
            }

            Duration time = Duration.ofNanos(lookup.applyAsLong(player.getUniqueId()));
            messages.send(source.getSender(), messageKey, Placeholder.unparsed("time", format(time)));
            return Command.SINGLE_SUCCESS;
        };
    }

    private static String format(Duration time) {
        StringBuilder text = new StringBuilder();
        if (time.toDays() > 0) text.append(time.toDays()).append("d ");
        if (time.toHours() > 0) text.append(time.toHoursPart()).append("h ");
        if (time.toMinutes() > 0) text.append(time.toMinutesPart()).append("m ");
        return text.append(time.toSecondsPart()).append('s').toString();
    }

}
