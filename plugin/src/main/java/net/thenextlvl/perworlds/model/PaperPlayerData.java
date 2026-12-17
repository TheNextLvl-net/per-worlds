package net.thenextlvl.perworlds.model;

import com.google.common.base.Preconditions;
import io.papermc.paper.configuration.GlobalConfiguration;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.util.TriState;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.thenextlvl.perworlds.GroupSettings;
import net.thenextlvl.perworlds.PerWorldsPlugin;
import net.thenextlvl.perworlds.WorldGroup;
import net.thenextlvl.perworlds.data.AdvancementData;
import net.thenextlvl.perworlds.data.AttributeData;
import net.thenextlvl.perworlds.data.PlayerData;
import net.thenextlvl.perworlds.data.WardenSpawnTracker;
import net.thenextlvl.perworlds.group.PaperWorldGroup;
import net.thenextlvl.perworlds.statistics.BlockTypeStat;
import net.thenextlvl.perworlds.statistics.CustomStat;
import net.thenextlvl.perworlds.statistics.EntityTypeStat;
import net.thenextlvl.perworlds.statistics.ItemTypeStat;
import net.thenextlvl.perworlds.statistics.Statistics;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.advancement.CraftAdvancement;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.CraftNamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Range;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static net.thenextlvl.perworlds.PerWorldsPlugin.ISSUES;

@NullMarked
public final class PaperPlayerData implements PlayerData {
    private static final @Nullable ItemStack[] DEFAULT_ENDERCHEST = new ItemStack[27];
    private static final @Nullable ItemStack[] DEFAULT_INVENTORY = new ItemStack[40];
    private static final @Nullable Location DEFAULT_LAST_DEATH_LOCATION = null;
    private static final @Nullable Location DEFAULT_LAST_LOCATION = null;
    private static final @Nullable Location DEFAULT_RESPAWN_LOCATION = null;
    private static final Set<AttributeData> DEFAULT_ATTRIBUTES = defaultAttributes();
    private static final TriState DEFAULT_FLYING = TriState.NOT_SET;
    private static final TriState DEFAULT_MAY_FLY = TriState.NOT_SET;
    private static final TriState DEFAULT_VISUAL_FIRE = TriState.NOT_SET;
    private static final Vector DEFAULT_VELOCITY = new Vector(0, 0, 0);
    private static final WardenSpawnTracker DEFAULT_WARDEN_SPAWN_TRACKER = WardenSpawnTracker.create();
    private static final boolean DEFAULT_GLIDING = false;
    private static final boolean DEFAULT_INVULNERABLE = false;
    private static final boolean DEFAULT_LOCK_FREEZE_TICKS = false;
    private static final boolean DEFAULT_SEEN_CREDITS = false;
    private static final double DEFAULT_ABSORPTION = 0;
    private static final double DEFAULT_HEALTH = 20;
    private static final float DEFAULT_EXHAUSTION = 0;
    private static final float DEFAULT_EXPERIENCE = 0;
    private static final float DEFAULT_FALL_DISTANCE = 0;
    private static final float DEFAULT_FLY_SPEED = 0.1F;
    private static final float DEFAULT_SATURATION = 10;
    private static final float DEFAULT_WALK_SPEED = 0.2F;
    private static final int DEFAULT_ARROWS_IN_BODY = 0;
    private static final int DEFAULT_BEE_STINGERS_IN_BODY = 0;
    private static final int DEFAULT_FIRE_TICKS = 0;
    private static final int DEFAULT_FOOD_LEVEL = 20;
    private static final int DEFAULT_FREEZE_TICKS = 0;
    private static final int DEFAULT_HELD_ITEM_SLOT = 0;
    private static final int DEFAULT_LEVEL = 0;
    private static final int DEFAULT_PORTAL_COOLDOWN = 0;
    private static final int DEFAULT_REMAINING_AIR = 300;
    private static final int DEFAULT_SCORE = 0;

