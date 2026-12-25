package dev.kwlew.playtime.command.executables;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import dev.kwlew.playtime.managers.files.ConfigManager;
import dev.kwlew.playtime.managers.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public class ReloadCommand implements Command<CommandSourceStack> {

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final Messages messages;

    public ReloadCommand(JavaPlugin plugin, ConfigManager config, Messages messages) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
    }

    @Override
    public int run(CommandContext<CommandSourceStack> context) {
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

}
