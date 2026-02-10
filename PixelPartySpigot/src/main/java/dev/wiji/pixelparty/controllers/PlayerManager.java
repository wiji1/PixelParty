package dev.wiji.pixelparty.controllers;

import com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent;
import dev.wiji.pixelparty.util.ItemNBTUtil;
import dev.kyriji.bigminecraftapi.enums.InstanceState;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.bmc.BMCClient;
import dev.wiji.pixelparty.enums.*;
import dev.wiji.pixelparty.objects.PowerUp;
import dev.wiji.pixelparty.objects.PracticeProfile;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.util.MetaDataUtil;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.UUID;

public class PlayerManager implements Listener {
	public static final int DEATH_HEIGHT = -80;

	@EventHandler
	public void onMove(PlayerMoveEvent event) {
		Player player = event.getPlayer();
		GameManager game = PixelParty.gameManager;

		if(player.getLocation().getY() <= DEATH_HEIGHT) {
			if(PixelParty.serverType == ServerType.PRACTICE) {
				PracticeProfile profile = PixelParty.gameManager.practiceProfile;
				player.teleport(profile.getSpawnLocation(player));
				return;
			}

			if(game.alivePlayers.contains(player.getUniqueId())) {
				if(game.gameState == GameManager.GameState.ENDING) {
					game.spawnPlayer(player);
					return;
				}
				
				for(UUID aliveUUID : game.alivePlayers) {
					Player alivePlayer = Bukkit.getPlayer(aliveUUID);
					if (alivePlayer == null) continue;

					if(alivePlayer.getLocation().getY() > 0) {
						killPlayer(player, DeathCause.FALL);
						if(game.alivePlayers.size() == 1) game.endGame();
						return;
					}
				}

				game.endGame();
			} else player.teleport(QueueManager.SPAWN_LOCATION);
		}

	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		GameManager game = PixelParty.gameManager;

		if(PixelParty.serverType == ServerType.PRACTICE) {
			if(Bukkit.getOnlinePlayers().size() == 1) {
				String instanceId = PixelParty.INSTANCE.getInstanceId();

				RedisStateManager.getInstance().setPracticeOwner(instanceId, null);
				RedisStateManager.getInstance().clearPracticeSettings(instanceId);

				BMCClient.getInstance().setInstanceState(InstanceState.STOPPING);
				Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, Bukkit::shutdown, 20 * 5);
				return;
			}

			if(event.getPlayer() == PixelParty.owner) {
				for(Player player : Bukkit.getOnlinePlayers()) {
					if (player == PixelParty.owner) continue;
					PixelParty.owner = player;

					String instanceId = PixelParty.INSTANCE.getInstanceId();
					RedisStateManager.getInstance().setPracticeOwner(instanceId, player.getUniqueId());

					player.sendMessage(Misc.color("&eYou are now the owner of this practice server!"));
					break;
				}
			}

			return;
		}

		if(game.gameState != GameManager.GameState.INGAME) return;