    private @Nullable GameMode gameMode = null;
    private @Nullable GameMode previousGameMode = null;
    private @Nullable ItemStack[] enderChest = DEFAULT_ENDERCHEST;
    private @Nullable ItemStack[] inventory = DEFAULT_INVENTORY;
    private @Nullable Key lastAdvancementTab = null;
    private @Nullable Location lastDeathLocation = DEFAULT_LAST_DEATH_LOCATION;
    private @Nullable Location lastLocation = DEFAULT_LAST_LOCATION;
    private @Nullable Location respawnLocation = DEFAULT_RESPAWN_LOCATION;
    private List<PotionEffect> potionEffects = List.of();
    private Set<AdvancementData> advancements = Set.of();
    private Set<AttributeData> attributes = DEFAULT_ATTRIBUTES;
    private Set<NamespacedKey> recipes = Set.of();
    private Statistics statistics = new PaperStatistics();
    private TriState flying = DEFAULT_FLYING;
    private TriState mayFly = DEFAULT_MAY_FLY;
    private TriState visualFire = DEFAULT_VISUAL_FIRE;
    private Vector velocity = DEFAULT_VELOCITY;
    private WardenSpawnTracker wardenSpawnTracker = DEFAULT_WARDEN_SPAWN_TRACKER;
    private boolean gliding = DEFAULT_GLIDING;
    private boolean invulnerable = DEFAULT_INVULNERABLE;
    private boolean lockFreezeTicks = DEFAULT_LOCK_FREEZE_TICKS;
    private boolean seenCredits = DEFAULT_SEEN_CREDITS;
    private double absorption = DEFAULT_ABSORPTION;
    private double health = DEFAULT_HEALTH;
    private float exhaustion = DEFAULT_EXHAUSTION;
    private float experience = DEFAULT_EXPERIENCE;
    private float fallDistance = DEFAULT_FALL_DISTANCE;
    private float flySpeed = DEFAULT_FLY_SPEED;
    private float saturation = DEFAULT_SATURATION;
    private float walkSpeed = DEFAULT_WALK_SPEED;
    private int arrowsInBody = DEFAULT_ARROWS_IN_BODY;
    private int beeStingersInBody = DEFAULT_BEE_STINGERS_IN_BODY;
    private int fireTicks = DEFAULT_FIRE_TICKS;
    private int foodLevel = DEFAULT_FOOD_LEVEL;
    private int freezeTicks = DEFAULT_FREEZE_TICKS;
    private int heldItemSlot = DEFAULT_HELD_ITEM_SLOT;
    private int level = DEFAULT_LEVEL;
    private int portalCooldown = DEFAULT_PORTAL_COOLDOWN;
    private int remainingAir = DEFAULT_REMAINING_AIR;
    private int score = DEFAULT_SCORE;

    private @Nullable UUID uuid;
    private @Nullable PaperWorldGroup group;

    public PaperPlayerData(@Nullable final UUID uuid, @Nullable final PaperWorldGroup group) {
        this.group = group;
        this.uuid = uuid;
    }

    public static PaperPlayerData of(final Player player, final PaperWorldGroup group) {
        final var data = new PaperPlayerData(player.getUniqueId(), group);
        return data.attributes(collectAttributes(player))
                .advancements(data.collectAdvancements(player))
                .lastAdvancementTab(data.getLastAdvancementTab(player))
                // todo: replace - https://github.com/PaperMC/Paper/pull/12826
                .invulnerable(((CraftPlayer) player).getHandle().isInvulnerable())
                .portalCooldown(player.getPortalCooldown())
                .gliding(player.isGliding())
                .wardenSpawnTracker(WardenSpawnTracker.of(player))
                .lastDeathLocation(player.getLastDeathLocation())
                .lastLocation(player.getLocation())
                .velocity(player.getVelocity())
                .lockFreezeTicks(player.isFreezeTickingLocked())
                .visualFire(player.getVisualFire())
                .previousGameMode(player.getPreviousGameMode())
                .flying(TriState.byBoolean(player.isFlying()))
                .mayFly(TriState.byBoolean(player.getAllowFlight()))
                .enderChest(player.getEnderChest().getContents())
                .inventory(player.getInventory().getContents())
                .respawnLocation(player.getRespawnLocation(false))
                .potionEffects(player.getActivePotionEffects())
                .gameMode(player.getGameMode())
                .stats(PaperStatistics.of(player))
                .discoveredRecipes(player.getDiscoveredRecipes())
                .seenCredits(player.hasSeenWinScreen())
                .absorption(player.getAbsorptionAmount())
                .health(player.getHealth())
                .exhaustion(player.getExhaustion())
                .fallDistance(player.getFallDistance())
                .experience(player.getExp())
                .saturation(player.getSaturation())
                .arrowsInBody(player.getArrowsInBody())
                .walkSpeed(player.getWalkSpeed())
                .flySpeed(player.getFlySpeed())
                .beeStingersInBody(player.getBeeStingersInBody())
                .fireTicks(player.getFireTicks())
                .foodLevel(player.getFoodLevel())
                .freezeTicks(player.getFreezeTicks())
                .heldItemSlot(player.getInventory().getHeldItemSlot())
                .level(player.getLevel())
                .remainingAir(player.getRemainingAir())
                .score(player.getDeathScreenScore());
    }

