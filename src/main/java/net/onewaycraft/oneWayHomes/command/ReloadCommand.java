package net.onewaycraft.oneWayHomes.command;

import net.onewaycraft.oneWayHomes.config.ConfigManager;
import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.manager.CooldownManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * Handles the {@code /owhreload} command.
 * <p>
 * Reloads config.yml and lang.yml and clears all caches.
 * Executable from both the console and in-game (with permission).
 */
public final class ReloadCommand implements CommandExecutor {

    private final ConfigManager configManager;
    private final LangManager langManager;
    private final HomeManager homeManager;
    private final CooldownManager cooldownManager;

    public ReloadCommand(ConfigManager configManager, LangManager langManager,
                         HomeManager homeManager, CooldownManager cooldownManager) {
        this.configManager = configManager;
        this.langManager = langManager;
        this.homeManager = homeManager;
        this.cooldownManager = cooldownManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        configManager.reload();
        langManager.reload();
        homeManager.clearCache();
        cooldownManager.clearAll();

        langManager.send(sender, "reload-success");
        return true;
    }
}
