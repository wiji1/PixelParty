package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.util.MetaDataUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

public class TitleManager {

	private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.legacyAmpersand();

	public static void displayEndTitle() {
		List<UUID> alivePlayers = PixelParty.gameManager.alivePlayers;

		String title;
		String subtitle;

		if(alivePlayers.size() == 1) {
			title = MetaDataUtil.getDisplayName(alivePlayers.getFirst());
			subtitle = "&7is the winner of this game!";
		} else if(alivePlayers.size() == 2) {
			title = MetaDataUtil.getDisplayName(alivePlayers.get(0)) + " &f& " +
					MetaDataUtil.getDisplayName(alivePlayers.get(1));
			subtitle = "&7are the winners of this game!";
		} else {
			title = "&aIT'S A TIE";
			subtitle = "&e" + alivePlayers.size() + " &7players won this game!";
		}

		Component titleComponent = LEGACY_SERIALIZER.deserialize(title);
		Component subtitleComponent = LEGACY_SERIALIZER.deserialize(subtitle);

		Title titleObject = Title.title(titleComponent, subtitleComponent,
			Title.Times.times(
				Duration.ofMillis(5 * 50L),
				Duration.ofMillis(10 * 20 * 50L),
				Duration.ofMillis(5 * 50L)
			)
		);

		for(Player player : Bukkit.getOnlinePlayers()) {
			player.showTitle(titleObject);
		}
	}

	public static void clearTitle(Player player) {
		player.clearTitle();
	}
}
