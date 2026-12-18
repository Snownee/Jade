package snownee.jade.impl.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import snownee.jade.Jade;
import snownee.jade.util.JsonConfig;

public record ServerConfig(int maxPositionDeviation) {
	public static final int DEFAULT_MAX_POSITION_DEVIATION = 21;
	public static final int MAX_POSITION_DEVIATION_LIMIT = 1000;
	public static final Codec<ServerConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(0, MAX_POSITION_DEVIATION_LIMIT)
					.optionalFieldOf("maxPositionDeviation", DEFAULT_MAX_POSITION_DEVIATION)
					.forGetter(ServerConfig::maxPositionDeviation))
			.apply(i, ServerConfig::new));
	private static final JsonConfig<ServerConfig> INSTANCE = new JsonConfig<>(
			Jade.ID + "/server",
			CODEC,
			null,
			() -> new ServerConfig(DEFAULT_MAX_POSITION_DEVIATION));

	public static ServerConfig get() {
		return INSTANCE.get();
	}

	public static void setMaxPositionDeviation(int maxPositionDeviation) {
		INSTANCE.write(INSTANCE.getFile(), new ServerConfig(maxPositionDeviation), true);
	}
}