package net.onewaycraft.oneWayHomes.manager;

import net.onewaycraft.oneWayHomes.config.ConfigManager;
import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.model.Home;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

/**
 * Handles player teleportation with warmup countdowns and visual/audio effects.
 * <p>
 * Teleportation is always performed on the main server thread.
 * Warmup tasks tick every second and can be cancelled by movement or damage.
 */
public final class TeleportHandler {

    private static final double MOVE_THRESHOLD = 0.5;

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final CooldownManager cooldownManager;

    /**
     * Tracks active warmup tasks per player.
     */
    private final Map<UUID, BukkitTask> warmupTasks = new ConcurrentHashMap<>();

    public TeleportHandler(JavaPlugin plugin, ConfigManager config, LangManager lang,
                           CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.cooldownManager = cooldownManager;
    }

    /**
     * Teleports a player to a home instantly (no warmup) and applies the cooldown.
     * Must be called from the main thread.
     *
     * @param player          the player to teleport
     * @param home            the destination home
     * @param cooldownSeconds the cooldown to apply after teleporting
     */
    public void teleport(Player player, Home home, int cooldownSeconds) {
        Location destination = home.getLocation().toBukkitLocation();
        if (destination == null) {
            lang.send(player, "world-not-found", "name", home.getName());
            return;
        }

        player.teleport(destination);
        lang.send(player, "home-teleported", "name", home.getName());
        playEffects(player, destination);

        if (cooldownSeconds > 0) {
            cooldownManager.setCooldown(player.getUniqueId(), cooldownSeconds);
        }
    }

    /**
     * Starts a warmup countdown before teleporting the player.
     * The warmup can be cancelled by movement or damage (based on config).
     * Must be called from the main thread.
     *
     * @param player          the player to teleport
     * @param home            the destination home
     * @param warmupSeconds   the number of seconds to wait
     * @param cooldownSeconds the cooldown to apply after successful teleport
     */
    public void startWarmup(Player player, Home home, int warmupSeconds, int cooldownSeconds) {
        UUID playerUuid = player.getUniqueId();

        // Cancel any existing warmup
        cancelWarmup(playerUuid);

        Location startLocation = player.getLocation().clone();
        lang.send(player, "warmup-start", "time", String.valueOf(warmupSeconds));

        AtomicInteger remaining = new AtomicInteger(warmupSeconds);

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline()) {
                cancelWarmup(playerUuid);
                return;
            }

            // Check movement
            if (config.isCancelOnMove() && hasMoved(player.getLocation(), startLocation)) {
                lang.send(player, "warmup-cancelled-move");
                cancelWarmup(playerUuid);
                return;
            }

            if (remaining.decrementAndGet() <= 0) {
                cancelWarmup(playerUuid);
                teleport(player, home, cooldownSeconds);
            }
        }, 20L, 20L);

        warmupTasks.put(playerUuid, task);
    }

    /**
     * Checks whether a player currently has an active warmup.
     *
     * @param playerUuid the player's UUID
     * @return {@code true} if a warmup is in progress
     */
    public boolean isWarmingUp(UUID playerUuid) {
        return warmupTasks.containsKey(playerUuid);
    }

    /**
     * Cancels an active warmup for the player (does not send a message).
     *
     * @param playerUuid the player's UUID
     */
    public void cancelWarmup(UUID playerUuid) {
        BukkitTask task = warmupTasks.remove(playerUuid);
        if (task != null) {
            task.cancel();
        }
    }

    /**
     * Cancels all active warmups. Used during plugin shutdown.
     */
    public void cancelAll() {
        warmupTasks.values().forEach(BukkitTask::cancel);
        warmupTasks.clear();
    }

    // ── Effects ─────────────────────────────────────────────────────────

    private void playEffects(Player player, Location location) {
        playSound(player, location);
        spawnParticles(player, location);
    }

    private void playSound(Player player, Location location) {
        String soundName = config.getTeleportSound();
        if (soundName == null || soundName.isEmpty()) {
            return;
        }

        // Use string-based sound to avoid deprecated Sound enum valueOf
        player.playSound(location, soundName.toLowerCase(), 1.0f, 1.0f);
    }

    private void spawnParticles(Player player, Location location) {
        String particleName = config.getTeleportParticle();
        if (particleName == null || particleName.isEmpty()) {
            return;
        }

        try {
            Particle particle = Particle.valueOf(particleName.toUpperCase());
            int count = config.getParticleCount();
            player.getWorld().spawnParticle(particle, location.clone().add(0, 1, 0), count,
                    0.5, 0.5, 0.5, 0.05);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Invalid teleport particle in config: '" + particleName + "'");
        }
    }

    // ── Utility ─────────────────────────────────────────────────────────

    private boolean hasMoved(Location current, Location start) {
        if (!current.getWorld().equals(start.getWorld())) {
            return true;
        }
        double distSq = current.distanceSquared(start);
        return distSq > (MOVE_THRESHOLD * MOVE_THRESHOLD);
    }
}
