package dev.wiji.pixelparty.controllers;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.sql.Constraint;
import dev.wiji.pixelparty.sql.SQLTable;
import dev.wiji.pixelparty.sql.TableManager;
import dev.wiji.pixelparty.sql.Value;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;

public class PlayerDataManager implements Listener {

	@EventHandler(priority = EventPriority.LOWEST)
	public void onPlayerJoin(PlayerJoinEvent event) {

		cachePlayer(event.getPlayer());
		PixelPlayer.getPixelPlayer(event.getPlayer());
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onLeave(PlayerQuitEvent event) {
		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(event.getPlayer());

		//TODO: Look into why this is commented
//		pixelPlayer.save();
		PixelPlayer.pixelPlayers.remove(pixelPlayer);
	}

	public void cachePlayer(Player player) {
		SQLTable table = TableManager.getTable("PlayerCache");
		if(table == null) throw new RuntimeException("SQL Table failed to register!");

		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);

		String texture = "";
		String signature = "";

		PlayerProfile profile = player.getPlayerProfile();
		Set<ProfileProperty> properties = profile.getProperties();

		for (ProfileProperty property : properties) {
			if (property.getName().equals("textures")) {
				texture = property.getValue();
				signature = property.getSignature() != null ? property.getSignature() : "";
				break;
			}
		}

		table.updateRow(new Constraint("uuid", player.getUniqueId().toString()),
				new Value("name", player.getName()),
				new Value("user_group", pixelPlayer.userGroup.toString()),
				new Value("skin_texture", texture),
				new Value("skin_signature", signature)
		);
	}
}