		if(game.alivePlayers.contains(event.getPlayer().getUniqueId())) killPlayer(event.getPlayer(), DeathCause.FORFEIT);
		if(game.alivePlayers.size() <= 1) game.endGame();
	}


	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		if (PixelParty.serverType == ServerType.PRACTICE) ArmorStandVisibilityManager.onPlayerJoin(event.getPlayer());
	}

	@EventHandler
	public void onArmorStandInteract(PlayerArmorStandManipulateEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onWeatherChange(WeatherChangeEvent event){
		event.setCancelled(event.toWeatherState());
	}

	@EventHandler
	public void onHungerLoss(FoodLevelChangeEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onDamage(EntityDamageEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onDamage(EntityDamageByEntityEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onAchievement(PlayerAdvancementCriterionGrantEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onBreak(BlockBreakEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onPlace(BlockPlaceEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onClick(PlayerInteractEvent event) {
		if(event.getClickedBlock() == null) return;
		GameManager game = PixelParty.gameManager;
		if(!game.alivePlayers.contains(event.getPlayer().getUniqueId())) return;

		for(PowerUp.PowerUpPickup powerUp : PixelParty.gameManager.powerUps) {
			if(powerUp.location.equals(event.getClickedBlock().getLocation())) {

				event.setCancelled(true);

				if(PracticeManager.isInSettings(event.getPlayer())) {
					event.getPlayer().sendMessage(Misc.color("&cYou cannot collect Powerups while in settings mode!"));
					return;
				}

				powerUp.onInteract(event.getPlayer());

				//TODO: Play powerup sound and do particles

				CooldownManager.addCooldown(event.getPlayer(), CooldownType.POWER_UP_COLLECT, 2 * 20);
				CooldownManager.addCooldown(event.getPlayer(), CooldownType.ITEM_USE, 5);
				return;
			}
		}

		if(event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

		ItemStack held = event.getPlayer().getInventory().getItemInMainHand();
		if(!ItemNBTUtil.hasTag(held, NBTTag.COLOR_BLOCK)) return;

		Block block = event.getClickedBlock();
		if(held.getType() == block.getType()) GameSound.COLOR_PLACE.play(event.getPlayer());

		event.getPlayer().updateInventory();
	}

	@EventHandler
	public void onInventoryInteract(InventoryClickEvent event) {
		int[] lockedSlots = {3, 4, 5, 8, 39, 38, 37, 36};

		Player player = (Player) event.getWhoClicked();
		if(PracticeManager.isInSettings(player) && event.getSlot() <= 8) {
			event.setCancelled(true);
		}

		for(int slot : lockedSlots) {
			if(slot == event.getSlot()) {
				event.setCancelled(true);
				break;
			}
		}

		player.updateInventory();
	}

	@EventHandler
	public void onDrop(PlayerDropItemEvent event) {
		event.setCancelled(true);
	}

	public void killPlayer(Player player, DeathCause cause) {
		player.getWorld().strikeLightningEffect(player.getLocation());
		player.teleport(QueueManager.SPAWN_LOCATION);

		GameManager manager = PixelParty.gameManager;
		manager.placementMap.put(player.getUniqueId(), manager.alivePlayers.size());
		manager.alivePlayers.remove(player.getUniqueId());

		player.getInventory().clear();
		ScoreboardHandler.setToDeadTeam(player);
		SpectatorManager.setSpectator(player);

		Misc.broadcast("&4\u2716 " + MetaDataUtil.getDisplayName(player) + " &7" + cause.getMessage() + "!");
	}

	public static void updatePlayers() {
		for(Player player : Bukkit.getOnlinePlayers()) {
			//TODO: This is gross

			// Force a metadata update by hiding/showing the player to themselves
			// This will trigger PacketManager's metadata interceptor
			for(Player other : Bukkit.getOnlinePlayers()) {
				if(player != other) {
					other.hidePlayer(PixelParty.INSTANCE, player);
					Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, () -> other.showPlayer(PixelParty.INSTANCE, player), 1L);
				}
			}
		}
	}

	public static void giveBoots(Player player) {
		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		Group group = pixelPlayer.getGroup();

		ItemStack boots = new ItemStack(Material.LEATHER_BOOTS);
		LeatherArmorMeta meta = (LeatherArmorMeta) boots.getItemMeta();
		meta.setColor(group.getColor());
		boots.setItemMeta(meta);
		player.getInventory().setBoots(boots);
	}

	static int spawned = 0;
	public static Location getSpawnLocation() {
		Location spawn = new Location(Bukkit.getWorld("world"), 0, 1, 0);
		if(spawned % 2 == 0) {
			spawn.add(27.5, 0, 0);
			spawn.setYaw(90);
		} else {
			spawn.add(-27.5, 0, 0);
			spawn.setYaw(-90);
		}

		spawn.add(0, 0, 22.5 * (spawned % 2 == 0 ? 1 : -1));
		spawned++;

		return spawn;
	}


}
