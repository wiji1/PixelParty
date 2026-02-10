package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.util.Misc;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ActionBarManager {
	public static List<ActionBar> actionBars = new ArrayList<>();
	private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.legacyAmpersand();


	public static void sendActionBarMessage(Player player, String message) {
		sendActionBarMessage(player, message, 0);
	}

	public static void sendActionBarMessage(Player player, String message, int priority) {
		if(hasHigherPriority(player, priority)) return;

		actionBars.add(new ActionBar(player.getUniqueId(), priority, message));
	}

	public static boolean hasHigherPriority(Player player, int priority) {
		for(ActionBar actionBar : actionBars) {
			if(actionBar.getOwner().equals(player.getUniqueId()) && actionBar.getPriority() > priority) return true;
		}

		return false;
	}

	public static void sendActionBarMessageRaw(Player player, String message) {
		Component component = LEGACY_SERIALIZER.deserialize(message);
		player.sendActionBar(component);
	}

	public static class ActionBar {

		private final UUID owner;
		private final int priority;
		private final String message;

		public ActionBar(UUID owner, int priority, String message) {
			this.owner = owner;
			this.priority = priority;
			this.message = message;

			send();

			//TODO: Not sure if this is needed
			new BukkitRunnable() {
				@Override
				public void run() {
					actionBars.remove(ActionBar.this);
				}
			}.runTaskLater(PixelParty.INSTANCE, 20 * 2);
		}

		public UUID getOwner() {
			return owner;
		}

		public int getPriority() {
			return priority;
		}

		public String getMessage() {
			return message;
		}

		public void send() {
			Player player = Misc.getPlayer(owner);
			if (player != null && player.isOnline()) sendActionBarMessageRaw(player, getMessage());
		}
	}
}
