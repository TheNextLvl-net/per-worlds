package net.thenextlvl.perworlds;

import core.file.FileIO;
import core.file.formats.GsonFile;
import dev.faststats.ErrorTracker;
import dev.faststats.FastStatsContext;
import dev.faststats.bukkit.FastStatsBukkit;
import dev.faststats.data.Metric;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.key.Key;
import net.thenextlvl.i18n.ComponentBundle;
import net.thenextlvl.perworlds.command.WorldCommand;
import net.thenextlvl.perworlds.group.PaperGroupProvider;
import net.thenextlvl.perworlds.importer.Importer;
import net.thenextlvl.perworlds.importer.multiverse.MVInventoriesImporter;
import net.thenextlvl.perworlds.importer.myworlds.MWImporter;
import net.thenextlvl.perworlds.listener.ChatListener;
import net.thenextlvl.perworlds.listener.ConnectionListener;
import net.thenextlvl.perworlds.listener.MessageListener;
import net.thenextlvl.perworlds.listener.PluginListener;
import net.thenextlvl.perworlds.listener.RespawnListener;
import net.thenextlvl.perworlds.listener.TeleportListener;
import net.thenextlvl.perworlds.listener.WorldListener;
import net.thenextlvl.perworlds.model.config.PluginConfig;
import net.thenextlvl.perworlds.version.PluginVersionChecker;
import net.thenextlvl.perworlds.versions.PluginAccess;
import net.thenextlvl.perworlds.versions.VersionHandler;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@NullMarked
public final class PerWorldsPlugin extends JavaPlugin implements PluginAccess {
    public static final String ISSUES = "https://github.com/TheNextLvl-net/per-worlds/issues/new?template=bug_report.yml";
    public static final String DOCS_URL = "https://thenextlvl.net/docs/perworlds";
    public static final ErrorTracker ERROR_TRACKER = ErrorTracker.contextAware();

    private final Set<String> knownWorldManagers = Set.of( // list ordered by likelihood of a plugin being used
            "Worlds", // https://github.com/TheNextLvl-net/worlds
            "Multiverse-Core", // https://github.com/Multiverse/Multiverse-Core/
            "My_Worlds", // https://github.com/bergerhealer/MyWorlds
            "MultiWorld", // https://dev.bukkit.org/projects/multiworld-v-2-0 // https://modrinth.com/project/KhDvVEoP
            "PhantomWorlds", // https://github.com/TheNewEconomy/PhantomWorlds
            "Hyperverse", // https://github.com/Incendo/Hyperverse
            "LightWorlds", // https://github.com/justin0-0/LightWorlds
            "SolarSystem", // https://github.com/OneLiteFeatherNET/SolarSystemPlugin
            "MoreFoWorld", // https://github.com/Folia-Inquisitors/MoreFoWorld
            "WorldManager", // https://www.spigotmc.org/resources/worldmanager-1-8-1-18-free-download-api.101875/
            "GWorld", // https://github.com/Gilljan/GWorld
            "LilWorlds", // https://github.com/QQuantumBits/LilWorlds
            "WorldMaster", // https://www.spigotmc.org/resources/worldmaster.101171/
            "TheGalaxyLimits", // https://hangar.papermc.io/TheGlitchedVirus/thegalaxylimits
            "WorldMagic", // https://github.com/hotwopik/WorldMagic
            "BulMultiverse", // https://github.com/BulPlugins/BulMultiverse
            "MultiWorlds999", // https://modrinth.com/project/BHWwXJ13
            "worldmgr", // https://dev.bukkit.org/projects/worldmgr
            "MegaVerse" // https://modrinth.com/plugin/megaverse
    );

    private final VersionHandler versionHandler = selectImplementation();
    private final PluginVersionChecker versionChecker = new PluginVersionChecker(this);
    private final Metrics metrics = new Metrics(this, 25295);
    private final FastStatsContext context = FastStatsBukkit.builder(this)
            .metrics(factory -> factory
                    .addMetric(worldManagementPlugins())
                    .create())
            .errorTrackerService(ERROR_TRACKER)
            .build();

