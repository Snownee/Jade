package snownee.jade.network;

import java.util.Objects;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import snownee.jade.Jade;
import snownee.jade.JadeClient;
import snownee.jade.api.JadeIds;

public record ReceiveDataPacket(CompoundTag tag) implements CustomPacketPayload {
	public static final int MAX_SIZE = 16 * 1024;
	public static final int MAX_SIZE_SINGLEPLAYER = 1024 * 1024;
	public static final String DATA_TOO_LARGE_KEY = "JadeDataTooLarge";
	public static final Type<ReceiveDataPacket> TYPE = new Type<>(JadeIds.PACKET_RECEIVE_DATA);
	public static final StreamCodec<FriendlyByteBuf, ReceiveDataPacket> CODEC = StreamCodec.composite(
			ByteBufCodecs.COMPOUND_TAG,
			ReceiveDataPacket::tag,
			ReceiveDataPacket::new
	);
	private static int spamCount;

	public static void handle(ReceiveDataPacket message, ClientPayloadContext context) {
		context.execute(() -> {
			JadeClient.tickHandler().setData(message.tag);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void send(CompoundTag tag, ServerPayloadContext context) {
		int maxSize = isSingleplayer(context.player()) ? MAX_SIZE_SINGLEPLAYER : MAX_SIZE;
		int size = tag.sizeInBytes();
		if (size > maxSize) {
			if (spamCount++ < 1) {
				Jade.LOGGER.debug("Data size is too large: {}, max: {}, data: {}", size, maxSize, tag);
			}
			tag.putBoolean(DATA_TOO_LARGE_KEY, true);
			while (tag.sizeInBytes() > maxSize) {
				if (!removeLargest(tag, 0, 1)) {
					break;
				}
			}
		}
		context.sendPacket(new ReceiveDataPacket(tag));
	}

	private static boolean isSingleplayer(ServerPlayer player) {
		return player.level().getServer().isSingleplayerOwner(new NameAndId(player.getGameProfile()));
	}

	private static boolean removeLargest(CompoundTag tag, int depth, int maxDepth) {
		int largestSize = 0;
		String largestKey = null;
		Tag largestValue = null;
		for (String key : tag.keySet()) {
			Tag childTag = Objects.requireNonNull(tag.get(key));
			int size = childTag.sizeInBytes();
			if (size > largestSize) {
				largestSize = size;
				largestKey = key;
				largestValue = childTag;
			}
		}
		if (largestKey == null) {
			return false;
		}
		if (depth < maxDepth && largestValue instanceof CompoundTag) {
			if (!removeLargest((CompoundTag) largestValue, depth + 1, maxDepth)) {
				tag.remove(largestKey);
			}
		} else {
			tag.remove(largestKey);
		}
		return true;
	}
}
