package dev.wiji.pixelparty.inventory;

import dev.kyriji.bigminecraftapi.objects.MinecraftInstance;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ServerSelectorGUI extends GUI {
	PracticeSelectorPanel practiceSelectorPanel;

	public ServerSelectorGUI(Player player, List<MinecraftInstance> instances, Map<String, UUID> owners) {
		super(player);

		practiceSelectorPanel = new PracticeSelectorPanel(this, instances, owners);
		setHomePanel(practiceSelectorPanel);
	}
}
