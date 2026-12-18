package net.thenextlvl.perworlds.versions.v26_1_2;

import net.kyori.adventure.key.Key;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.thenextlvl.perworlds.data.AdvancementData;
import net.thenextlvl.perworlds.versions.PluginAccess;
import net.thenextlvl.perworlds.versions.VersionHandler;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.advancement.CraftAdvancement;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;
import org.spigotmc.SpigotConfig;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class SimpleVersionHandler extends VersionHandler {
    public SimpleVersionHandler(final PluginAccess plugin) {
        super(plugin);
    }

    @Override
    public boolean hasDefaultClock(final World world) {
        return ((CraftWorld) world).getHandle().dimensionType().defaultClock().isPresent();
    }

    @Override
    public boolean isInvulnerable(final Player player) {
        return ((CraftPlayer) player).getHandle().isInvulnerable();
    }

    @Override
    public void setHealth(final Player player, final float health) {
        ((CraftPlayer) player).getHandle().setHealth(health);
    }

    @Override
    public void revive(final Player player) {
        final var handle = ((CraftPlayer) player).getHandle();
        handle.setPose(Pose.STANDING);
        handle.reset();
        handle.unsetRemoved();
    }

    @Override
    public Set<AdvancementData> collectAdvancements(final Player player) {
        if (advancementsDisabled()) return Set.of();
        final var handle = ((CraftPlayer) player).getHandle();
        final var progress = getProgress(player, handle.getAdvancements());
        final var data = new HashSet<AdvancementData>();
        progress.forEach((key, value) -> {
            if (!value.hasProgress() || !isAdvancementEnabled(key.id().toDebugFileName(), key.id().getPath())) return;

            final var awardedCriteria = new HashMap<String, Instant>();
            final var remainingCriteria = new HashSet<String>();

            value.getCompletedCriteria().forEach(criteria -> {
                final var criterion = value.getCriterion(criteria);
                final var obtained = criterion != null ? criterion.getObtained() : null;
                if (obtained != null) awardedCriteria.put(criteria, obtained);
            });
            value.getRemainingCriteria().forEach(remainingCriteria::add);
            data.add(AdvancementData.of(key.toBukkit(), awardedCriteria, remainingCriteria));
        });
        return data;
    }

    @Override
    @SuppressWarnings("PatternValidation")
    public @Nullable Key getLastAdvancementTab(final Player player) {
        try {
            final var advancements = ((CraftPlayer) player).getHandle().getAdvancements();
            final var field = advancements.getClass().getDeclaredField("lastSelectedTab");
            final var access = field.canAccess(advancements);
            if (!access) field.setAccessible(true);
            final var tab = (AdvancementHolder) field.get(advancements);
            field.setAccessible(access);
            return tab != null ? Key.key(tab.id().getNamespace(), tab.id().getPath()) : null;
        } catch (final Exception e) {
            plugin.handleError(e, "Failed to get last selected advancement tab from player {}", player.getName());
            return null;
        }
    }

    @Override
    public @Nullable List<String> disabledAdvancements() {
        return SpigotConfig.disabledAdvancements;
    }

    @Override
    public boolean advancementsDisabled() {
        return SpigotConfig.disableAdvancementSaving;
    }

    @Override
    public void applyAdvancements(final Player player, @Nullable final Set<AdvancementData> data, @Nullable final Key selectedTab) {
        try {
            final var handle = ((CraftPlayer) player).getHandle();
            final var server = ((CraftServer) player.getServer()).getServer();

            final var advancements = handle.getAdvancements();
            final var toRemove = new HashSet<>(server.getAdvancements().getAllAdvancements());

            final var progressChanged = getProgressChanged(advancements);

            if (data != null) data.stream()
                    .map(AdvancementData::getAdvancement)
                    .map(CraftAdvancement.class::cast)
                    .map(CraftAdvancement::getHandle)
                    .forEach(toRemove::remove);

            final var progressUpdate = advancements.getClass().getDeclaredMethod("markForVisibilityUpdate", AdvancementHolder.class);
            final var access = progressUpdate.canAccess(advancements);
            if (!access) progressUpdate.setAccessible(true);

            for (final var holder : toRemove) {
                final var progress = advancements.getOrStartProgress(holder);
                progress.getCompletedCriteria().forEach(progress::revokeProgress);
                progressUpdate.invoke(advancements, holder);
                progressChanged.add(holder);
            }

            if (data != null) for (final var advancement : data) {
                final var holder = ((CraftAdvancement) advancement.getAdvancement()).getHandle();
                final var progress = advancements.getOrStartProgress(holder);
                advancement.getAwardedCriteria().forEach(name -> updateProgress(progress, name, advancement));
                advancement.getRemainingCriteria().forEach(progress::revokeProgress);
                progressUpdate.invoke(advancements, holder);
                progressChanged.add(holder);
            }

            progressUpdate.setAccessible(access);
            advancements.flushDirty(handle, false);

            if (data != null) {
                final var tab = selectedTab != null ? Identifier.fromNamespaceAndPath(
                        selectedTab.namespace(),
                        selectedTab.value()
                ) : null;
                advancements.setSelectedTab(tab != null ? server.getAdvancements().get(tab) : null);
            }
        } catch (final Exception e) {
            plugin.handleError(e, "Failed to update advancements for player {}", player.getName());
        }
    }

    @SuppressWarnings("unchecked")
    private Set<AdvancementHolder> getProgressChanged(final PlayerAdvancements advancements) throws NoSuchFieldException, IllegalAccessException {
        final var field = advancements.getClass().getDeclaredField("progressChanged");
        final var access = field.canAccess(advancements);
        if (!access) field.setAccessible(true);
        final var progressChanged = (Set<AdvancementHolder>) field.get(advancements);
        field.setAccessible(access);
        return progressChanged;
    }

    @SuppressWarnings("unchecked")
    private Map<AdvancementHolder, AdvancementProgress> getProgress(final Player player, final PlayerAdvancements advancements) {
        try {
            final var field = advancements.getClass().getDeclaredField("progress");
            final var access = field.canAccess(advancements);
            if (!access) field.setAccessible(true);
            final var progress = (Map<AdvancementHolder, AdvancementProgress>) field.get(advancements);
            field.setAccessible(access);
            return progress;
        } catch (final Exception e) {
            plugin.handleError(e, "Failed to get advancement progress for player {}", player.getName());
            return new LinkedHashMap<>();
        }
    }

    private void updateProgress(final AdvancementProgress progress, final String criteria, final AdvancementData data) {
        try {
            final var criterion = progress.getCriterion(criteria);
            if (criterion == null) return;
            final var obtained = criterion.getClass().getDeclaredField("obtained");
            final var access = obtained.canAccess(criterion);
            if (!access) obtained.setAccessible(true);
            obtained.set(criterion, data.getTimeAwarded(criteria));
            obtained.setAccessible(access);
        } catch (final Exception e) {
            plugin.handleError(e, "Failed to update advancement progress {}", criteria);
        }
    }

    @Override
    public void discoverRecipes(final Player player, final Set<NamespacedKey> recipes) {
        final var handle = ((CraftPlayer) player).getHandle();
        final var list = new ArrayList<ClientboundRecipeBookAddPacket.Entry>();
        final var manager = ((CraftServer) player.getServer()).getServer().getRecipeManager();
        final var recipeBook = handle.getRecipeBook();

        final var recipeHolders = recipes.stream()
                .map(key -> CraftNamespacedKey.toResourceKey(Registries.RECIPE, key))
                .map(manager::byKey)
                .map(recipeHolder -> recipeHolder.orElse(null))
                .filter(Objects::nonNull);

        recipeHolders.forEach(recipeHolder -> {
            if (recipeBook.known.contains(recipeHolder.id()) || recipeHolder.value().isSpecial()) return;
            recipeBook.add(recipeHolder.id());
            manager.listDisplaysForRecipe(recipeHolder.id(), (entry) -> {
                list.add(new ClientboundRecipeBookAddPacket.Entry(entry, false, true));
            });
            addHighlight(player, recipeHolder, recipeBook);
        });

        if (!list.isEmpty()) handle.connection.send(new ClientboundRecipeBookAddPacket(list, false));
    }

    private void addHighlight(final Player player, final RecipeHolder<?> recipeHolder, final ServerRecipeBook recipeBook) {
        try {
            final var addHighlight = recipeBook.getClass().getDeclaredMethod("addHighlight", ResourceKey.class);
            final var access = addHighlight.canAccess(recipeBook);
            if (!access) addHighlight.setAccessible(true);
            addHighlight.invoke(recipeBook, recipeHolder.id());
            addHighlight.setAccessible(access);
        } catch (final Exception e) {
            plugin.handleError(e, "Failed to add recipe highlight for player {}", player.getName());
        }
    }
}
