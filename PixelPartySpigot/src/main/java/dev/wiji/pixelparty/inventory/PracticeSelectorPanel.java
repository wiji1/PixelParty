package dev.wiji.pixelparty.inventory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.kyriji.bigminecraftapi.objects.MinecraftInstance;
import dev.wiji.pixelparty.bmc.BMCClient;
import dev.wiji.pixelparty.controllers.LobbyManager;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.util.MetaDataUtil;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class PracticeSelectorPanel extends InventoryPanel {

	private static final Gson gson = new Gson();
	private static final int MAX_PRACTICE_SERVERS = 5;

	private final List<PracticeServerInfo> servers;

	public PracticeSelectorPanel(GUI gui, List<MinecraftInstance> instances, Map<String, UUID> owners) {
		super(gui, true);

		this.servers = new ArrayList<>();

		for (MinecraftInstance instance : instances) {
			String instanceId = instance.getIp();
			UUID owner = owners.get(instanceId);

			if (owner == null) continue;

			PracticeSettings settings = getSettingsFromRedis(instanceId);
			int playerCount = instance.getPlayers().size();

			servers.add(new PracticeServerInfo(instanceId, instance.getName().toUpperCase(), owner, playerCount, settings));
		}

		buildInventory();

		buildServerItems();
		addCreateServerButton();
	}

	private void buildServerItems() {
		for (PracticeServerInfo server : servers) {
			boolean canJoin = !server.settings.isPrivate;
			ChatColor color = canJoin ? ChatColor.GREEN : ChatColor.RED;

			ItemStack head = MetaDataUtil.getPlayerSkull(Objects.requireNonNull(MetaDataUtil.getCachedSkin(server.owner)));
			SkullMeta skullMeta = (SkullMeta) head.getItemMeta();
			skullMeta.setDisplayName(color + server.displayName);

			List<String> lore = new ArrayList<>();
			lore.add(Misc.color("&7Owner: ") + MetaDataUtil.getDisplayName(server.owner));
			lore.add("");
			lore.add(Misc.color("&7Players: &e" + server.playerCount));
			lore.add("");
			lore.add(color + (canJoin ? "Click to join" : "Server is private!"));

			skullMeta.setLore(lore);
			head.setItemMeta(skullMeta);

			final PracticeServerInfo serverInfo = server;
			addTaggedItem(getSlot(), () -> head, (event) -> {
				if (!canJoin) {
					player.sendMessage(Misc.color("&cThis server is private!"));
					return;
				}

				player.closeInventory();
				player.sendMessage(Misc.color("&aConnecting to practice server..."));

				BMCClient.getInstance().transferPlayer(player.getUniqueId(), serverInfo.instanceId);
			}).setItem();
		}
	}

	private void addCreateServerButton() {
		int serversLeft = MAX_PRACTICE_SERVERS - servers.size();

		ItemStack createServer = new ItemStack(Material.LIME_TERRACOTTA, 1);
		ItemMeta createServerMeta = createServer.getItemMeta();
		ChatColor color = serversLeft == 0 ? ChatColor.RED : ChatColor.GREEN;
		createServerMeta.setDisplayName(Misc.color(color + "Create Server"));

		List<String> lore = new ArrayList<>();
		lore.add(Misc.color("&7Create your own practice server"));
		lore.add("");
		lore.add(Misc.color("&7Available Servers: " + color + serversLeft));
		lore.add("");
		lore.add(color + (serversLeft == 0 ? "No servers available" : "Click to create"));
		createServerMeta.setLore(lore);
		createServer.setItemMeta(createServerMeta);

		int slot = getInventory().getSize() - (5 + (servers.isEmpty() ? 9 : 0));
		addTaggedItem(slot, () -> createServer, (event) -> {
			if (serversLeft == 0) {
				player.sendMessage(Misc.color("&cNo practice servers available! Try again later."));
				return;
			}

			player.closeInventory();
			LobbyManager.queuePlayer(player, ServerType.PRACTICE);
		}).setItem();
	}

	private PracticeSettings getSettingsFromRedis(String instanceId) {
		try {
			String json = RedisStateManager.getInstance().getPracticeSettings(instanceId);
			if (json == null || json.isEmpty()) return new PracticeSettings();

			Type mapType = new TypeToken<Map<String, Object>>(){}.getType();
			Map<String, Object> data = gson.fromJson(json, mapType);

			PracticeSettings settings = new PracticeSettings();
			if (data.containsKey("isPrivate")) settings.isPrivate = (Boolean) data.get("isPrivate");
			return settings;
		} catch (Exception e) {
			return new PracticeSettings();
		}
	}

	int currentSlot = 10;
	public int getSlot() {
		int toReturn = currentSlot;
		currentSlot++;
		if (currentSlot % 9 == 8) currentSlot += 2;
		return toReturn;
	}

	@Override
	public String getName() {
		return "Practice Servers";
	}

	@Override
	public int getRows() {
		int items = servers.size();
		return items == 0 ? 3 : (int) (Math.ceil(items / 7D) + 3);
	}

	@Override
	public void onClick(InventoryClickEvent event) {
	}

	@Override
	public void onOpen(InventoryOpenEvent event) {
	}

	@Override
	public void onClose(InventoryCloseEvent event) {
	}

	private static class PracticeServerInfo {
		final String instanceId;
		final String displayName;
		final UUID owner;
		final int playerCount;
		final PracticeSettings settings;

		PracticeServerInfo(String instanceId, String displayName, UUID owner, int playerCount, PracticeSettings settings) {
			this.instanceId = instanceId;
			this.displayName = displayName;
			this.owner = owner;
			this.playerCount = playerCount;
			this.settings = settings;
		}
	}

	private static class PracticeSettings {
		boolean isPrivate = false;
	}
}
