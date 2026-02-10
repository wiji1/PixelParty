package dev.wiji.pixelparty.leaderboard;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.LeaderboardStatistic;
import dev.wiji.pixelparty.enums.LeaderboardType;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.events.MessageEvent;
import dev.wiji.pixelparty.events.PacketReceiveEvent;
import dev.wiji.pixelparty.holograms.TextLine;
import dev.wiji.pixelparty.inventory.LeaderboardGUI;
import dev.wiji.pixelparty.messaging.PluginMessage;
import dev.wiji.pixelparty.playerdata.LeaderboardPosition;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.redis.RedisStateManager;
import dev.wiji.pixelparty.sql.Field;
import dev.wiji.pixelparty.sql.SQLResult;
import dev.wiji.pixelparty.sql.SQLTable;
import dev.wiji.pixelparty.sql.TableManager;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class LeaderboardManager implements Listener {

	public static List<Leaderboard> leaderboards = new ArrayList<>();

	public static final Location LOBBY_LEADERBOARD = new Location(Bukkit.getWorld("lobby"), 0.5, 66.5, 25);
	public static final Location GAME_LEADERBOARD = new Location(Bukkit.getWorld("world"), -53, 2.5, 0.5);

	public static long weeklyResetTime = -1;
	public static long monthlyResetTime = -1;

	public static List<LeaderboardStorage> leaderboardStorages = new ArrayList<>();


	public LeaderboardManager() {
		fetchResetTimesFromRedis();

		new BukkitRunnable() {
			@Override
			public void run() {
				leaderboardStorages.clear();
				for(LeaderboardStatistic stat : LeaderboardStatistic.values()) {
					leaderboardStorages.add(new LeaderboardStorage(stat));
				}
			}
		}.runTaskTimerAsynchronously(PixelParty.INSTANCE, 0, 20 * 30);

		new BukkitRunnable() {
			@Override
			public void run() {
				fetchResetTimesFromRedis();
				updateLeaderboards();
			}
		}.runTaskTimer(PixelParty.INSTANCE, 20 * 60, 20 * 60);

		ServerType serverType = PixelParty.serverType;
		Location spawnLoc = serverType == ServerType.LOBBY ? LOBBY_LEADERBOARD : GAME_LEADERBOARD;
		LeaderboardType type = serverType == ServerType.LOBBY ? null : LeaderboardType.LIFETIME;

		LeaderboardStatistic stat;
		boolean isRanked = PixelParty.gameManager != null && PixelParty.gameManager.ranked;

		switch(serverType) {
			case LOBBY:
				stat = null;
				break;
			case NORMAL:
				stat = isRanked ? LeaderboardStatistic.NORMAL_ELO : LeaderboardStatistic.NORMAL_WINS;
				break;
			case HYPER:
				stat = isRanked ? LeaderboardStatistic.HYPER_ELO : LeaderboardStatistic.HYPER_WINS;
				break;
			default:
				stat = null;
				type = null;
		}

		registerLeaderboard(new Leaderboard(spawnLoc, stat, type));
	}


	public static void registerLeaderboard(Leaderboard leaderboard) {
		leaderboards.add(leaderboard);
	}

	public static void updateLeaderboards() {
		for(Leaderboard leaderboard : leaderboards) {
			leaderboard.hologram.updateHologram();
		}
	}

	public static String getResetString(LeaderboardType type) {
		if(type == LeaderboardType.LIFETIME) return Misc.color("&7Never Resets.");

		long time = type == LeaderboardType.WEEKLY ? weeklyResetTime : monthlyResetTime;
		if(time == -1) return Misc.color("&7Unknown");

		long timeUntil = time - System.currentTimeMillis();

		int days = (int) (timeUntil / 1000 / 60 / 60 / 24);
		int hours = (int) (timeUntil / 1000 / 60 / 60 % 24);
		int minutes = (int) (timeUntil / 1000 / 60 % 60);

		StringBuilder sb = new StringBuilder();
		sb.append("&7Resets in &e");
		if(days > 0) sb.append(days).append("d ");
		if(hours > 0) sb.append(hours).append("h ");
		if(minutes > 0) sb.append(minutes).append("m");

		return Misc.color(sb.toString());
	}

	private static void fetchResetTimesFromRedis() {
		try {
			RedisStateManager redis = RedisStateManager.getInstance();
			weeklyResetTime = redis.getNextWeeklyReset();
			monthlyResetTime = redis.getNextMonthlyReset();
		} catch(Exception e) {
			Bukkit.getLogger().warning("[LeaderboardManager] Failed to fetch reset times from Redis: " + e.getMessage());
		}
	}

	@EventHandler
	public void onPacketReceived(PacketReceiveEvent event) {
		if(!Objects.equals(event.getPacketType().name(), "USE_ENTITY")) return;

		try {
			PacketContainer packet = new PacketContainer(PacketType.Play.Client.USE_ENTITY, event.getPacket());
			int clickedEntityId = packet.getIntegers().read(0);

			for(Leaderboard leaderboard : leaderboards) {
				for(TextLine textLine : leaderboard.hologram.getTextLines()) {
					if(textLine.getEntityId() == clickedEntityId) {
						LeaderboardGUI gui = new LeaderboardGUI(event.getPlayer(), leaderboard);
						gui.open();
						return;
					}
				}
			}

		} catch(Exception e) {
			org.bukkit.Bukkit.getLogger().warning("[LeaderboardManager] Error reading USE_ENTITY packet: " + e.getMessage());
		}
	}

	@EventHandler
	public void onMessage(MessageEvent event) {

		PluginMessage message = event.getMessage();
		List<String> strings = message.getStrings();
		List<Long> longs = message.getLongs();

		if(strings.size() < 1) return;

		if(strings.get(0).equals("LEADERBOARD")) {
			LeaderboardType type = LeaderboardType.valueOf(strings.get(1));

			for(PixelPlayer pixelPlayer : PixelPlayer.pixelPlayers) {
				pixelPlayer.leaderboardData[type.ordinal()].clear();
			}

			if(type == LeaderboardType.WEEKLY) weeklyResetTime = longs.get(0);
			else monthlyResetTime = longs.get(0);

			updateLeaderboards();
		}
	}

	public static LeaderboardPosition[] getLeaderboardPositions(LeaderboardStatistic stat, LeaderboardType type) {
		for(LeaderboardStorage storage : leaderboardStorages) {
			if(storage.stat == stat) {
				return storage.positions[type.ordinal()];
			}
		}

		throw new RuntimeException("LeaderboardStatistic not found!");
	}

	private static LeaderboardPosition[] getInternalPositions(LeaderboardStatistic stat, LeaderboardType type) {
		SQLTable table = TableManager.getTable(type);

		if(table == null) throw new RuntimeException("SQL Table failed to register!");

		if(type != LeaderboardType.LIFETIME && stat.lifetimeOnly) return new LeaderboardPosition[10];

		LeaderboardPosition[] positions = new LeaderboardPosition[10];

		try (SQLResult result = table.getTop(10, new Field(stat.sqlName))) {
			ResultSet rs = result.getResultSet();
			int i = 0;
			while(rs.next()) {
				UUID uuid = UUID.fromString(rs.getString("uuid"));

				positions[i] = new LeaderboardPosition(uuid, stat, i + 1, rs.getInt(stat.sqlName));
				i++;
			}
		} catch(Exception e) {
			throw new RuntimeException(e);
		}

		return positions;
	}

	public static void setDefaultStatistic(LeaderboardStatistic statistic) {
		leaderboards.forEach(leaderboard -> leaderboard.defaultStatistic = statistic);
	}

	public static class LeaderboardStorage {
		public LeaderboardStatistic stat;
		public LeaderboardPosition[][] positions = new LeaderboardPosition[LeaderboardType.values().length][10];

		public LeaderboardStorage(LeaderboardStatistic stat) {
			this.stat = stat;

			for(LeaderboardType type : LeaderboardType.values()) {
				positions[type.ordinal()] = getInternalPositions(stat, type);
			}
		}
	}
}
