package net.onewaycraft.oneWayHomes.command;

import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles the {@code /homes} command.
 * <p>
 * Lists all of the player's saved homes along with their count and limit.
 */
public final class HomesCommand implements CommandExecutor {

    private final HomeManager homeManager;
    private final LangManager lang;

    public HomesCommand(HomeManager homeManager, LangManager lang) {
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

        homeManager.listHomes(player);
        return true;
    }
}
