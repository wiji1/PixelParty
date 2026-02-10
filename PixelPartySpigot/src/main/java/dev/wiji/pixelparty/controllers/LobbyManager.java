package dev.wiji.pixelparty.controllers;

import com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent;
import dev.kyriji.bigminecraftapi.objects.MinecraftInstance;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.bmc.BMCClient;
import dev.wiji.pixelparty.enums.Group;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.enums.Skin;
import dev.wiji.pixelparty.inventory.RankedGUI;
import dev.wiji.pixelparty.inventory.ServerSelectorGUI;
import dev.wiji.pixelparty.inventory.SettingsGUI;
import dev.wiji.pixelparty.objects.SpawnNPC;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.util.Misc;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEnterEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Team;

import java.util.*;

public class LobbyManager implements Listener {

	public static final Location SPAWN_LOCATION = new Location(Bukkit.getWorld("lobby"), 0.5, 70, 0.5);

	public static List<SpawnNPC> lobbyNPCs = new ArrayList<>();
	public static Map<String, Integer> playerCounts = new HashMap<>();

	public LobbyManager() {
		startPlayerCountUpdater();

		//TODO: This doesn't properly set tab name color
		for(Group group : Group.values()) {
			Team playerList = Bukkit.getScoreboardManager().getMainScoreboard().registerNewTeam(group.name());
			playerList.setPrefix(group.getChatColor().toString());
		}

		// Spawn NPCs after a short delay to ensure world is loaded
		Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, this::spawnLobbyNPCs, 20);
	}

	private void spawnLobbyNPCs() {
		World lobbyWorld = Bukkit.getWorld("lobby");
		if (lobbyWorld == null) return;

		for (Mannequin m : lobbyWorld.getEntitiesByClass(Mannequin.class)) m.remove();

		SpawnNPC normalNPC = new SpawnNPC(Misc.color("&e&lNORMAL"), Skin.NORMAL) {
			@Override
			public Location getLocation() {
				return new Location(lobbyWorld, 5.5, 69, 10.5, 153, 0);
			}

			@Override
			public void onRightClick(Player player) {
				queuePlayer(player, ServerType.NORMAL);
			}

			@Override
			public int getPlayerCount() {
				return playerCounts.get(ServerType.NORMAL.getDeploymentName().toLowerCase());
			}
		};
		normalNPC.spawn();
		lobbyNPCs.add(normalNPC);

		SpawnNPC practiceNPC = new SpawnNPC(Misc.color("&b&lPRACTICE"), Skin.PRACTICE) {
			@Override
			public Location getLocation() {
				return new Location(lobbyWorld, -4.5, 69, 10.5, -153, 0);
			}

			@Override
			public void onRightClick(Player player) {
				openPracticeSelector(player);
			}

			@Override
			public int getPlayerCount() {
				return playerCounts.get(ServerType.PRACTICE.getDeploymentName().toLowerCase());
			}
		};
		practiceNPC.spawn();
		lobbyNPCs.add(practiceNPC);

		SpawnNPC settingsNPC = new SpawnNPC(Misc.color("&a&lSETTINGS"), Skin.SETTINGS) {
			@Override
			public Location getLocation() {
				return new Location(lobbyWorld, 7.5, 69, -6.5, 45, 0);
			}

			@Override
			public void onRightClick(Player player) {
				SettingsGUI gui = new SettingsGUI(player);
				gui.open();
			}
		};
		settingsNPC.spawn();
		lobbyNPCs.add(settingsNPC);

		SpawnNPC rankedNPC = new SpawnNPC(Misc.color("&c&lRANKED"), Skin.NORMAL) {
			@Override
			public Location getLocation() {
				return new Location(lobbyWorld, -7.5, 69, 8.5, -135, 0);
			}

			@Override
			public void onRightClick(Player player) {
				RankedGUI gui = new RankedGUI(player);
				gui.open();
			}

			@Override
			public int getPlayerCount() {
				int normalCount = playerCounts.getOrDefault(ServerType.RANKED_NORMAL.getDeploymentName().toLowerCase(), 0);
				int hyperCount = playerCounts.getOrDefault(ServerType.RANKED_HYPER.getDeploymentName().toLowerCase(), 0);

				return normalCount + hyperCount;
			}
		};
		rankedNPC.spawn();
		lobbyNPCs.add(rankedNPC);

		SpawnNPC tournamentNPC = new SpawnNPC(Misc.color("&6&lTOURNAMENTS"), Skin.TOURNAMENT) {
			@Override
			public Location getLocation() {
				return new Location(lobbyWorld, -6.5, 69, -6.5, -45, 0);
			}

			@Override
			public void onRightClick(Player player) {
				player.sendMessage(Misc.color("&cTournaments are coming soon!"));
			}
		};
		tournamentNPC.spawn();
		lobbyNPCs.add(tournamentNPC);
	}

	public static void queuePlayer(Player player, ServerType serverType) {
		UUID uuid = player.getUniqueId();

		if(RedisStateManager.getInstance().isOnQueueCooldown(uuid)) {
			player.sendMessage(Misc.color("&cPlease wait before queuing again!"));
			return;
		}

		RedisStateManager.getInstance().setQueueCooldown(uuid);

		ServerType[] queueableServerTypes = {ServerType.NORMAL, ServerType.HYPER, ServerType.PRACTICE};
		if (!Arrays.stream(queueableServerTypes).toList().contains(serverType)) {
			player.sendMessage(Misc.color("&cInvalid server type!"));
			return;
		}

		BMCClient.getInstance().queuePlayer(uuid, serverType.getDeploymentName());
		player.sendMessage(Misc.color("&aQueuing for " + serverType.name() + " mode..."));
	}

	public static void openPracticeSelector(Player player) {
		Bukkit.getScheduler().runTaskAsynchronously(PixelParty.INSTANCE, () -> {
			try {
				List<MinecraftInstance> instances = BMCClient.getInstance().getInstances("practice");
				Map<String, UUID> owners = RedisStateManager.getInstance().getAllPracticeOwners();

				Bukkit.getScheduler().runTask(PixelParty.INSTANCE, () -> {
					ServerSelectorGUI gui = new ServerSelectorGUI(player, instances, owners);
					gui.open();
				});
			} catch (Exception e) {
				Bukkit.getLogger().warning("[LobbyManager] Failed to load practice data: " + e.getMessage());
				Bukkit.getScheduler().runTask(PixelParty.INSTANCE, () -> player.sendMessage(Misc.color("&cFailed to load practice servers. Please try again!")));
			}
		});
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		PacketManager.sendTabHeaders(player);

		if(SPAWN_LOCATION.getWorld() != null) player.teleport(SPAWN_LOCATION);

		event.joinMessage(Component.empty());

		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		Group group = pixelPlayer.getGroup();

		Team playerList = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(group.name());
		if (playerList == null) return;

		playerList.addPlayer(player);
	}

	private void startPlayerCountUpdater() {
		new BukkitRunnable() {
			@Override
			public void run() {
				Map<String, Integer> counts = BMCClient.getInstance().getPlayerCounts();
				playerCounts.putAll(counts);
			}
		}.runTaskTimerAsynchronously(PixelParty.INSTANCE, 0, 20 * 10);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		event.setQuitMessage(null);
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
		event.setCancelled(true);
	}

	@EventHandler
	public void onInventoryInteract(InventoryClickEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onDrop(PlayerDropItemEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onMove(PlayerMoveEvent event) {
		if(event.getTo().getY() < 0) {
			event.getPlayer().teleport(SPAWN_LOCATION);
			return;
		}

		if(event.getTo().getWorld() == SPAWN_LOCATION.getWorld()) return;

		if(event.getTo().distance(SPAWN_LOCATION) > 150) {
			event.getPlayer().teleport(SPAWN_LOCATION);
		}
	}

	@EventHandler
	public void onPortalEnter(EntityPortalEnterEvent event) {
		if(!(event.getEntity() instanceof Player player)) return;

		queuePlayer(player, ServerType.NORMAL);
	}

	@EventHandler
	public void onPortal(PlayerPortalEvent event) {
		event.setCancelled(true);
	}

	@EventHandler
	public void onNPCClick(PlayerInteractEntityEvent event) {
		if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
		if (!(event.getRightClicked() instanceof Mannequin mannequin)) return;

		SpawnNPC npc = SpawnNPC.getNPC(mannequin.getUniqueId());

		if (npc != null) {
			event.setCancelled(true);
			npc.onClick(event.getPlayer());
		}
	}

}
