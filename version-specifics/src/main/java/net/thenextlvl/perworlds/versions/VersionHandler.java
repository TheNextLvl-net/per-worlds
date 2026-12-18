package net.thenextlvl.perworlds.versions;

import net.kyori.adventure.key.Key;
import net.thenextlvl.perworlds.data.AdvancementData;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Set;

/**
 * Encapsulates all logic that depends on server internals and therefore differs between Minecraft versions.
 */
public abstract class VersionHandler {
    protected final PluginAccess plugin;

    protected VersionHandler(final PluginAccess plugin) {
        this.plugin = plugin;
    }

    /**
     * Returns whether the given world's dimension has a default clock, meaning its time can be changed.
     */
    public abstract boolean hasDefaultClock(World world);

    /**
     * Returns whether the given player is marked invulnerable by the API.
     */
    public abstract boolean isInvulnerable(Player player);

    /**
     * Sets the player's health without triggering death or max health checks.
     */
    public abstract void setHealth(Player player, float health);

    /**
     * Revives a dead player so they can be teleported.
     */
    public abstract void revive(Player player);

    /**
     * Collects the advancement progress of the given player, respecting the server's advancement settings.
     */
    public abstract Set<AdvancementData> collectAdvancements(Player player);

    public abstract @Nullable Key getLastAdvancementTab(Player player);

    public abstract @Nullable Collection<String> disabledAdvancements();

    public abstract boolean advancementsDisabled();

    protected boolean isAdvancementEnabled(String namespace, String path) {
        final var disabled = disabledAdvancements();
        if (disabled == null || disabled.isEmpty()) return true;
        if (disabled.contains("*")) return false;
        if (disabled.contains(namespace + ":" + path)) return false;
        return !disabled.contains(namespace);
    }

    /**
     * Replaces the player's advancement progress with the given advancements.
     *
     * @param player       the player
     * @param advancements the advancements to apply, or {@code null} to revoke all advancements
     * @param selectedTab  the advancement tab to select, ignored when {@code advancements} is {@code null}
     */
    public abstract void applyAdvancements(Player player, @Nullable Set<AdvancementData> advancements, @Nullable Key selectedTab);

    /**
     * Discovers the given recipes for the player, without sending toast notifications.
     */
    public abstract void discoverRecipes(Player player, Set<NamespacedKey> recipes);
}
