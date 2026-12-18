package net.thenextlvl.perworlds.command;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.thenextlvl.perworlds.PerWorldsPlugin;
import net.thenextlvl.perworlds.WorldGroup;
import net.thenextlvl.perworlds.command.argument.GroupArgument;
import net.thenextlvl.perworlds.command.brigadier.BrigadierCommand;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldCommand extends BrigadierCommand {
    private WorldCommand(final PerWorldsPlugin plugin) {
        super(plugin, "world", "perworlds.command");
    }

    /**
     * Creates the world command, merging it with an already registered world command if present.
     *
     * @param plugin   the plugin instance
     * @param existing the already registered world command, or {@code null} if none exists
     * @return the created command node
     */
    public static LiteralCommandNode<CommandSourceStack> create(final PerWorldsPlugin plugin, @Nullable final CommandNode<CommandSourceStack> existing) {
        final var builder = new WorldCommand(plugin).create()
                .then(GroupCommand.create(plugin));
        if (existing == null) return builder.build();
        final var requirement = builder.getRequirement();
        final var command = builder.requires(source -> requirement.test(source) || existing.canUse(source)).build();
        existing.getChildren().forEach(command::addChild);
        return command;
    }

    public static RequiredArgumentBuilder<CommandSourceStack, WorldGroup> groupArgument(final PerWorldsPlugin plugin, final boolean listAll) {
        return Commands.argument("group", new GroupArgument(plugin, listAll));
    }
}
