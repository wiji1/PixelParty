package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.GameSound;
import dev.wiji.pixelparty.enums.NBTTag;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.enums.Skin;
import dev.wiji.pixelparty.inventory.FloorSelectGUI;
import dev.wiji.pixelparty.inventory.PrivacyGUI;
import dev.wiji.pixelparty.objects.PracticeProfile;
import dev.wiji.pixelparty.util.ItemNBTUtil;
import dev.wiji.pixelparty.util.MetaDataUtil;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class PracticeManager implements Listener {

	public static final int SETTINGS_SLOT = 7;

	public static List<UUID> settingsPlayers = new ArrayList<>();
	public static Map<UUID, ArmorStand> spawnMap = new HashMap<>();
	public static List<ArmorStand> colorList = new ArrayList<>();

	public static boolean isInSettings(Player player) {
		return settingsPlayers.contains(player.getUniqueId());
	}

	public static void giveSettingsItem(Player player) {
		player.getInventory().setItem(SETTINGS_SLOT, getSettingsItem());
	}

	@EventHandler
	public void onSpawnPlace(PlayerInteractEvent event) {
		if(event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) return;
		if(PixelParty.serverType != ServerType.PRACTICE) return;

		ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
		if(Misc.isAirOrNull(item)) return;

		Block clickedBlock = event.getClickedBlock();
		if(clickedBlock != null && !PixelParty.gameManager.floorManager.isOnFloor(clickedBlock.getLocation())) return;

		if(ItemNBTUtil.hasTag(item, NBTTag.SPAWN_SELECT)) {
			event.setCancelled(true);
			if(event.getAction() == Action.RIGHT_CLICK_AIR) return;

			if(spawnMap.containsKey(event.getPlayer().getUniqueId())) {
				ArmorStand oldStand = spawnMap.get(event.getPlayer().getUniqueId());
				if(oldStand != null) oldStand.remove();

				spawnMap.remove(event.getPlayer().getUniqueId());
			}

			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&aSpawn point selected! Punch to remove.", 1);
			GameSound.ITEM_PLACE.play(event.getPlayer());

			Location loc = Objects.requireNonNull(event.getClickedBlock()).getLocation().add(0.5, 0.1, 0.5);
			loc.setYaw(event.getPlayer().getLocation().getYaw());

			ArmorStand stand = event.getPlayer().getWorld().spawn(loc, ArmorStand.class, armorStand -> {
				armorStand.setVisible(false);
				armorStand.setSmall(true);
				armorStand.setGravity(false);
				armorStand.setMarker(false);
				armorStand.getEquipment().setHelmet(MetaDataUtil.getPlayerSkull(Skin.SPAWN_SELECT));
			});

			spawnMap.put(event.getPlayer().getUniqueId(), stand);

			ArmorStandVisibilityManager.registerSpawnMarker(event.getPlayer().getUniqueId(), stand);
		}
	}

	@EventHandler
	public void onColorInteract(PlayerInteractEvent event) {
		if(PixelParty.serverType != ServerType.PRACTICE) return;

		ItemStack itemStack = event.getItem();
		if(Misc.isAirOrNull(itemStack)) return;

		PracticeProfile profile = PixelParty.gameManager.practiceProfile;
		if(!profile.getManagerList().contains(event.getPlayer().getUniqueId()) && PixelParty.owner != event.getPlayer()) return;

		if(ItemNBTUtil.hasTag(itemStack, NBTTag.COLOR_SELECT)) {
			event.setCancelled(true);

			if(event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) return;

			if(event.getPlayer().isSneaking() && !colorList.isEmpty()) {
				for(ArmorStand armorStand : colorList) {
					if (armorStand == null) continue;

					ArmorStandVisibilityManager.unregisterArmorStand(armorStand);
					armorStand.remove();
				}

				colorList.clear();
				ActionBarManager.sendActionBarMessage(event.getPlayer(), "&cColor points removed!", 1);
				GameSound.ITEM_BREAK.play(event.getPlayer());
			}

			if(event.getAction() == Action.RIGHT_CLICK_BLOCK) {
				ActionBarManager.sendActionBarMessage(event.getPlayer(), "&cColor point selected! Punch to remove. Shift Right-Click to remove all.", 1);
				GameSound.ITEM_PLACE.play(event.getPlayer());

				Location loc = Objects.requireNonNull(event.getClickedBlock()).getLocation().add(0.5, 0.1, 0.5);

				ArmorStand stand = event.getPlayer().getWorld().spawn(loc, ArmorStand.class, armorStand -> {
					armorStand.setVisible(false);
					armorStand.setSmall(true);
					armorStand.setGravity(false);
					armorStand.setMarker(false);
					armorStand.getEquipment().setHelmet(MetaDataUtil.getPlayerSkull(Skin.COLOR_SELECT));
				});

				colorList.add(stand);
				ArmorStandVisibilityManager.registerColorMarker(stand);
			}
		}
	}

	@EventHandler
	public void onArmorStandDamage(EntityDamageByEntityEvent event) {
		if(PixelParty.serverType != ServerType.PRACTICE) return;
		if(!(event.getEntity() instanceof ArmorStand stand)) return;
		if(!(event.getDamager() instanceof Player player)) return;

		PracticeProfile profile = PixelParty.gameManager.practiceProfile;

		event.setCancelled(true);

		if(spawnMap.containsValue(stand)) {
			spawnMap.values().removeIf(s -> {
				if(!s.equals(stand)) return false;

				ArmorStandVisibilityManager.unregisterArmorStand(stand);

				stand.remove();
				ActionBarManager.sendActionBarMessage(player, "&aSpawn point removed!", 1);
				GameSound.ITEM_BREAK.play(player);
				return true;
			});
			return;
		}

		if(!profile.getManagerList().contains(player.getUniqueId()) && PixelParty.owner != player) return;

		if(colorList.contains(stand)) {
			colorList.remove(stand);

			ArmorStandVisibilityManager.unregisterArmorStand(stand);

			stand.remove();
			ActionBarManager.sendActionBarMessage(player, "&cColor point removed!", 1);
			GameSound.ITEM_BREAK.play(player);
		}
	}

	@EventHandler
	public void onButtonInteract(PlayerInteractEvent event) {
		if(event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) return;
		if(PixelParty.serverType != ServerType.PRACTICE) return;
		if(Misc.isAirOrNull(event.getItem())) return;

		PracticeProfile profile = PixelParty.gameManager.practiceProfile;
		ItemStack item = event.getItem();

		NBTTag[] managerTags = {NBTTag.DECREASE_SPEED, NBTTag.PAUSE_GAME, NBTTag.INCREASE_SPEED, NBTTag.FLOOR_SELECT, NBTTag.TOGGLE_POWERUPS, NBTTag.COLOR_SELECT};
		for(NBTTag tag : managerTags) {
			if(ItemNBTUtil.hasTag(item, tag) && !profile.getManagerList().contains(event.getPlayer().getUniqueId()) && PixelParty.owner != event.getPlayer()) {
				ActionBarManager.sendActionBarMessage(event.getPlayer(), "&cYou must be a manager to do this!", 1);
				GameSound.ERROR.play(event.getPlayer());
				return;
			}
		}

		if(PixelParty.owner != event.getPlayer() && ItemNBTUtil.hasTag(item, NBTTag.PRIVACY_SETTINGS)) {
			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&cYou must be the server owner to do this!", 1);
			GameSound.ERROR.play(event.getPlayer());
			return;
		}

		if(ItemNBTUtil.hasTag(item, NBTTag.PRACTICE_SETTINGS)) {
			if(settingsPlayers.contains(event.getPlayer().getUniqueId())) return;

			giveSettingsItems(event.getPlayer());
			GameSound.CLICK.play(event.getPlayer());
			settingsPlayers.add(event.getPlayer().getUniqueId());

			ArmorStandVisibilityManager.showMarkersForPlayer(event.getPlayer());

		} else if(ItemNBTUtil.hasTag(item, NBTTag.EXIT_SETTINGS)) {
			removeSettingsItems(event.getPlayer());
			GameSound.CLICK.play(event.getPlayer());
			settingsPlayers.remove(event.getPlayer().getUniqueId());

			ArmorStandVisibilityManager.hideMarkersForPlayer(event.getPlayer());

		} else if(ItemNBTUtil.hasTag(item, NBTTag.FLOOR_SELECT)) {
			FloorSelectGUI gui = new FloorSelectGUI(event.getPlayer());
			gui.open();
		} else if(ItemNBTUtil.hasTag(item, NBTTag.TOGGLE_POWERUPS)) {
			boolean powerups = !profile.powerupsEnabled();
			profile.setPowerupsEnabled(powerups);
			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&3" + (powerups ? "Enabled" : "Disabled"), 1);
			GameSound.CLICK.play(event.getPlayer());
		} else if(ItemNBTUtil.hasTag(item, NBTTag.DECREASE_SPEED)) {
			profile.setRound(Math.max(1, profile.getRound() - 2));
			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&eRound Speed: " +
					PixelParty.gameManager.getRoundSpeed(profile.getRound()), 1);
			GameSound.CLICK.play(event.getPlayer());
		} else if(ItemNBTUtil.hasTag(item, NBTTag.INCREASE_SPEED)) {
			profile.setRound(Math.min(GameManager.MAX_ROUNDS, profile.getRound() + 2));
			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&eRound Speed: " +
					PixelParty.gameManager.getRoundSpeed(profile.getRound()), 1);
			GameSound.CLICK.play(event.getPlayer());
		} else if(ItemNBTUtil.hasTag(item, NBTTag.PAUSE_GAME)) {
			ActionBarManager.sendActionBarMessage(event.getPlayer(), "&e" + (profile.isPaused() ? "Resumed" : "Paused"), 1);
			profile.setPaused(!profile.isPaused());
			GameSound.CLICK.play(event.getPlayer());
		} if(ItemNBTUtil.hasTag(item, NBTTag.PRIVACY_SETTINGS)) {
			PrivacyGUI gui = new PrivacyGUI(event.getPlayer());
			gui.open();
		}
	}

	private void giveSettingsItems(Player player) {
		ItemStack exit = new ItemStack(Material.BARRIER);
		ItemMeta exitMeta = exit.getItemMeta();
		exitMeta.setDisplayName(ChatColor.RED + "Exit Settings");
		exit.setItemMeta(exitMeta);
		ItemNBTUtil.setBoolean(exit, NBTTag.EXIT_SETTINGS, true);

		ItemStack floor = new ItemStack(Material.PAPER);
		ItemMeta floorMeta = floor.getItemMeta();
		floorMeta.setDisplayName(ChatColor.GREEN + "Floor Selection");
		floor.setItemMeta(floorMeta);
		ItemNBTUtil.setBoolean(floor, NBTTag.FLOOR_SELECT, true);

		ItemStack color = MetaDataUtil.getPlayerSkull(Skin.COLOR_SELECT);
		ItemMeta colorMeta = color.getItemMeta();
		colorMeta.setDisplayName(ChatColor.RED + "Color Selection (Place)");
		color.setItemMeta(colorMeta);
		ItemNBTUtil.setBoolean(color, NBTTag.COLOR_SELECT, true);

		ItemStack spawn = MetaDataUtil.getPlayerSkull(Skin.SPAWN_SELECT);
		ItemMeta spawnMeta = spawn.getItemMeta();
		spawnMeta.setDisplayName(ChatColor.GREEN + "Spawn Selection (Place)");
		spawn.setItemMeta(spawnMeta);
		ItemNBTUtil.setBoolean(spawn, NBTTag.SPAWN_SELECT, true);

		ItemStack speedDecrease = MetaDataUtil.getPlayerSkull(Skin.MINUS);
		ItemMeta speedDecreaseMeta = speedDecrease.getItemMeta();
		speedDecreaseMeta.setDisplayName(ChatColor.YELLOW + "Decrease Speed");
		speedDecrease.setItemMeta(speedDecreaseMeta);
		ItemNBTUtil.setBoolean(speedDecrease, NBTTag.DECREASE_SPEED, true);

		ItemStack speedIncrease = MetaDataUtil.getPlayerSkull(Skin.PLUS);
		ItemMeta speedIncreaseMeta = speedIncrease.getItemMeta();
		speedIncreaseMeta.setDisplayName(ChatColor.YELLOW + "Increase Speed");
		speedIncrease.setItemMeta(speedIncreaseMeta);
		ItemNBTUtil.setBoolean(speedIncrease, NBTTag.INCREASE_SPEED, true);

		ItemStack pause = MetaDataUtil.getPlayerSkull(Skin.PAUSE);
		ItemMeta pauseMeta = pause.getItemMeta();
		pauseMeta.setDisplayName(ChatColor.YELLOW + "Pause Game");
		pause.setItemMeta(pauseMeta);
		ItemNBTUtil.setBoolean(pause, NBTTag.PAUSE_GAME, true);

		ItemStack powerup = new ItemStack(Material.BEACON);
		ItemMeta powerupMeta = powerup.getItemMeta();
		powerupMeta.setDisplayName(ChatColor.DARK_AQUA + "Toggle Powerups");
		powerup.setItemMeta(powerupMeta);
		ItemNBTUtil.setBoolean(powerup, NBTTag.TOGGLE_POWERUPS, true);

		player.getInventory().setItem(8, exit);
		givePrivacyItemStack(player);
		player.getInventory().setItem(6, powerup);
		player.getInventory().setItem(5, speedIncrease);
		player.getInventory().setItem(4, pause);
		player.getInventory().setItem(3, speedDecrease);
		player.getInventory().setItem(2, floor);
		player.getInventory().setItem(1, color);
		player.getInventory().setItem(0, spawn);
	}

	public static void givePrivacyItemStack(Player player) {
		ItemStack privacy = MetaDataUtil.getPlayerSkull(Skin.PRIVACY);
		ItemMeta privacyMeta = privacy.getItemMeta();
		privacyMeta.setDisplayName(ChatColor.AQUA + "Privacy Settings");
		privacy.setItemMeta(privacyMeta);
		ItemNBTUtil.setBoolean(privacy, NBTTag.PRIVACY_SETTINGS, true);

		player.getInventory().setItem(7, privacy);
	}

	public void removeSettingsItems(Player player) {
		for(int i = 0; i < 9; i++) {
			player.getInventory().setItem(i, new ItemStack(Material.AIR));
		}

		MusicManager.giveHeads(player);
		giveSettingsItem(player);

		player.getInventory().setItem(8, new ItemStack(Material.AIR));
		player.updateInventory();
	}


	private static ItemStack getSettingsItem() {
		ItemStack item = new ItemStack(Material.COMPARATOR);
		ItemMeta meta = item.getItemMeta();
		meta.setDisplayName(ChatColor.RED + "Practice Settings");
		item.setItemMeta(meta);

		ItemNBTUtil.setBoolean(item, NBTTag.PRACTICE_SETTINGS, true);
		return item;
	}

}
