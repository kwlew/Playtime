package dev.kwlew.playtime.command.executables;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import dev.kwlew.playtime.managers.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.UUID;
import java.util.function.ToLongFunction;

public class ShowCommand implements Command<CommandSourceStack> {

    private final Messages messages;
    private final String messageKey;
    private final ToLongFunction<UUID> lookup;

    public ShowCommand(Messages messages, String messageKey, ToLongFunction<UUID> lookup) {
        this.messages = messages;
        this.messageKey = messageKey;
        this.lookup = lookup;
    }

    @Override
    public int run(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!(source.getExecutor() instanceof Player player)) {
            messages.send(source.getSender(), "general.players-only");
            return 0;
        }

        Duration time = Duration.ofNanos(lookup.applyAsLong(player.getUniqueId()));
        messages.send(source.getSender(), messageKey, Placeholder.unparsed("time", DurationFormat.format(time)));
        return Command.SINGLE_SUCCESS;
    }

}