    private final Key key = Key.key("perworlds", "translations");
    private final Path translations = getDataPath().resolve("translations");
    private final ComponentBundle bundle = ComponentBundle.builder(key, translations)
            .placeholder("prefix", "prefix")
            .resource("per-worlds.properties", Locale.US)
            .resource("per-worlds_german.properties", Locale.GERMANY)
            .build();

    private final PaperGroupProvider provider = new PaperGroupProvider(this);
    private final boolean groupsExist = Files.exists(provider.getDataFolder());

    private final FileIO<PluginConfig> config = new GsonFile<>(
            getDataPath().resolve("config.json"), new PluginConfig()
    ).validate().save();

    private final Set<Importer> importers = Set.of(
            new MVInventoriesImporter(this),
            new MWImporter(this)
    );

    public PerWorldsPlugin() {
        getComponentLogger().info("Using implementation: {}", versionHandler.getClass().getName());
    }

    private VersionHandler selectImplementation() {
        final var version = ServerBuildInfo.buildInfo().minecraftVersionId();
        return switch (version) {
            case "26.1", "26.1.1", "26.1.2" -> new net.thenextlvl.perworlds.versions.v26_1_2.SimpleVersionHandler(this);
            case "26.2" -> new net.thenextlvl.perworlds.versions.v26_2.SimpleVersionHandler(this);
            case "26.3" -> new net.thenextlvl.perworlds.versions.v26_3.SimpleVersionHandler(this);
            case "26.4", "26.4.1" -> new net.thenextlvl.perworlds.versions.v26_4.SimpleVersionHandler(this);
            default -> throw new IllegalStateException(
                    "No implementation found for version: " + version + ", check for an update."
            );
        };
    }

    public VersionHandler handler() {
        return versionHandler;
    }

    @Override
    public void handleError(final Throwable throwable, final String message, final Object... arguments) {
        final var args = Arrays.copyOf(arguments, arguments.length + 1);
        args[arguments.length] = throwable;
        getComponentLogger().error(message, args);
        getComponentLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
        ERROR_TRACKER.trackError(throwable);
    }

    @Override
    public void onLoad() {
        versionChecker.checkVersion();
        addCustomCharts();
        registerServices();
        registerCommands();
    }

    @Override
    public void onEnable() {
        context.ready();
        scheduleDelayedInitTask();
        registerListeners();
        warnWorldManager();
        loadGroups();
    }

    @Override
    public void onDisable() {
        context.shutdown();
        metrics.shutdown();
        persistGroups();
    }

    private void registerServices() {
        getServer().getServicesManager().register(GroupProvider.class, provider, this, ServicePriority.Highest);
    }

    private void scheduleDelayedInitTask() {
        if (!groupsExist || config().migrateToGroup == null)
            getServer().getGlobalRegionScheduler().execute(this, this::setupNotice);
        getServer().getGlobalRegionScheduler().execute(this, () -> {
            this.importers.stream().filter(Importer::isAvailable).forEach(this::importNotice);
        });
    }

    private void importNotice(final Importer importer) {
        final var notice = List.of(
                "It appears you have been using " + importer.getName() + " before",
                "To migrate your data to PerWorlds, run '/world group import " + importer.getName() + "'",
                "The import process does not delete or override any existing data!",
                "This message will disappear as soon as you delete the folder '" + importer.getDataPath() + "'"
        );
        final var separator = "-".repeat(notice.stream().mapToInt(String::length).max().orElse(0));
        getComponentLogger().info(separator);
        notice.forEach(getComponentLogger()::info);
        getComponentLogger().info(separator);
    }

