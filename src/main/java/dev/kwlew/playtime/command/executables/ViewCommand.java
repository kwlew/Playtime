package dev.kwlew.playtime.command.executables;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.kwlew.playtime.managers.message.Messages;
import dev.kwlew.playtime.managers.playtime.PlaytimeTracker;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class ViewCommand implements Command<CommandSourceStack>, SuggestionProvider<CommandSourceStack> {

    private final JavaPlugin plugin;
    private final PlaytimeTracker playtimes;
    private final Messages messages;

    public ViewCommand(JavaPlugin plugin, PlaytimeTracker playtimes, Messages messages) {
        this.plugin = plugin;
        this.playtimes = playtimes;
        this.messages = messages;
    }

    @Override
    public int run(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        String name = StringArgumentType.getString(context, "player");
        OfflinePlayer target = plugin.getServer().getOfflinePlayerIfCached(name);
        if (target == null) {
            messages.send(sender, "general.player-not-found", Placeholder.unparsed("player", name));
            return 0;
        }

        Duration time = Duration.ofNanos(playtimes.getPlaytime(target.getUniqueId()));
        messages.send(sender, "playtime.other",
                Placeholder.unparsed("player", Objects.requireNonNullElse(target.getName(), name)),
                Placeholder.unparsed("time", DurationFormat.format(time)));
        return Command.SINGLE_SUCCESS;
    }

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<CommandSourceStack> context,
                                                         SuggestionsBuilder builder) {
        String typed = builder.getRemainingLowerCase();
        plugin.getServer().getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

}