    private static Set<AttributeData> collectAttributes(final Player player) {
        return Registry.ATTRIBUTE.stream()
                .map(player::getAttribute)
                .filter(Objects::nonNull)
                .map(AttributeData::of)
                .collect(Collectors.toSet());
    }

    private Set<AdvancementData> collectAdvancements(final Player player) {
        if (GlobalConfiguration.get().advancements.disableSaving) return Set.of();
        final var handle = ((CraftPlayer) player).getHandle();
        final var progress = getProgress(handle, handle.getAdvancements());
        final var data = new HashSet<AdvancementData>();
        progress.forEach((key, value) -> {
            if (!value.hasProgress() || !isEnabled(key.id())) return;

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

    private boolean isEnabled(final Identifier location) {
        final var disabled = GlobalConfiguration.get().advancements.disabled;
        if (disabled.isEmpty()) return true;
        if (disabled.contains("*")) return false;
        if (disabled.contains(location.toString())) return false;
        return !disabled.contains(location.getNamespace());
    }

    @SuppressWarnings("PatternValidation")
    private @Nullable Key getLastAdvancementTab(final Player player) {
        try {
            final var handle = ((CraftPlayer) player).getHandle();
            final var progress = handle.getAdvancements().getClass().getDeclaredField("lastSelectedTab");
            final var access = progress.canAccess(handle.getAdvancements());
            if (!access) progress.setAccessible(true);
            final var tab = (AdvancementHolder) progress.get(handle.getAdvancements());
            progress.setAccessible(access);
            return tab != null ? Key.key(tab.id().getNamespace(), tab.id().getPath()) : null;
        } catch (final Exception e) {
            group().getGroupProvider().getLogger().error("Failed to get last selected advancement tab from player {}", player.getName(), e);
            group().getGroupProvider().getLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
            return null;
        }
    }

    @Override
    public CompletableFuture<Boolean> load(final Player player, final boolean position) {
        if (group == null || uuid == null) return CompletableFuture.failedFuture(new IllegalStateException(
                "Player data has not been finalized yet"
        ));
        if (!player.getUniqueId().equals(uuid)) return CompletableFuture.failedFuture(new IllegalStateException(
                "Player UUID mismatch: Expected '" + uuid + "' but got '" + player.getUniqueId() + "'"
        ));

        final var settings = group.getSettings();
        if (!settings.enabled()) return CompletableFuture.completedFuture(false);
        if (!position && group.containsWorld(player.getWorld())) {
            load(player, group);
            return CompletableFuture.completedFuture(true);
        } else if (!position) return CompletableFuture.failedFuture(new IllegalStateException(
                "Failed to load player data: World mismatch between group '%s' and player '%s'. Expected any of %s but got %s"
                        .formatted(group.getName(), player.getName(), group.getPersistedWorlds(), player.getWorld().key())
        ));
        final var location = group.getSpawnLocation(this).orElse(null);
        if (location == null) return CompletableFuture.completedFuture(false);
        if (player.isDead()) {
            // this partly prevents a dupe exploit :)
            // Players can't be teleported while dead, so we have to revive them to be able to load the data
            final var handle = ((CraftPlayer) player).getHandle();
            handle.setPose(Pose.STANDING);
            handle.reset();
            handle.unsetRemoved();
        }
        final var finalGroup = group;
        return player.teleportAsync(location).thenApply(success -> {
            if (!success) return false;
            player.setFallDistance(settings.fallDistance() ? fallDistance : DEFAULT_FALL_DISTANCE);
            player.setVelocity(settings.velocity() ? velocity : DEFAULT_VELOCITY);
            load(player, finalGroup);
            return true;
        });
    }

    private void load(final Player player, final WorldGroup group) {
        final var settings = group.getSettings();

        final var defaultGameMode = group.getGroupData().getDefaultGameMode().orElseGet(() -> player.getServer().getDefaultGameMode());
        player.setGameMode(settings.gameMode() && previousGameMode != null ? previousGameMode : defaultGameMode);
        player.setGameMode(settings.gameMode() && gameMode != null ? gameMode : defaultGameMode);

        applyAttributes(player, settings);

        player.setGliding(settings.gliding() ? gliding : DEFAULT_GLIDING);

        player.setPortalCooldown(settings.portalCooldown() ? portalCooldown : DEFAULT_PORTAL_COOLDOWN);

        player.getInventory().setHeldItemSlot(settings.hotbarSlot() ? heldItemSlot : DEFAULT_HELD_ITEM_SLOT);
        setContents(player.getInventory(), settings.inventory() ? inventory : DEFAULT_INVENTORY);
        setContents(player.getEnderChest(), settings.enderChest() ? enderChest : DEFAULT_ENDERCHEST);

        player.setHasSeenWinScreen(settings.endCredits() ? seenCredits : DEFAULT_SEEN_CREDITS);

        player.setArrowsInBody(settings.arrowsInBody() ? arrowsInBody : DEFAULT_ARROWS_IN_BODY);
        player.setBeeStingersInBody(settings.beeStingersInBody() ? beeStingersInBody : DEFAULT_BEE_STINGERS_IN_BODY);

        player.setDeathScreenScore(settings.score() ? score : DEFAULT_SCORE);
        player.setExp(settings.experience() ? experience : DEFAULT_EXPERIENCE);
        player.setLevel(settings.experience() ? level : DEFAULT_LEVEL);

        player.setInvulnerable(settings.invulnerable() ? invulnerable : DEFAULT_INVULNERABLE);

        final var attribute = player.getAttribute(Attribute.MAX_HEALTH);
        final var maxHealth = attribute != null ? attribute.getValue() : 20;

        final var handle = ((CraftPlayer) player).getHandle();
        handle.setHealth((float) Math.clamp(settings.health() ? health : DEFAULT_HEALTH, 0, maxHealth));

        player.setAbsorptionAmount(settings.absorption() ? absorption : DEFAULT_ABSORPTION);
        player.setExhaustion(settings.exhaustion() ? exhaustion : DEFAULT_EXHAUSTION);
        player.setFoodLevel(settings.foodLevel() ? foodLevel : DEFAULT_FOOD_LEVEL);
        player.setSaturation(settings.saturation() ? saturation : DEFAULT_SATURATION);

        player.setFireTicks(settings.fireTicks() ? fireTicks : DEFAULT_FIRE_TICKS);
        player.setFreezeTicks(settings.freezeTicks() ? freezeTicks : DEFAULT_FREEZE_TICKS);
        player.lockFreezeTicks(settings.lockFreezeTicks() ? lockFreezeTicks : DEFAULT_LOCK_FREEZE_TICKS);
        player.setRemainingAir(settings.remainingAir() ? remainingAir : DEFAULT_REMAINING_AIR);

        player.setVisualFire(settings.visualFire() ? visualFire : DEFAULT_VISUAL_FIRE);

        player.setLastDeathLocation(settings.lastDeathLocation() ? lastDeathLocation : DEFAULT_LAST_DEATH_LOCATION);
        player.setRespawnLocation(settings.respawnLocation() ? respawnLocation : DEFAULT_RESPAWN_LOCATION, false);

        player.setFlySpeed(Math.clamp(settings.flySpeed() ? flySpeed : DEFAULT_FLY_SPEED, -1, 1));
        player.setWalkSpeed(Math.clamp(settings.walkSpeed() ? walkSpeed : DEFAULT_WALK_SPEED, -1, 1));

        player.setAllowFlight((settings.flyState() ? mayFly : DEFAULT_MAY_FLY)
                .toBooleanOrElseGet(() -> player.getGameMode().isInvulnerable()));
        player.setFlying((settings.flyState() ? flying : DEFAULT_FLYING)
                .toBooleanOrElseGet(() -> player.getGameMode().equals(GameMode.SPECTATOR)));

        player.clearActivePotionEffects();
        if (settings.potionEffects()) player.addPotionEffects(potionEffects);

        final var tracker = settings.wardenSpawnTracker() ? wardenSpawnTracker : DEFAULT_WARDEN_SPAWN_TRACKER;
        player.setWardenTimeSinceLastWarning(tracker.ticksSinceLastWarning());
        player.setWardenWarningCooldown(tracker.cooldownTicks());
        player.setWardenWarningLevel(tracker.warningLevel());

        applyStatistics(player, settings);

        updateTablistVisibility(player, group);

        applyAdvancements(player, settings);
        applyRecipes(player, settings);
    }

    private void setContents(final Inventory inventory, @Nullable final ItemStack[] items) {
        if (items.length > inventory.getSize()) {
            inventory.setContents(Arrays.copyOf(items, inventory.getSize()));
        } else inventory.setContents(items);
    }

    @SuppressWarnings({"DataFlowIssue", "deprecation"})
    private void applyStatistics(final Player player, final GroupSettings settings) {
        clearStatistics(player, settings.statistics());
        if (settings.statistics()) statistics.forEachStatistic((statistic, stat) -> {
            switch (stat) {
                case final CustomStat customStat -> player.setStatistic(statistic, customStat.getValue());
                case final ItemTypeStat itemStat ->
                        itemStat.forEachValue((type, value) -> player.setStatistic(statistic, type.asMaterial(), value));
                case final BlockTypeStat blockStat ->
                        blockStat.forEachValue((type, value) -> player.setStatistic(statistic, type.asMaterial(), value));
                case final EntityTypeStat entityStat ->
                        entityStat.forEachValue((type, value) -> player.setStatistic(statistic, type, value));
                default -> throw new IllegalStateException("Unexpected stat type: " + stat.getClass().getName());
            }
        });
    }

    @SuppressWarnings({"DataFlowIssue", "deprecation"})
    private void clearStatistics(final Player player, final boolean filter) {
        Registry.STATISTIC.forEach(statistic -> {
            if (filter && statistics.hasData(statistic)) return;
            switch (statistic.getType()) {
                case UNTYPED -> player.setStatistic(statistic, 0);
                case ITEM -> Registry.ITEM.forEach(type -> player.setStatistic(statistic, type.asMaterial(), 0));
                case BLOCK -> Registry.BLOCK.forEach(type -> player.setStatistic(statistic, type.asMaterial(), 0));
                case ENTITY -> Registry.ENTITY_TYPE.forEach(type -> player.setStatistic(statistic, type, 0));
            }
        });
    }

    private void applyAttributes(final Player player, final GroupSettings settings) {
        if (settings.attributes()) attributes.forEach(data -> applyAttribute(player, data));
        else DEFAULT_ATTRIBUTES.forEach(data -> applyAttribute(player, data));
    }

    private void applyAttribute(final Player player, final AttributeData data) {
        final var instance = player.getAttribute(data.attribute());
        if (instance != null) instance.setBaseValue(data.baseValue());
    }

    private void updateTablistVisibility(final Player player, final WorldGroup group) {
        player.getServer().getOnlinePlayers().forEach(other -> {
            if (player.equals(other)) return;
            final var otherGroup = player.getWorld().equals(other.getWorld()) ? group
                    : group.getGroupProvider().getGroup(other.getWorld())
                    .orElse(group.getGroupProvider().getUnownedWorldGroup());
            if (otherGroup.equals(group)) {
                if (other.canSee(player)) other.listPlayer(player);
                if (player.canSee(other)) player.listPlayer(other);
            } else {
                if (otherGroup.getSettings().tabList()) other.unlistPlayer(player);
                if (group.getSettings().tabList()) player.unlistPlayer(other);
            }
        });
    }

    private void applyRecipes(final Player player, final GroupSettings settings) {
        if (settings.recipes()) {
            final var toAdd = new HashSet<>(recipes);
            toAdd.removeAll(player.getDiscoveredRecipes());
            discoverRecipes(player, toAdd);

            final var toRemove = new HashSet<>(player.getDiscoveredRecipes());
            toRemove.removeAll(recipes);
            player.undiscoverRecipes(toRemove);
        } else player.undiscoverRecipes(player.getDiscoveredRecipes());
    }

    private void discoverRecipes(final Player player, final Set<NamespacedKey> recipes) {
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
            group().getGroupProvider().getLogger().error("Failed to add recipe highlight for player {}", player.getName(), e);
            group().getGroupProvider().getLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
        }
    }

    private void applyAdvancements(final Player player, final GroupSettings settings) {
        try {
            final var handle = ((CraftPlayer) player).getHandle();
            final var server = ((CraftServer) player.getServer()).getServer();

            final var advancements = handle.getAdvancements();
            final var toRemove = new HashSet<>(server.getAdvancements().getAllAdvancements());

            final var progressChanged = getProgressChanged(advancements);

            if (settings.advancements()) this.advancements.stream()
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

            if (settings.advancements()) for (final var data : this.advancements) {
                final var holder = ((CraftAdvancement) data.getAdvancement()).getHandle();
                final var progress = advancements.getOrStartProgress(holder);
                data.getAwardedCriteria().forEach(name -> updateProgress(progress, name, data));
                data.getRemainingCriteria().forEach(progress::revokeProgress);
                progressUpdate.invoke(advancements, holder);
                progressChanged.add(holder);
            }

            progressUpdate.setAccessible(access);
            advancements.flushDirty(handle, false);

            if (settings.advancements()) {
                final var tab = lastAdvancementTab != null ? Identifier.fromNamespaceAndPath(
                        lastAdvancementTab.namespace(),
                        lastAdvancementTab.value()
                ) : null;
                advancements.setSelectedTab(tab != null ? server.getAdvancements().get(tab) : null);
            }
        } catch (final Exception e) {
            group().getGroupProvider().getLogger().error("Failed to update advancements for player {}", player.getName(), e);
            group().getGroupProvider().getLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
        }
    }

    @SuppressWarnings("unchecked")
    private Set<AdvancementHolder> getProgressChanged(final PlayerAdvancements advancements) throws NoSuchFieldException, IllegalAccessException {
        final var progress = advancements.getClass().getDeclaredField("progressChanged");
        final var access = progress.canAccess(advancements);
        if (!access) progress.setAccessible(true);
        final var progressChanged = (Set<AdvancementHolder>) progress.get(advancements);
        progress.setAccessible(access);
        return progressChanged;
    }

    @SuppressWarnings("unchecked")
    private Map<AdvancementHolder, AdvancementProgress> getProgress(final ServerPlayer player, final PlayerAdvancements advancements) {
        try {
            final var progress = advancements.getClass().getDeclaredField("progress");
            final var access = progress.canAccess(advancements);
            if (!access) progress.setAccessible(true);
            final var progressChanged = (Map<AdvancementHolder, AdvancementProgress>) progress.get(advancements);
            progress.setAccessible(access);
            return progressChanged;
        } catch (final Exception e) {
            group().getGroupProvider().getLogger().error("Failed to get advancement progress for player {}", player.getName(), e);
            group().getGroupProvider().getLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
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
            group().getGroupProvider().getLogger().error("Failed to update advancement progress {}", criteria, e);
            group().getGroupProvider().getLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
        }
    }

    public PaperPlayerData finalize(final OfflinePlayer player, final PaperWorldGroup group) {
        Preconditions.checkState(this.group == null || this.uuid == null, "Player data has already been finalized");
        if (respawnLocation != null && !group.containsWorld(respawnLocation.getWorld())) respawnLocation = null;
        if (lastDeathLocation != null && !group.containsWorld(lastDeathLocation.getWorld())) lastDeathLocation = null;
        if (lastLocation != null && !group.containsWorld(lastLocation.getWorld())) lastLocation = null;
        this.uuid = player.getUniqueId();
        this.group = group;
        return this;
    }

    @Override
    public PaperWorldGroup group() {
        Preconditions.checkState(group != null, "Player data has not been finalized yet");
        return group;
    }

    @Override
    public UUID uuid() {
        Preconditions.checkState(uuid != null, "Player data has not been finalized yet");
        return uuid;
    }

    @Override
    public @Nullable ItemStack[] enderChest() {
        return enderChest.clone();
    }

    @Override
    public @Nullable ItemStack[] inventory() {
        return inventory.clone();
    }

    @Override
    public @Unmodifiable List<PotionEffect> potionEffects() {
        return potionEffects;
    }

    @Override
    public @Nullable GameMode gameMode() {
        return gameMode;
    }

    @Override
    public @Nullable GameMode previousGameMode() {
        return previousGameMode;
    }

    @Override
    public @Nullable Location lastDeathLocation() {
        return lastDeathLocation != null ? lastDeathLocation.clone() : null;
    }

    @Override
    public @Nullable Location lastLocation() {
        return lastLocation != null ? lastLocation.clone() : null;
    }

    @Override
    public @Nullable Location respawnLocation() {
        return respawnLocation != null ? respawnLocation.clone() : null;
    }

    @Override
    public @Nullable Key lastAdvancementTab() {
        return lastAdvancementTab;
    }

    @Override
    public PaperPlayerData lastAdvancementTab(@Nullable final Key key) {
        this.lastAdvancementTab = key;
        return this;
    }

    @Override
    public PaperPlayerData absorption(final double absorption) {
        this.absorption = absorption;
        return this;
    }

    @Override
    public PaperPlayerData advancements(final Collection<AdvancementData> advancements) {
        this.advancements = Set.copyOf(advancements);
        return this;
    }

    @Override
    public PaperPlayerData arrowsInBody(final int arrowsInBody) {
        this.arrowsInBody = arrowsInBody;
        return this;
    }

    @Override
    public PaperPlayerData attributes(final Collection<AttributeData> attributes) {
        this.attributes = Set.copyOf(attributes);
        return this;
    }

    @Override
    public PaperPlayerData beeStingersInBody(final int beeStingersInBody) {
        this.beeStingersInBody = beeStingersInBody;
        return this;
    }

    @Override
    public PaperPlayerData discoveredRecipes(final Collection<NamespacedKey> recipes) {
        this.recipes = Set.copyOf(recipes);
        return this;
    }

    @Override
    public PaperPlayerData enderChest(@Nullable final ItemStack[] contents) {
        this.enderChest = contents.clone();
        return this;
    }

    @Override
    public PaperPlayerData exhaustion(final float exhaustion) {
        this.exhaustion = exhaustion;
        return this;
    }

    @Override
    public PaperPlayerData experience(final float experience) {
        this.experience = experience;
        return this;
    }

    @Override
    public PaperPlayerData fallDistance(final float fallDistance) {
        this.fallDistance = fallDistance;
        return this;
    }

    @Override
    public PaperPlayerData fireTicks(final int fireTicks) {
        this.fireTicks = fireTicks;
        return this;
    }

    @Override
    public PaperPlayerData flySpeed(@Range(from = -1, to = 1) final float speed) {
        Preconditions.checkArgument(speed >= -1 && speed <= 1, "Speed must be between -1 and 1");
        this.flySpeed = speed;
        return this;
    }

    @Override
    public PaperPlayerData flying(final TriState flying) {
        this.flying = flying;
        return this;
    }

    @Override
    public PaperPlayerData foodLevel(final int foodLevel) {
        this.foodLevel = foodLevel;
        return this;
    }

    @Override
    public PaperPlayerData freezeTicks(final int freezeTicks) {
        this.freezeTicks = freezeTicks;
        return this;
    }

    @Override
    public PaperPlayerData gameMode(@Nullable final GameMode gameMode) {
        this.gameMode = gameMode;
        return this;
    }

    @Override
    public PaperPlayerData gliding(final boolean gliding) {
        this.gliding = gliding;
        return this;
    }

    @Override
    public PaperPlayerData health(final double health) {
        Preconditions.checkArgument(health >= 0, "Health must be greater than or equal to 0");
        this.health = health;
        return this;
    }

    @Override
    public PaperPlayerData heldItemSlot(final int heldItemSlot) {
        this.heldItemSlot = heldItemSlot;
        return this;
    }

    @Override
    public PaperPlayerData inventory(@Nullable final ItemStack[] contents) {
        this.inventory = contents.clone();
        return this;
    }

    @Override
    public PaperPlayerData invulnerable(final boolean invulnerable) {
        this.invulnerable = invulnerable;
        return this;
    }

    @Override
    public PaperPlayerData lastDeathLocation(@Nullable final Location location) {
        this.lastDeathLocation = location != null && (group == null || group.containsWorld(location.getWorld())) ? location.clone() : null;
        return this;
    }

    @Override
    public PaperPlayerData lastLocation(@Nullable final Location location) {
        this.lastLocation = location != null && (group == null || group.containsWorld(location.getWorld())) ? location.clone() : null;
        return this;
    }

    @Override
    public PaperPlayerData seenCredits(final boolean seenCredits) {
        this.seenCredits = seenCredits;
        return this;
    }

    @Override
    public PaperPlayerData stats(final Statistics statistics) {
        this.statistics = statistics;
        return this;
    }

    @Override
    public PaperPlayerData velocity(final Vector velocity) {
        this.velocity = velocity.clone();
        return this;
    }

    @Override
    public PaperPlayerData visualFire(final TriState visualFire) {
        this.visualFire = visualFire;
        return this;
    }

    @Override
    public PaperPlayerData walkSpeed(@Range(from = -1, to = 1) final float speed) {
        Preconditions.checkArgument(speed >= -1 && speed <= 1, "Speed must be between -1 and 1");
        this.walkSpeed = speed;
        return this;
    }

    @Override
    public PaperPlayerData wardenSpawnTracker(final WardenSpawnTracker tracker) {
        this.wardenSpawnTracker = tracker;
        return this;
    }

    @Override
    public @Unmodifiable Set<AdvancementData> advancements() {
        return Set.copyOf(advancements);
    }

    @Override
    public PaperPlayerData level(final int level) {
        this.level = level;
        return this;
    }

    @Override
    public PaperPlayerData lockFreezeTicks(final boolean lockFreezeTicks) {
        this.lockFreezeTicks = lockFreezeTicks;
        return this;
    }

    @Override
    public PaperPlayerData mayFly(final TriState mayFly) {
        this.mayFly = mayFly;
        return this;
    }

    @Override
    public PaperPlayerData portalCooldown(final int cooldown) {
        this.portalCooldown = cooldown;
        return this;
    }

    @Override
    public PaperPlayerData potionEffects(final Collection<PotionEffect> effects) {
        this.potionEffects = List.copyOf(effects);
        return this;
    }

    @Override
    public PaperPlayerData previousGameMode(@Nullable final GameMode gameMode) {
        this.previousGameMode = gameMode;
        return this;
    }

    @Override
    public PaperPlayerData remainingAir(final int remainingAir) {
        this.remainingAir = remainingAir;
        return this;
    }

    @Override
    public PaperPlayerData respawnLocation(@Nullable final Location location) {
        this.respawnLocation = location != null && (group == null || group.containsWorld(location.getWorld())) ? location.clone() : null;
        return this;
    }

    @Override
    public PaperPlayerData saturation(final float saturation) {
        this.saturation = saturation;
        return this;
    }

    @Override
    public PaperPlayerData score(final int score) {
        this.score = score;
        return this;
    }

    @Override
    public @Unmodifiable Set<AttributeData> attributes() {
        return attributes;
    }

    @Override
    public @Unmodifiable Set<NamespacedKey> discoveredRecipes() {
        return recipes;
    }

    @Override
    public Statistics stats() {
        return statistics;
    }

    @Override
    public TriState flying() {
        return flying;
    }

    @Override
    public TriState mayFly() {
        return mayFly;
    }

    @Override
    public TriState visualFire() {
        return visualFire;
    }

    @Override
    public Vector velocity() {
        return velocity.clone();
    }

    @Override
    public WardenSpawnTracker wardenSpawnTracker() {
        return wardenSpawnTracker;
    }

    @Override
    public boolean gliding() {
        return gliding;
    }

    @Override
    public boolean invulnerable() {
        return invulnerable;
    }

    @Override
    public boolean lockFreezeTicks() {
        return lockFreezeTicks;
    }

    @Override
    public boolean seenCredits() {
        return seenCredits;
    }

    @Override
    public double absorption() {
        return absorption;
    }

    @Override
    public double health() {
        return health;
    }

    @Override
    public float exhaustion() {
        return exhaustion;
    }

    @Override
    public float experience() {
        return experience;
    }

    @Override
    public float fallDistance() {
        return fallDistance;
    }

    @Override
    public float flySpeed() {
        return flySpeed;
    }

    @Override
    public float saturation() {
        return saturation;
    }

    @Override
    public float walkSpeed() {
        return flySpeed;
    }

    @Override
    public int arrowsInBody() {
        return arrowsInBody;
    }

    @Override
    public int beeStingersInBody() {
        return beeStingersInBody;
    }

    @Override
    public int fireTicks() {
        return fireTicks;
    }

    @Override
    public int foodLevel() {
        return foodLevel;
    }

    @Override
    public int freezeTicks() {
        return freezeTicks;
    }

    @Override
    public int heldItemSlot() {
        return heldItemSlot;
    }

    @Override
    public int level() {
        return level;
    }

    @Override
    public int portalCooldown() {
        return portalCooldown;
    }

    @Override
    public int remainingAir() {
        return remainingAir;
    }

    @Override
    public int score() {
        return score;
    }

    private static Set<AttributeData> defaultAttributes() {
        final var defaults = EntityType.PLAYER.getDefaultAttributes();
        return Registry.ATTRIBUTE.stream()
                .map(defaults::getAttribute)
                .filter(Objects::nonNull)
                .map(AttributeData::of)
                .collect(Collectors.toSet());
    }
}
