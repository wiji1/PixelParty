package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.Group;
import dev.wiji.pixelparty.objects.PixelScoreboard;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.util.MetaDataUtil;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Team;

import java.text.Format;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class ScoreboardHandler implements Listener {

	public static PixelScoreboard preGame;
	public static PixelScoreboard inGame;
	public static PixelScoreboard postGame;

	public static GameManager game = PixelParty.gameManager;

	public ScoreboardHandler() {
		preGame = new PixelScoreboard();
		inGame = new PixelScoreboard();
		postGame = new PixelScoreboard();

		new BukkitRunnable() {
			GameManager.GameState previousState = game.gameState;
			@Override
			public void run() {
				for(int i = 0; i < getLobbyScoreboard().size(); i++) {
					preGame.add(getLobbyScoreboard().get(i), getLobbyScoreboard().size() - i);
				}
				preGame.update();

				for(int i = 0; i < getGameScoreboard().size(); i++) {
					inGame.add(getGameScoreboard().get(i), getGameScoreboard().size() - i);
				}
				inGame.update();

				for(int i = 0; i < getEndScoreboard().size(); i++) {
					postGame.add(getEndScoreboard().get(i), getEndScoreboard().size() - i);
				}
				postGame.update();

				if(previousState != game.gameState) {
					if (game.gameState == GameManager.GameState.ENDING) {
						postGame.reset();
						registerGroupTeams(postGame.getScoreboard());
					}

					PixelScoreboard scoreboard = getScoreboard(game.gameState);

					for(Player player : Bukkit.getOnlinePlayers()) {
						scoreboard.send(player);
						addPlayerToGroupTeams(player);
					}
				}

				previousState = game.gameState;
			}
		}.runTaskTimer(PixelParty.INSTANCE, 0, 5);

		registerGroupTeams(Bukkit.getScoreboardManager().getMainScoreboard());

		registerGroupTeams(preGame.getScoreboard());
		registerGroupTeams(inGame.getScoreboard());
		registerGroupTeams(postGame.getScoreboard());
	}

	private static void registerGroupTeams(org.bukkit.scoreboard.Scoreboard scoreboard) {
		for (Group group : Group.values()) {
			if (scoreboard.getTeam(group.name()) != null) continue;

			Team team = scoreboard.registerNewTeam(group.name());

			ChatColor bukkitColor = ChatColor.valueOf(group.getChatColor().name());

			team.setPrefix(bukkitColor.toString());
			team.setColor(bukkitColor);
		}
	}

	private static void addPlayerToGroupTeams(Player player) {
		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		Group group = pixelPlayer.getGroup();

		Team mainTeam = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(group.name());
		if (mainTeam != null) mainTeam.addPlayer(player);

		addToTeamIfExists(preGame.getScoreboard(), group.name(), player);
		addToTeamIfExists(inGame.getScoreboard(), group.name(), player);
		addToTeamIfExists(postGame.getScoreboard(), group.name(), player);
	}

	private static void addToTeamIfExists(org.bukkit.scoreboard.Scoreboard scoreboard, String teamName, Player player) {
		Team team = scoreboard.getTeam(teamName);
		if (team != null) team.addPlayer(player);
	}

	@EventHandler
	public void PlayerJoin(PlayerJoinEvent e) {
		Player player = e.getPlayer();

		addPlayerToGroupTeams(player);

		PixelScoreboard scoreboard = getScoreboard(game.gameState);
		scoreboard.send(player);
	}

	public List<String> getLobbyScoreboard() {
		GameManager game = PixelParty.gameManager;
		List<String> scoreboard = new ArrayList<>();
		scoreboard.add(getDate());
		scoreboard.add(" ");
		scoreboard.add("&fMode: " + Misc.color(PixelParty.serverType.displayName + (game.ranked ? " &cRanked" : "")));
		scoreboard.add("  ");
		scoreboard.add("&fPlayers: &a" + game.queueManager.queuedPlayers.size() + "/" + QueueManager.MAX_PLAYERS);
		scoreboard.add("   ");
		scoreboard.add(game.queueManager.timer == null ? "Waiting..." : "Starting in &a" + game.queueManager.seconds + "s");
		scoreboard.add("    ");
		scoreboard.add(getFooter());

		return scoreboard;
	}

	public List<String> getGameScoreboard() {
		List<String> scoreboard = new ArrayList<>();
		scoreboard.add(getDate());
		scoreboard.add(" ");
		scoreboard.add("&fPlayers: &e" + game.alivePlayers.size());
		scoreboard.add("  ");
		scoreboard.add("Round: &e" + game.round + "&7/" + GameManager.MAX_ROUNDS);

		String speed = game.speed % 1 == 0 ? String.valueOf((int) game.speed) : String.valueOf(game.speed);
		scoreboard.add("Round Speed: &e" + speed + "s");
		scoreboard.add("   ");
		scoreboard.add(getFooter());

		return scoreboard;
	}

	public List<String> getEndScoreboard() {
		List<String> scoreboard = new ArrayList<>();
		scoreboard.add(getDate());
		scoreboard.add(" ");
		scoreboard.add("Final Round: &e" + game.round + "&7/" + GameManager.MAX_ROUNDS);
		scoreboard.add(game.alivePlayers.size() == 1 ? "Winner:" : "Winners:");

		int winnerCount = Math.min(game.alivePlayers.size(), 8);
		for(int i = 0; i < winnerCount; i++) {
			scoreboard.add("  " + MetaDataUtil.getDisplayName(game.alivePlayers.get(i)));
		}

		// Pad with empty lines to maintain consistent scoreboard size
		// This prevents score positions from shifting and causing duplicate entries
		for(int i = winnerCount; i < 3; i++) scoreboard.add("   " + " ".repeat(i));

		scoreboard.add("    ");
		scoreboard.add(getFooter());

		return scoreboard;
	}

	public static void setupTeams() {
		org.bukkit.scoreboard.Scoreboard[] boards = {inGame.getScoreboard(), postGame.getScoreboard()};

		for(org.bukkit.scoreboard.Scoreboard board : boards) {
			Team alive = board.registerNewTeam("alive");
			for(UUID alivePlayer : PixelParty.gameManager.alivePlayers) {
				Player player = Bukkit.getPlayer(alivePlayer);
				if(player != null) alive.addEntry(player.getName());
			}

			alive.setCanSeeFriendlyInvisibles(true);

			Team dead = board.registerNewTeam("dead");
			dead.setCanSeeFriendlyInvisibles(true);
		}
	}

	public static void setToAliveTeam(Player player) {
		org.bukkit.scoreboard.Scoreboard[] boards = {inGame.getScoreboard(), postGame.getScoreboard()};

		for(org.bukkit.scoreboard.Scoreboard board : boards) {
			Team aliveTeam = board.getTeam("alive");
			if(aliveTeam != null) aliveTeam.addEntry(player.getName());
		}

		PlayerManager.updatePlayers();
	}

	public static void setToDeadTeam(Player player) {
		org.bukkit.scoreboard.Scoreboard[] boards = {inGame.getScoreboard(), postGame.getScoreboard()};

		for(org.bukkit.scoreboard.Scoreboard board : boards) {
			Team aliveTeam = board.getTeam("alive");
			if(aliveTeam != null) aliveTeam.removeEntry(player.getName());

			Team deadTeam = board.getTeam("dead");
			if(deadTeam != null) deadTeam.addEntry(player.getName());
		}

		PlayerManager.updatePlayers();
	}

	public PixelScoreboard getScoreboard(GameManager.GameState state) {
		return switch(state) {
			case LOBBY -> preGame;
			case INGAME -> inGame;
			case ENDING -> postGame;
		};
	}

	public String getDate() {
		Format f = new SimpleDateFormat("MM/dd/yy");
		String strDate = f.format(new Date());

		String[] serverNameSplit = PixelParty.INSTANCE.getServerName().split("-");

		return "&7" + strDate +  "  &8" + serverNameSplit[serverNameSplit.length - 1] + " ";
	}

	public String getFooter() {
		return "&emc.wiji.dev";
	}
}
