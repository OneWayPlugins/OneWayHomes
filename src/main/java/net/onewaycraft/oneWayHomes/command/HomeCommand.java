package net.onewaycraft.oneWayHomes.command;

import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import net.onewaycraft.oneWayHomes.model.Home;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles the {@code /home [name]} command.
 * <p>
 * If the player has exactly one home, the name argument is optional.
 */
public final class HomeCommand implements CommandExecutor, TabCompleter {

    private final HomeManager homeManager;
    private final LangManager lang;

    public HomeCommand(HomeManager homeManager, LangManager lang) {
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

        if (args.length == 0) {
            homeManager.teleportToDefaultHome(player);
        } else {
            homeManager.teleportHome(player, args[0]);
        }

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return Collections.emptyList();
        }

        String prefix = args[0].toLowerCase();
        return homeManager.getCachedHomes(player.getUniqueId()).stream()
                .map(Home::getName)
                .filter(name -> name.toLowerCase().startsWith(prefix))
                .collect(Collectors.toList());
    }
}
