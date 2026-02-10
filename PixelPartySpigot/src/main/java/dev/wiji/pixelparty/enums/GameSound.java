package dev.wiji.pixelparty.enums;


import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public enum GameSound {

	MUSIC_TOGGLE(Sound.UI_BUTTON_CLICK, 0.5f, 1.0f),
	BROADCAST(Sound.BLOCK_NOTE_BLOCK_HAT, 1, 1),
	FLOOR_VANISH(Sound.ENTITY_BAT_TAKEOFF, 1, 1),
	COLOR_PLACE(Sound.ENTITY_CAT_AMBIENT, 1, 1),
	ACID_RAIN(Sound.BLOCK_FIRE_EXTINGUISH, 1, 1),
	PAINT_EGG(Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 1),
	COLOR_COW(Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.8f),
	CLICK(Sound.UI_BUTTON_CLICK, 1f, 1.0f),
	ITEM_PLACE(Sound.ENTITY_CHICKEN_EGG, 1, 0.8f),
	ITEM_BREAK(Sound.ENTITY_CHICKEN_EGG, 1, 1.2f),
	ERROR(Sound.ENTITY_ENDERMAN_TELEPORT, 1, 0.5f),
	SUCCESS(Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2),
	;

	private final Sound sound;
	private final float volume;
	private final float pitch;


	GameSound(Sound sound, float volume, float pitch) {
		this.sound = sound;
		this.volume = volume;
		this.pitch = pitch;
	}

	public void play(Location location) {
		location.getWorld().playSound(location, sound, volume, pitch);
	}

	public void play(Player player) {
		player.playSound(player.getLocation(), sound, volume, pitch);
	}

	public void playAll() {
		for(Player player : Bukkit.getOnlinePlayers()) {
			play(player);
		}
	}

	public Sound getSound() {
		return sound;
	}

	public float getVolume() {
		return volume;
	}

	public float getPitch() {
		return pitch;
	}
}
