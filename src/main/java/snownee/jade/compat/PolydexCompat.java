package snownee.jade.compat;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class PolydexCompat implements RecipeLookupPlugin {
	@Override
	public RecipeLookupResult lookup(ItemStack itemStack, @Nullable Identifier specialId, boolean uses) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return RecipeLookupResult.FAIL;
		}
		SuggestionBox commandSuggestions = connection.commandSuggestions();
		boolean hasPolydex = commandSuggestions.parse("polydex", connection.getSuggestionsProvider())
				.parseResults()
				.getContext()
				.getNodes()
				.stream()
				.anyMatch(node -> node.getNode().getName().equals("polydex"));
		if (!hasPolydex) {
			return RecipeLookupResult.FAIL;
		}
		Identifier id = specialId != null ? specialId : itemStack.typeHolder().unwrapKey().orElseThrow().identifier();
		return new RecipeLookupResult(
				"polydex",
				specialId != null ? 10f : 0.1f,
				(s, results) -> connection.sendCommand("polydex %s %s".formatted(uses ? "entry_usage" : "entry_result", id)));
	}
}
