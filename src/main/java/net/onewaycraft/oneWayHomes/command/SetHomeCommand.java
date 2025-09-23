package net.onewaycraft.oneWayHomes.command;

import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * Handles the {@code /sethome <name>} command.
 * <p>
 * If no name is provided and the player has zero homes, defaults to "home".
 */
public final class SetHomeCommand implements CommandExecutor, TabCompleter {

    private final HomeManager homeManager;
    private final LangManager lang;

    public SetHomeCommand(HomeManager homeManager, LangManager lang) {
        this.homeManager = homeManager;
        this.lang = lang;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            lang.send(sender, "player-only");
            return true;
        }

        String name;
        if (args.length == 0) {
            // Default name when no argument provided
            if (homeManager.getCachedHomes(player.getUniqueId()).isEmpty()) {
                name = "home";
            } else {
                lang.send(player, "usage-sethome");
                return true;
            }
        } else {
            name = args[0];
        }

        homeManager.createHome(player, name);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Collections.singletonList("<name>");
        }
        return Collections.emptyList();
    }
}
