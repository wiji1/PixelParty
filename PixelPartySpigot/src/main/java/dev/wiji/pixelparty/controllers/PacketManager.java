package dev.wiji.pixelparty.controllers;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.events.PacketSendEvent;
import dev.wiji.pixelparty.util.Misc;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PacketManager implements Listener {

	@EventHandler
	public void onMetadataPacketSent(PacketSendEvent event) {
		if (!event.getPacketType().equals(PacketType.Play.Server.ENTITY_METADATA)) return;
		if (PixelParty.serverType == ServerType.LOBBY) return;
		if (PixelParty.gameManager == null) return;

		GameManager.GameState gameState = PixelParty.gameManager.gameState;
		if (gameState == GameManager.GameState.LOBBY) return;

		try {
			PacketContainer packet = new PacketContainer(PacketType.Play.Server.ENTITY_METADATA, event.getPacket());
			int entityId = packet.getIntegers().read(0);

			Entity entity = getEntity(entityId);
			if (!(entity instanceof Player)) return;
			boolean isVisible = isIsVisible(event, entity, gameState);

			List<WrappedDataValue> dataValues = packet.getDataValueCollectionModifier().read(0);
			List<WrappedDataValue> newDataValues = new ArrayList<>();

			for (WrappedDataValue dataValue : dataValues) {
				if (dataValue.getIndex() == 0) {
					byte flags = (byte) dataValue.getValue();
					byte newFlags = isVisible ? (byte) (flags & ~0x20) : (byte) 0x20;

					newDataValues.add(new WrappedDataValue(0,
							WrappedDataWatcher.Registry.get((Type) Byte.class), newFlags));

				} else newDataValues.add(dataValue);
			}

			packet.getDataValueCollectionModifier().write(0, newDataValues);
		} catch (Exception e) {
			Bukkit.getLogger().warning("[PixelParty] Unexpected error in metadata packet handling: " + e.getMessage());
		}
	}

	private static boolean isIsVisible(PacketSendEvent event, Entity entity, GameManager.GameState gameState) {
		Player targetPlayer = (Player) entity;

		boolean receiverIsAlive = PixelParty.gameManager.alivePlayers.contains(event.getPlayer().getUniqueId());
		boolean targetIsAlive = PixelParty.gameManager.alivePlayers.contains(targetPlayer.getUniqueId());

		// Determine visibility
		boolean isVisible = (!receiverIsAlive && targetIsAlive || PixelParty.serverType == ServerType.LOBBY);
		if (entity.getEntityId() == event.getPlayer().getEntityId() &&
			gameState == GameManager.GameState.INGAME && targetIsAlive) {
			isVisible = true;
		}
		return isVisible;
	}


	private Entity getEntity(int entityId) {
		for (Entity entity : Objects.requireNonNull(Bukkit.getWorld("world")).getEntities()) {
			if (entity.getEntityId() == entityId) return entity;
		}
		return null;
	}

	public static void sendTabHeaders(Player player) {
		Component header = Component.text(Misc.color("&e&lPIXEL PARTY"));
		Component footer = Component.text(Misc.color("&epixelparty.wiji.dev"));

		PixelParty.adventure.player(player).sendPlayerListHeaderAndFooter(header, footer);
	}
}
