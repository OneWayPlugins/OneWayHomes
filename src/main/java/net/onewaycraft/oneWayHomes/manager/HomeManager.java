package net.onewaycraft.oneWayHomes.manager;

import net.onewaycraft.oneWayHomes.api.event.HomeCreateEvent;
import net.onewaycraft.oneWayHomes.api.event.HomeDeleteEvent;
import net.onewaycraft.oneWayHomes.api.event.HomeTeleportEvent;
import net.onewaycraft.oneWayHomes.config.ConfigManager;
import net.onewaycraft.oneWayHomes.config.LangManager;
import net.onewaycraft.oneWayHomes.database.DatabaseProvider;
import net.onewaycraft.oneWayHomes.model.Home;
import net.onewaycraft.oneWayHomes.model.HomeLocation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Central business-logic manager for home operations.
 * <p>
 * Orchestrates validation, event firing, database persistence, and teleportation.
 * Uses an in-memory cache pre-loaded on player join for fast tab-completion reads.
 */
public final class HomeManager {

    private static final Pattern VALID_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");
    private static final int MAX_NAME_LENGTH = 32;

    private final JavaPlugin plugin;
    private final DatabaseProvider database;
    private final ConfigManager config;
    private final LangManager lang;
    private final TeleportHandler teleportHandler;
    private final CooldownManager cooldownManager;

    /**
     * In-memory cache of player homes, pre-loaded on join and invalidated on mutation.
     */
    private final Map<UUID, List<Home>> homeCache = new ConcurrentHashMap<>();

    public HomeManager(JavaPlugin plugin, DatabaseProvider database, ConfigManager config,
                       LangManager lang, TeleportHandler teleportHandler,
                       CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.database = database;
        this.config = config;
        this.lang = lang;
        this.teleportHandler = teleportHandler;
        this.cooldownManager = cooldownManager;
    }

    // ── Home Creation ───────────────────────────────────────────────────

    /**
     * Creates a home for the player. Validates name, checks limits, fires
     * {@link HomeCreateEvent}, then persists asynchronously.
     * <p>
     * Must be called from the main thread (fires Bukkit event).
     *
     * @param player the player creating the home
     * @param name   the home name
     */
    public void createHome(Player player, String name) {
        // Quick validations (main thread, no DB needed)
        if (!isValidName(name)) {
            lang.send(player, "home-name-invalid");
            return;
        }

        if (name.length() > MAX_NAME_LENGTH) {
            lang.send(player, "home-name-too-long");
            return;
        }

        // Capture location on main thread (safe)
        HomeLocation location = HomeLocation.fromBukkitLocation(player.getLocation());
        Home home = Home.create(player.getUniqueId(), name, location);

        // Fire cancellable event on main thread
        HomeCreateEvent event = new HomeCreateEvent(player, home);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        // Async: database checks and persistence
        UUID ownerUuid = player.getUniqueId();
        runAsync(() -> {
            if (database.getHome(ownerUuid, name).isPresent()) {
                lang.send(player, "home-already-exists", "name", name);
                return;
            }

            int count = database.getHomeCount(ownerUuid);
            int maxHomes = getMaxHomes(player);
            if (maxHomes != -1 && count >= maxHomes) {
                lang.send(player, "home-limit-reached",
                        "count", String.valueOf(count),
                        "max", String.valueOf(maxHomes));
                return;
            }

            database.saveHome(home);
            invalidateCache(ownerUuid);
            lang.send(player, "home-set", "name", name);
        });
    }

    // ── Home Deletion ───────────────────────────────────────────────────

    /**
     * Deletes a home by name. Fires {@link HomeDeleteEvent} before removal.
     * <p>
     * Must be called from the main thread.
     *
     * @param player the player deleting the home
     * @param name   the home name
     */
    public void deleteHome(Player player, String name) {
        UUID ownerUuid = player.getUniqueId();

        runAsync(() -> {
            Optional<Home> optHome = database.getHome(ownerUuid, name);
            if (optHome.isEmpty()) {
                lang.send(player, "home-not-found", "name", name);
                return;
            }

            Home home = optHome.get();

            // Fire event on main thread
            runSync(() -> {
                HomeDeleteEvent event = new HomeDeleteEvent(player, home);
                Bukkit.getPluginManager().callEvent(event);
                if (event.isCancelled()) {
                    return;
                }

                // Delete async
                runAsync(() -> {
                    database.deleteHome(home.getId());
                    invalidateCache(ownerUuid);
                    lang.send(player, "home-deleted", "name", name);
                });
            });
        });
    }

    // ── Home Teleportation ──────────────────────────────────────────────

    /**
     * Teleports the player to a specific home by name.
     *
     * @param player the player to teleport
     * @param name   the home name
     */
    public void teleportHome(Player player, String name) {
        UUID ownerUuid = player.getUniqueId();

        runAsync(() -> {
            Optional<Home> optHome = database.getHome(ownerUuid, name);
            if (optHome.isEmpty()) {
                lang.send(player, "home-not-found", "name", name);
                return;
            }

            runSync(() -> performTeleport(player, optHome.get()));
        });
    }

