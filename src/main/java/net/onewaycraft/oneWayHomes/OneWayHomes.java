package net.onewaycraft.oneWayHomes;

import net.onewaycraft.oneWayHomes.command.*;
import net.onewaycraft.oneWayHomes.config.ConfigManager;
import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.database.DatabaseFactory;
import net.onewaycraft.oneWayHomes.database.DatabaseProvider;
import net.onewaycraft.oneWayHomes.listener.PlayerListener;
import net.onewaycraft.oneWayHomes.manager.CooldownManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import net.onewaycraft.oneWayHomes.manager.TeleportHandler;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * Main plugin class for OneWayHomes.
 * <p>
 * Initializes all subsystems in the correct order and wires them together.
 */
public final class OneWayHomes extends JavaPlugin {

    private ConfigManager configManager;
    private LangManager langManager;
    private DatabaseProvider databaseProvider;
    private CooldownManager cooldownManager;
    private TeleportHandler teleportHandler;
    private HomeManager homeManager;

    @Override
    public void onEnable() {
        try {
            initializeConfig();
            initializeDatabase();
            initializeManagers();
            registerCommands();
            registerListeners();

            getLogger().info("OneWayHomes v" + getPluginMeta().getVersion() + " enabled!");
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Failed to enable OneWayHomes. Disabling plugin.", e);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (teleportHandler != null) {
            teleportHandler.cancelAll();
        }

        if (databaseProvider != null) {
            databaseProvider.shutdown();
        }

        getLogger().info("OneWayHomes disabled.");
    }

    // ── Initialization ──────────────────────────────────────────────────

    private void initializeConfig() {
        configManager = new ConfigManager(this);
        langManager = new LangManager(this);
    }

    private void initializeDatabase() throws Exception {
        databaseProvider = DatabaseFactory.create(configManager, getLogger());
        databaseProvider.initialize();
    }

    private void initializeManagers() {
        cooldownManager = new CooldownManager();
        teleportHandler = new TeleportHandler(this, configManager, langManager, cooldownManager);
        homeManager = new HomeManager(this, databaseProvider, configManager, langManager,
                teleportHandler, cooldownManager);
    }

    // ── Registration ────────────────────────────────────────────────────

    private void registerCommands() {
        SetHomeCommand setHomeCmd = new SetHomeCommand(homeManager, langManager);
        HomeCommand homeCmd = new HomeCommand(homeManager, langManager);
        DelHomeCommand delHomeCmd = new DelHomeCommand(homeManager, langManager);
        HomesCommand homesCmd = new HomesCommand(homeManager, langManager);
        ReloadCommand reloadCmd = new ReloadCommand(configManager, langManager, homeManager, cooldownManager);

        registerCommand("sethome", setHomeCmd, setHomeCmd);
        registerCommand("home", homeCmd, homeCmd);
        registerCommand("delhome", delHomeCmd, delHomeCmd);
        registerCommand("homes", homesCmd, null);
        registerCommand("owhreload", reloadCmd, null);
    }

    private void registerCommand(String name, CommandExecutor executor, TabCompleter tabCompleter) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '/" + name + "' is not registered in plugin.yml!");
            return;
        }

        command.setExecutor(executor);
        if (tabCompleter != null) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void registerListeners() {
        PlayerListener playerListener = new PlayerListener(
                this, homeManager, teleportHandler, cooldownManager, configManager, langManager);
        getServer().getPluginManager().registerEvents(playerListener, this);
    }
}
