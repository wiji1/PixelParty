package dev.wiji.pixelparty.inventory;

import dev.wiji.pixelparty.bmc.BMCClient;
import dev.wiji.pixelparty.enums.LeaderboardStatistic;
import dev.wiji.pixelparty.enums.LeaderboardType;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RankedGUI extends GUI {

	InventoryPanel rankedPanel;

	public RankedGUI(Player player) {
		super(player);

		rankedPanel = new RankedPanel(this);
		setHomePanel(rankedPanel);
	}

	public static class RankedPanel extends InventoryPanel {

		public RankedPanel(GUI gui) {
			super(gui);

			PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);

			ItemStack normal = new ItemStack(Material.MUSIC_DISC_13);
			ItemMeta normalMeta = normal.getItemMeta();
			normalMeta.addItemFlags(ItemFlag.values());
			normalMeta.setDisplayName(Misc.color("&eNormal Queue"));
			
			List<String> normalLore = new ArrayList<>();
			normalLore.add("");
			normalLore.add(Misc.color("&7ELO: &e" + pixelPlayer.getLeaderboardStat(LeaderboardType.LIFETIME, LeaderboardStatistic.NORMAL_ELO)));
			normalLore.add("");
			normalLore.add(Misc.color("&eClick to play!"));
			
			normalMeta.setLore(normalLore);
			normal.setItemMeta(normalMeta);

			addTaggedItem(11, () -> normal, event -> {
				sendQueueMessage((Player) event.getWhoClicked(), ServerType.NORMAL);
			}).setItem();

			ItemStack hyper = new ItemStack(Material.MUSIC_DISC_BLOCKS);
			ItemMeta hyperMeta = hyper.getItemMeta();
			hyperMeta.addItemFlags(ItemFlag.values());
			hyperMeta.setDisplayName(Misc.color("&dHyper Queue"));

			List<String> hyperLore = new ArrayList<>();
			hyperLore.add("");
			hyperLore.add(Misc.color("&7ELO: &e" + pixelPlayer.getLeaderboardStat(LeaderboardType.LIFETIME, LeaderboardStatistic.HYPER_ELO)));
			hyperLore.add("");
			hyperLore.add(Misc.color("&eClick to play!"));

			hyperMeta.setLore(hyperLore);
			hyper.setItemMeta(hyperMeta);

			addTaggedItem(15, () -> hyper, event -> {
				sendQueueMessage((Player) event.getWhoClicked(), ServerType.HYPER);
			}).setItem();
		}

		public void sendQueueMessage(Player player, ServerType serverType) {
			UUID uuid = player.getUniqueId();

			if (RedisStateManager.getInstance().isPlayerLocked(uuid)) {
				player.sendMessage(Misc.color("&cYou must wait for your ranked game to end before re-queuing!"));
				player.closeInventory();
				return;
			}

			if (RedisStateManager.getInstance().isOnQueueCooldown(uuid)) {
				player.sendMessage(Misc.color("&cPlease wait before queuing again!"));
				player.closeInventory();
				return;
			}

			RedisStateManager.getInstance().setQueueCooldown(uuid);

			String deployment = serverType == ServerType.NORMAL ? "ranked-normal" : "ranked-hyper";
			BMCClient.getInstance().queuePlayer(uuid, deployment);

			player.sendMessage(Misc.color("&aQueuing for Ranked " + serverType.name() + "..."));
			player.closeInventory();
		}

		@Override
		public String getName() {
			return "Ranked Queue";
		}

		@Override
		public int getRows() {
			return 3;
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
	}
}
