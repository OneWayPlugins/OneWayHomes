package net.onewaycraft.oneWayHomes.listener;

import net.onewaycraft.oneWayHomes.config.ConfigManager;
import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.manager.CooldownManager;
import net.onewaycraft.oneWayHomes.manager.HomeManager;
import net.onewaycraft.oneWayHomes.manager.TeleportHandler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Handles player lifecycle events for cache management,
 * warmup cancellation on damage, and cleanup on quit.
 */
public final class PlayerListener implements Listener {

    private final JavaPlugin plugin;
    private final HomeManager homeManager;
    private final TeleportHandler teleportHandler;
    private final CooldownManager cooldownManager;
    private final ConfigManager config;
    private final LangManager lang;

    public PlayerListener(JavaPlugin plugin, HomeManager homeManager,
                          TeleportHandler teleportHandler, CooldownManager cooldownManager,
                          ConfigManager config, LangManager lang) {
        this.plugin = plugin;
        this.homeManager = homeManager;
        this.teleportHandler = teleportHandler;
        this.cooldownManager = cooldownManager;
        this.config = config;
        this.lang = lang;
    }

    /**
     * Pre-loads the player's homes into cache on join (async).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                homeManager.loadCache(event.getPlayer().getUniqueId())
        );
    }

    /**
     * Cleans up cache, warmups, and cooldowns when a player disconnects.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        homeManager.unloadCache(player.getUniqueId());
        teleportHandler.cancelWarmup(player.getUniqueId());
        cooldownManager.removeCooldown(player.getUniqueId());
    }

    /**
     * Cancels warmup teleportation when the player takes damage (if configured).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!config.isCancelOnDamage()) {
            return;
        }

        if (teleportHandler.isWarmingUp(player.getUniqueId())) {
            teleportHandler.cancelWarmup(player.getUniqueId());
            lang.send(player, "warmup-cancelled-damage");
        }
    }
}