    private void setupNotice() {
        final var separator = "-".repeat(86);
        getComponentLogger().warn(separator);
        if (groupsExist) getComponentLogger().warn("PerWorlds is not properly configured yet!");
        else getComponentLogger().warn("This is your first startup using PerWorlds");
        getComponentLogger().warn("The main command to interact with PerWorlds is '/world group'");
        getComponentLogger().warn("To automatically group all existing worlds, run '/world group auto'");
        getComponentLogger().warn("");
        getComponentLogger().warn("Before your settings come into effect, you have to define a group");
        getComponentLogger().warn("to migrate all pre-existing player data to");
        getComponentLogger().warn("You can do this by running '/world group migrate <group>'");
        getComponentLogger().warn("");
        getComponentLogger().warn("Refer to the wiki to learn how to manage groups: {}", DOCS_URL);
        getComponentLogger().warn(separator);
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new ChatListener(provider), this);
        getServer().getPluginManager().registerEvents(new ConnectionListener(provider), this);
        getServer().getPluginManager().registerEvents(new MessageListener(this), this);
        getServer().getPluginManager().registerEvents(new PluginListener(provider), this);
        getServer().getPluginManager().registerEvents(new RespawnListener(provider), this);
        getServer().getPluginManager().registerEvents(new TeleportListener(provider), this);
        getServer().getPluginManager().registerEvents(new WorldListener(provider), this);
    }

    private void warnWorldManager() {
        final var plugin = knownWorldManagers.stream()
                .filter(name -> !name.equals("Worlds"))
                .map(getServer().getPluginManager()::getPlugin)
                .filter(Objects::nonNull)
                .findAny()
                .map(Plugin::getName)
                .orElse(null);
        if (plugin == null) return;
        getComponentLogger().warn("It appears you are using a third party world management plugin");
        getComponentLogger().warn("Consider switching from '{}' to 'Worlds' for first hand support", plugin);
        getComponentLogger().warn("Download at: https://modrinth.com/project/gBIw3Gvy");
    }

    private void loadGroups() {
        if (!groupsExist) return;
        final var suffix = ".dat";
        try (final var files = Files.list(provider.getDataFolder())) {
            files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(suffix))
                    .forEach(name -> {
                        final var trimmed = name.substring(0, name.length() - suffix.length());
                        if (!provider.hasGroup(trimmed)) provider.createGroup(trimmed);
                    });
        } catch (final IOException e) {
            getComponentLogger().error("Failed to load groups", e);
            getComponentLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            PerWorldsPlugin.ERROR_TRACKER.trackError(e);
        }
    }

    private void persistGroups() {
        provider.getAllGroups().forEach(group -> {
            group.persistPlayerData();
            group.persist();
        });
    }

    private void registerCommands() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            final var world = event.registrar().getDispatcher().getRoot().getChild("world");
            final var command = WorldCommand.create(this, world);
            event.registrar().register(command, "The main command to interact with this plugin");
        });
    }

    public Set<Importer> importers() {
        return importers;
    }

    public FileIO<PluginConfig> configFile() {
        return config;
    }

    public PluginConfig config() {
        return config.getRoot();
    }

    public PaperGroupProvider groupProvider() {
        return provider;
    }

    public ComponentBundle bundle() {
        return bundle;
    }

    private String @Nullable [] worldManagementPlugins = null;
    private @Nullable String worldManagementPlugin = null;

    private void addCustomCharts() {
        metrics.addCustomChart(new SimplePie("world_management_plugin", () -> {
            if (worldManagementPlugin != null) return worldManagementPlugin;
            final var worldManager = knownWorldManagers.stream()
                    .filter(name -> getServer().getPluginManager().getPlugin(name) != null)
                    .findAny().orElse("None");
            return worldManagementPlugin = worldManager;
        }));
    }

    private Metric<String[]> worldManagementPlugins() {
        return Metric.stringArray("world_management_plugins", () -> {
            if (worldManagementPlugins != null) return worldManagementPlugins;
            final var worldManagers = knownWorldManagers.stream()
                    .filter(name -> getServer().getPluginManager().getPlugin(name) != null)
                    .toArray(String[]::new);
            return this.worldManagementPlugins = worldManagers;
        });
    }
}
