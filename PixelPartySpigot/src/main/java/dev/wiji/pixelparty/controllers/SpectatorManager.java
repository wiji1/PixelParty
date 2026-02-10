package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.bmc.BMCClient;
import dev.wiji.pixelparty.enums.NBTTag;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.inventory.SpectatorGUI;
import dev.wiji.pixelparty.inventory.TeleporterGUI;
import dev.wiji.pixelparty.util.ItemNBTUtil;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpectatorManager implements Listener {

	public Map<Player, BukkitTask> teleportingPlayers = new HashMap<>();

	public SpectatorManager() {

	}

	public static void setSpectator(Player player) {
		giveItems(player);
		giveLobbyButton(player);
		player.setAllowFlight(true);
	}

	public static void giveItems(Player player) {
		NamespacedKey teleporterKey = new NamespacedKey(PixelParty.INSTANCE, NBTTag.TELEPORTER.getRef());
		NamespacedKey spectatorKey = new NamespacedKey(PixelParty.INSTANCE, NBTTag.SPECTATOR_SETTINGS.getRef());
		NamespacedKey playAgainKey = new NamespacedKey(PixelParty.INSTANCE, NBTTag.PLAY_AGAIN.getRef());

		ItemStack compass = new ItemStack(Material.COMPASS);
		ItemMeta compassMeta = compass.getItemMeta();
		compassMeta.setDisplayName(Misc.color("&b&lTeleporter &7(Right Click)"));
		List<String> compassLore = new ArrayList<>();
		compassLore.add(Misc.color("&7Right-click to spectate players!"));
		compassMeta.setLore(compassLore);
		compassMeta.getPersistentDataContainer().set(teleporterKey, PersistentDataType.BOOLEAN, true);
		compass.setItemMeta(compassMeta);

		player.getInventory().setItem(0, compass);


		ItemStack settings = new ItemStack(Material.COMPARATOR);
		ItemMeta settingsMeta = settings.getItemMeta();
		settingsMeta.setDisplayName(Misc.color("&b&lSpectator Settings &7(Right Click)"));
		List<String> settingsLore = new ArrayList<>();
		settingsLore.add(Misc.color("&7Right-click to change your spectator settings!"));
		settingsMeta.setLore(settingsLore);
		settingsMeta.getPersistentDataContainer().set(spectatorKey, PersistentDataType.BOOLEAN, true);
		settings.setItemMeta(settingsMeta);

		player.getInventory().setItem(4, settings);


		ItemStack playAgain = new ItemStack(Material.PAPER);
		ItemMeta playAgainMeta = playAgain.getItemMeta();
		playAgainMeta.setDisplayName(Misc.color("&b&lPlay Again &7(Right Click)"));
		List<String> playAgainLore = new ArrayList<>();
		playAgainLore.add(Misc.color("&7Right-click to play another game!"));
		playAgainMeta.setLore(playAgainLore);
		playAgainMeta.getPersistentDataContainer().set(playAgainKey, PersistentDataType.BOOLEAN, true);
		playAgain.setItemMeta(playAgainMeta);

		player.getInventory().setItem(7, playAgain);
	}

	public static void giveLobbyButton(Player player) {
		NamespacedKey lobbyKey = new NamespacedKey(PixelParty.INSTANCE, NBTTag.BACK_TO_LOBBY.getRef());

		ItemStack lobby = new ItemStack(Material.RED_BED);
		ItemMeta lobbyMeta = lobby.getItemMeta();
		lobbyMeta.setDisplayName(Misc.color("&c&lReturn to Lobby &7(Right Click)"));
		List<String> lobbyLore = new ArrayList<>();
		lobbyLore.add(Misc.color("&7Right-click to return to the lobby!"));
		lobbyMeta.setLore(lobbyLore);
		lobbyMeta.getPersistentDataContainer().set(lobbyKey, PersistentDataType.BOOLEAN, true);
		lobby.setItemMeta(lobbyMeta);

		player.getInventory().setItem(8, lobby);
	}

	@EventHandler
	public void onInteract(PlayerInteractEvent event) {
		if(event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) return;

		Player player = event.getPlayer();
		ItemStack item = event.getItem();

		if(Misc.isAirOrNull(item)) return;

		if(ItemNBTUtil.hasTag(item, NBTTag.TELEPORTER)) {
			TeleporterGUI gui = new TeleporterGUI(player);
			gui.open();
			return;
		}

		if(ItemNBTUtil.hasTag(item, NBTTag.SPECTATOR_SETTINGS)) {
			SpectatorGUI gui = new SpectatorGUI(player);
			gui.open();
			return;
		}

		if(ItemNBTUtil.hasTag(item, NBTTag.PLAY_AGAIN)) {
			ServerType serverType = PixelParty.serverType;
			boolean isRanked = PixelParty.gameManager.ranked;
			String deployment;

			switch(serverType) {
				case NORMAL:
					deployment = isRanked ? "ranked-normal" : "normal";
					break;
				case HYPER:
					deployment = isRanked ? "ranked-hyper" : "hyper";
					break;
				default:
					player.sendMessage(Misc.color("&cCannot queue from this server type!"));
					return;
			}

			BMCClient.getInstance().queuePlayer(player.getUniqueId(), deployment);
			player.sendMessage(Misc.color("&aQueuing for another game..."));
			return;
		}

		if(ItemNBTUtil.hasTag(item, NBTTag.BACK_TO_LOBBY)) {

			if(teleportingPlayers.containsKey(player)) {
				player.sendMessage(Misc.color("&c&lTeleport cancelled!"));
				BukkitTask task = teleportingPlayers.get(player);
				task.cancel();
				teleportingPlayers.remove(player);
				return;
			}

			teleportingPlayers.put(player, new BukkitRunnable() {
				@Override
				public void run() {
					teleportingPlayers.remove(player);

					BMCClient.getInstance().queuePlayer(player.getUniqueId(), "lobby");
					player.sendMessage(Misc.color("&aSending you to lobby..."));
				}
			}.runTaskLater(PixelParty.INSTANCE, 60));

			player.sendMessage(Misc.color("&a&lTeleporting you to the lobby in 3 seconds... Right-click again to cancel the teleport!"));
		}
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		teleportingPlayers.remove(event.getPlayer());
	}
}
