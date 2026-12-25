package dev.kwlew.playtime.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.kwlew.playtime.command.executables.ReloadCommand;
import dev.kwlew.playtime.command.executables.ShowCommand;
import dev.kwlew.playtime.command.executables.ViewCommand;
import dev.kwlew.playtime.kernel.LifecycleComponent;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.message.Messages;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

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
        ShowCommand show = new ShowCommand(messages, "playtime.total", playtimes::getPlaytime);
        ReloadCommand reload = new ReloadCommand(plugin, config, messages);
        ViewCommand view = new ViewCommand(plugin, playtimes, messages);

        return Commands.literal("playtime")
                .executes(show)
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("playtime.reload"))
                        .executes(reload))
                .then(Commands.literal("view")
                        .requires(source -> source.getSender().hasPermission("playtime.view"))
                        .executes(show)
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(view)
                                .executes(view)))
                .build();
    }

}
