package dev.wiji.pixelparty.controllers;

import com.xxmicloxx.NoteBlockAPI.model.RepeatMode;
import com.xxmicloxx.NoteBlockAPI.model.Song;
import com.xxmicloxx.NoteBlockAPI.songplayer.RadioSongPlayer;
import com.xxmicloxx.NoteBlockAPI.utils.NBSDecoder;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.GameSound;
import dev.wiji.pixelparty.enums.Skin;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.util.MetaDataUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MusicManager implements Listener {
	private final Map<UUID, RadioSongPlayer> playerMusicPlayers = new ConcurrentHashMap<>();
	private Song currentSong;
	private boolean initialized = false;
	private boolean musicActive = false;
	private short currentTick = 0;

	public double volumeModifier = 0;

	public void initialize() {
		if (initialized) return;

		File musicFolder = new File(PixelParty.INSTANCE.getDataFolder(), "music");
		if (!musicFolder.exists()) {
			musicFolder.mkdirs();
			return;
		}

		File[] nbsFiles = musicFolder.listFiles((dir, name) -> name.endsWith(".nbs"));
		if (nbsFiles == null || nbsFiles.length == 0) return;

		File songFile = nbsFiles[0];
		currentSong = NBSDecoder.parse(songFile);

		initialized = true;
	}

	public void playMusic() {
		initialize();

		if (currentSong == null || musicActive) return;

		musicActive = true;
		currentTick = 0;

		for (Player player : Bukkit.getOnlinePlayers()) addPlayer(player);
		startSyncTask();

		startVolumeChange(false);
	}

	private void startSyncTask() {
		new BukkitRunnable() {
			@Override
			public void run() {
				if (!musicActive || playerMusicPlayers.isEmpty()) {
					cancel();
					return;
				}

				for (RadioSongPlayer rsp : playerMusicPlayers.values()) {
					if (rsp.isPlaying()) {
						currentTick = rsp.getTick();
						break;
					}
				}
			}
		}.runTaskTimer(PixelParty.INSTANCE, 20, 20);
	}

	public void addPlayer(Player player) {
		if (!musicActive || currentSong == null) return;

		UUID uuid = player.getUniqueId();
		if (playerMusicPlayers.containsKey(uuid)) return;

		RadioSongPlayer rsp = new RadioSongPlayer(currentSong);
		rsp.setAutoDestroy(false);
		rsp.setRepeatMode(RepeatMode.ONE);
		rsp.addPlayer(player);

		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		if (pixelPlayer.pausedMusic) rsp.setVolume((byte) 0);
		else rsp.setVolume(pixelPlayer.volume.byteValue());

		if (currentTick > 0) rsp.setTick(currentTick);

		rsp.setPlaying(true);
		playerMusicPlayers.put(uuid, rsp);
	}

	public void removePlayer(Player player) {
		UUID uuid = player.getUniqueId();
		RadioSongPlayer rsp = playerMusicPlayers.remove(uuid);
		if (rsp != null) {
			rsp.setPlaying(false);
			rsp.destroy();
		}
	}

	public void pauseMusic() {
		for (RadioSongPlayer rsp : playerMusicPlayers.values()) {
			if (rsp.isPlaying()) rsp.setPlaying(false);
		}
	}

	public void resumeMusic() {
		for (RadioSongPlayer rsp : playerMusicPlayers.values()) {
			if (!rsp.isPlaying()) rsp.setPlaying(true);
		}
	}

	public void stopMusic() {
		musicActive = false;
		for (RadioSongPlayer rsp : playerMusicPlayers.values()) {
			rsp.setPlaying(false);
			rsp.destroy();
		}
		playerMusicPlayers.clear();
		currentTick = 0;
	}

	public boolean isPlaying() {
		return musicActive && !playerMusicPlayers.isEmpty();
	}

	public void startVolumeChange(boolean decrease) {
		double seconds = 6;

		new BukkitRunnable() {
			int i = 0;
			final int modifier = decrease ? -1 : 1;

			@Override
			public void run() {
				volumeModifier = Math.min(1, volumeModifier + (modifier * (1 / (seconds * 20))));
				if(i++ >= seconds * 20) cancel();
			}
		}.runTaskTimer(PixelParty.INSTANCE, 0, 1);
	}

	public static void giveHeads(Player player) {

		List<ItemStack> heads = new ArrayList<>();
		Skin[] headSkins = {Skin.MINUS, Skin.PAUSE, Skin.PLUS};
		String[] names = {"&bLower Volume", "&bToggle Music", "&bRaise Volume"};

		for(int i = 0; i < headSkins.length ; i++) {
			Skin skin = headSkins[i];
			ItemStack head = MetaDataUtil.getPlayerSkull(skin);

			ItemMeta meta = head.getItemMeta();
			meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', names[i]));
			head.setItemMeta(meta);

			heads.add(head);
		}

		for(int i = 3; i < 6; i++) {
			player.getInventory().setItem(i, heads.get(i - 3));
		}
	}

	public void increaseVolume(PixelPlayer player) {
		player.volume = Math.min(100, player.volume + 5);
		updatePlayerVolume(player);
	}

	public void decreaseVolume(PixelPlayer player) {
		player.volume = Math.max(5, player.volume - 5);
		updatePlayerVolume(player);
	}

	private void updatePlayerVolume(PixelPlayer player) {
		RadioSongPlayer rsp = playerMusicPlayers.get(player.uuid);
		if (rsp != null) rsp.setVolume(player.volume.byteValue());
	}

	public void toggleMute(PixelPlayer player) {
		player.pausedMusic = !player.pausedMusic;

		RadioSongPlayer rsp = playerMusicPlayers.get(player.uuid);
		if (rsp != null) {
			if (player.pausedMusic) rsp.setVolume((byte) 0);
			else rsp.setVolume(player.volume.byteValue());
		}
	}

	@EventHandler
	public void onClick(PlayerInteractEvent event) {
		if(PixelParty.gameManager.gameState != GameManager.GameState.INGAME) return;
		if(event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
		if(PracticeManager.isInSettings(event.getPlayer())) return;
		//TODO: Replace this with NBT tags on the heads

		Player player = event.getPlayer();
		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);

		int slot = player.getInventory().getHeldItemSlot();

		switch(slot) {
			case 3:
				decreaseVolume(pixelPlayer);
				ActionBarManager.sendActionBarMessage(player, "&e" + pixelPlayer.volume + "%", 1);
				GameSound.MUSIC_TOGGLE.play(player);
				break;
			case 4:
				toggleMute(pixelPlayer);
				ActionBarManager.sendActionBarMessage(player, "&e" + (pixelPlayer.pausedMusic ? "Paused" : "Resumed"), 1);
				GameSound.MUSIC_TOGGLE.play(player);
				break;
			case 5:
				increaseVolume(pixelPlayer);
				ActionBarManager.sendActionBarMessage(player, "&e" + pixelPlayer.volume + "%", 1);
				GameSound.MUSIC_TOGGLE.play(player);
				break;
		}
	}
}
