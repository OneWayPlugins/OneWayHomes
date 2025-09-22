package net.onewaycraft.oneWayHomes.api.event;

import net.onewaycraft.oneWayHomes.model.Home;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before a player is teleported to a home.
 * <p>
 * Cancelling this event will prevent the teleportation (including warmup).
 * Other plugins can use this to add custom restrictions or costs.
 */
public class HomeTeleportEvent extends Event implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final Player player;
    private final Home home;
    private boolean cancelled;

    public HomeTeleportEvent(@NotNull Player player, @NotNull Home home) {
        this.player = player;
        this.home = home;
    }

    /**
     * Returns the player being teleported.
     */
    @NotNull
    public Player getPlayer() {
        return player;
    }

    /**
     * Returns the home the player is teleporting to.
     */
    @NotNull
    public Home getHome() {
        return home;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
