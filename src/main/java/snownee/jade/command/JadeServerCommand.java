package snownee.jade.command;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import snownee.jade.Jade;
import snownee.jade.impl.config.ServerConfig;
import snownee.jade.network.ShowOverlayPacket;
import snownee.jade.util.CommonProxy;
import snownee.jade.util.JadeServerPlayer;

public class JadeServerCommand {

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(Jade.ID)
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("show")
						.then(Commands.argument("targets", EntityArgument.players())
								.executes(context -> showOrHideFromServer(EntityArgument.getPlayers(context, "targets"), true))))
				.then(Commands.literal("hide")
						.then(Commands.argument("targets", EntityArgument.players())
								.executes(context -> showOrHideFromServer(EntityArgument.getPlayers(context, "targets"), false))))
				.then(Commands.literal("max_position_deviation")
						.executes(context -> {
							int value = ServerConfig.get().maxPositionDeviation();
							context.getSource()
									.sendSuccess(() -> Component.translatable("command.jade.max_position_deviation.get", value), false);
							return 1;
						})
						.then(Commands.argument("value", IntegerArgumentType.integer(0, ServerConfig.MAX_POSITION_DEVIATION_LIMIT))
								.executes(context -> {
									int value = IntegerArgumentType.getInteger(context, "value");
									ServerConfig.setMaxPositionDeviation(value);
									context.getSource()
											.sendSuccess(() -> Component.translatable("command.jade.max_position_deviation.set", value), true);
									return 1;
								}))));
	}

	public static int showOrHideFromServer(Collection<ServerPlayer> players, boolean show) {
		ShowOverlayPacket msg = new ShowOverlayPacket(show);
		players = players.stream().filter((player -> ((JadeServerPlayer) player).jade$isConnected())).toList();
		for (ServerPlayer player : players) {
			CommonProxy.sendPacket(player, msg);
		}
		return players.size();
	}
}
