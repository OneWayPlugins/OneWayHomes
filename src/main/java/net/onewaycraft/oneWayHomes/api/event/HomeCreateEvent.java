package net.onewaycraft.oneWayHomes.api.event;

import net.onewaycraft.oneWayHomes.model.Home;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before a home is created and persisted.
 * <p>
 * Cancelling this event will prevent the home from being saved.
 * Other plugins can listen to this event to add custom validation logic.
 */
public class HomeCreateEvent extends Event implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final Player player;
    private final Home home;
    private boolean cancelled;

    public HomeCreateEvent(@NotNull Player player, @NotNull Home home) {
        this.player = player;
        this.home = home;
    }

    /**
     * Returns the player creating the home.
     */
    @NotNull
    public Player getPlayer() {
        return player;
    }

    /**
     * Returns the home being created.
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