    /**
     * Teleports the player to their only home, or shows an error/usage message.
     * If the player has exactly one home, teleports without requiring a name.
     *
     * @param player the player to teleport
     */
    public void teleportToDefaultHome(Player player) {
        UUID ownerUuid = player.getUniqueId();

        runAsync(() -> {
            List<Home> homes = database.getHomes(ownerUuid);

            if (homes.isEmpty()) {
                lang.send(player, "home-list-empty");
            } else if (homes.size() == 1) {
                runSync(() -> performTeleport(player, homes.getFirst()));
            } else {
                lang.send(player, "usage-home");
            }
        });
    }

    /**
     * Performs the actual teleportation with event firing, cooldown check, and warmup.
     * Must be called from the main thread.
     */
    private void performTeleport(Player player, Home home) {
        // Fire cancellable event
        HomeTeleportEvent event = new HomeTeleportEvent(player, home);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        UUID playerUuid = player.getUniqueId();

        // Check cooldown (bypass permission)
        if (!player.hasPermission("onewayhomes.bypass.cooldown")
                && cooldownManager.isOnCooldown(playerUuid)) {
            long remaining = cooldownManager.getRemainingCooldown(playerUuid);
            lang.send(player, "cooldown-active", "time", String.valueOf(remaining));
            return;
        }

        int cooldown = getCooldown(player);
        int warmup = config.getWarmupTime();

        if (warmup > 0 && !player.hasPermission("onewayhomes.bypass.warmup")) {
            teleportHandler.startWarmup(player, home, warmup, cooldown);
        } else {
            teleportHandler.teleport(player, home, cooldown);
        }
    }

    // ── Home Listing ────────────────────────────────────────────────────

    /**
     * Lists all homes for the player, showing count and limit.
     *
     * @param player the player requesting the list
     */
    public void listHomes(Player player) {
        UUID ownerUuid = player.getUniqueId();

        runAsync(() -> {
            List<Home> homes = database.getHomes(ownerUuid);
            int maxHomes = getMaxHomes(player);
            String maxStr = maxHomes == -1 ? "∞" : String.valueOf(maxHomes);

            if (homes.isEmpty()) {
                lang.send(player, "home-list-empty");
                return;
            }

            player.sendMessage(lang.get("home-list-header",
                    "count", String.valueOf(homes.size()),
                    "max", maxStr));

            for (Home home : homes) {
                player.sendMessage(lang.getWithoutPrefix("home-list-entry", "name", home.getName()));
            }
        });
    }

    // ── Cache Management ────────────────────────────────────────────────

    /**
     * Pre-loads a player's homes into the cache. Should be called async on player join.
     */
    public void loadCache(UUID playerUuid) {
        List<Home> homes = database.getHomes(playerUuid);
        homeCache.put(playerUuid, List.copyOf(homes));
    }

    /**
     * Removes a player's homes from the cache.
     */
    public void unloadCache(UUID playerUuid) {
        homeCache.remove(playerUuid);
    }

    /**
     * Returns the cached home list for tab completion.
     *
     * @param playerUuid the player's UUID
     * @return the cached list, or an empty list if not cached
     */
    public List<Home> getCachedHomes(UUID playerUuid) {
        return homeCache.getOrDefault(playerUuid, Collections.emptyList());
    }

    /**
     * Invalidates the cache for a player, forcing a reload on next access.
     */
    private void invalidateCache(UUID playerUuid) {
        homeCache.remove(playerUuid);
        // Reload immediately if the player is online (for tab completion)
        runAsync(() -> {
            if (Bukkit.getPlayer(playerUuid) != null) {
                loadCache(playerUuid);
            }
        });
    }

    /**
     * Clears all cached data. Used during plugin reload.
     */
    public void clearCache() {
        homeCache.clear();
    }

    // ── Group Resolution ────────────────────────────────────────────────

    /**
     * Resolves the maximum number of homes for a player based on their group permissions.
     * If the player matches multiple groups, the highest {@code max-homes} value wins.
     * A value of {@code -1} means unlimited.
     *
     * @param player the player to check
     * @return the maximum homes allowed
     */
    public int getMaxHomes(Player player) {
        int maxHomes = config.getDefaultGroup().maxHomes();

        for (var entry : config.getGroups().entrySet()) {
            if ("default".equals(entry.getKey())) continue;
            if (!player.hasPermission("onewayhomes.group." + entry.getKey())) continue;

            int groupMax = entry.getValue().maxHomes();
            if (groupMax == -1) return -1;              // Unlimited always wins
            if (maxHomes != -1 && groupMax > maxHomes) {
                maxHomes = groupMax;
            }
        }

        return maxHomes;
    }

    /**
     * Resolves the teleport cooldown for a player based on their group permissions.
     * If the player matches multiple groups, the lowest cooldown wins.
     *
     * @param player the player to check
     * @return the cooldown in seconds
     */
    public int getCooldown(Player player) {
        int cooldown = config.getDefaultGroup().cooldown();

        for (var entry : config.getGroups().entrySet()) {
            if ("default".equals(entry.getKey())) continue;
            if (!player.hasPermission("onewayhomes.group." + entry.getKey())) continue;

            int groupCooldown = entry.getValue().cooldown();
            if (groupCooldown < cooldown) {
                cooldown = groupCooldown;
            }
        }

        return cooldown;
    }

    // ── Validation ──────────────────────────────────────────────────────

    private boolean isValidName(String name) {
        return name != null && !name.isEmpty() && VALID_NAME_PATTERN.matcher(name).matches();
    }

    // ── Scheduling Helpers ──────────────────────────────────────────────

    private void runAsync(Runnable task) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }

    private void runSync(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }
}
