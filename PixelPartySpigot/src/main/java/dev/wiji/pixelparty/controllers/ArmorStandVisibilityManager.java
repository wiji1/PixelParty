package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import org.bukkit.Bukkit;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

import java.util.*;

public class ArmorStandVisibilityManager {
	private static final Map<UUID, ArmorStand> spawnMarkersByOwner = new HashMap<>();
	private static final Set<ArmorStand> colorMarkers = new HashSet<>();
	private static final Map<Integer, MarkerType> markerTypes = new HashMap<>();

	enum MarkerType {
		SPAWN_MARKER,
		COLOR_MARKER
	}

	public static void registerSpawnMarker(UUID ownerUUID, ArmorStand stand) {
		if (stand == null || ownerUUID == null) return;

		spawnMarkersByOwner.put(ownerUUID, stand);
		markerTypes.put(stand.getEntityId(), MarkerType.SPAWN_MARKER);

		updateVisibilityForAllPlayers(stand);
	}

	public static void registerColorMarker(ArmorStand stand) {
		if (stand == null) return;

		colorMarkers.add(stand);
		markerTypes.put(stand.getEntityId(), MarkerType.COLOR_MARKER);

		updateVisibilityForAllPlayers(stand);
	}

	public static void unregisterArmorStand(ArmorStand stand) {
		if (stand == null) return;

		int entityId = stand.getEntityId();
		markerTypes.remove(entityId);

		colorMarkers.remove(stand);
		spawnMarkersByOwner.values().removeIf(s -> s != null && s.getEntityId() == entityId);
	}

	public static boolean isMarker(int entityId) {
		return markerTypes.containsKey(entityId);
	}

	public static boolean shouldBeVisible(Player viewer, ArmorStand stand) {
		if (viewer == null || stand == null) return false;

		MarkerType type = markerTypes.get(stand.getEntityId());
		if (type == null) return true;

		if (!PracticeManager.isInSettings(viewer)) return false;

		if (type == MarkerType.SPAWN_MARKER) {
			UUID ownerUUID = getSpawnMarkerOwner(stand);
			return ownerUUID != null && ownerUUID.equals(viewer.getUniqueId());
		} else return type == MarkerType.COLOR_MARKER;
	}

	private static UUID getSpawnMarkerOwner(ArmorStand stand) {
		if (stand == null) return null;

		for (Map.Entry<UUID, ArmorStand> entry : spawnMarkersByOwner.entrySet()) {
			if (entry.getValue() != null && entry.getValue().getEntityId() == stand.getEntityId()) return entry.getKey();
		}

		return null;
	}

	public static void showMarkersForPlayer(Player player) {
		if (player == null || !player.isOnline()) return;

		ArmorStand ownSpawnMarker = spawnMarkersByOwner.get(player.getUniqueId());
		if (ownSpawnMarker != null && ownSpawnMarker.isValid()) sendVisibilityPacket(player, ownSpawnMarker, true);

		for (ArmorStand colorMarker : colorMarkers) {
			if (colorMarker != null && colorMarker.isValid()) sendVisibilityPacket(player, colorMarker, true);
		}
	}


	public static void hideMarkersForPlayer(Player player) {
		if (player == null || !player.isOnline()) return;

		for (ArmorStand spawnMarker : spawnMarkersByOwner.values()) {
			if (spawnMarker != null && spawnMarker.isValid()) sendVisibilityPacket(player, spawnMarker, false);
		}

		for (ArmorStand colorMarker : colorMarkers) {
			if (colorMarker != null && colorMarker.isValid()) sendVisibilityPacket(player, colorMarker, false);
		}
	}

	private static void updateVisibilityForAllPlayers(ArmorStand stand) {
		if (stand == null || !stand.isValid()) return;

		// Delay by 1 tick to ensure spawn packet is sent before hide packet
		Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, () -> {
			if (!stand.isValid()) return;

			for (Player player : Bukkit.getOnlinePlayers()) {
				boolean visible = shouldBeVisible(player, stand);
				sendVisibilityPacket(player, stand, visible);
			}
		}, 1L);
	}

	private static void sendVisibilityPacket(Player player, ArmorStand stand, boolean visible) {
		if (player == null || !player.isOnline()) return;
		if (stand == null || !stand.isValid()) return;

		if (visible) player.showEntity(PixelParty.INSTANCE, stand);
		else player.hideEntity(PixelParty.INSTANCE, stand);
	}

	public static void onPlayerJoin(Player player) {
		if (player == null) return;

		// Schedule for next tick to ensure player is fully loaded
		Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, () -> {
			if (!player.isOnline()) return;

			if (PracticeManager.isInSettings(player)) showMarkersForPlayer(player);
			else hideMarkersForPlayer(player);
		}, 1L);
	}

	public static void cleanup() {
		spawnMarkersByOwner.clear();
		colorMarkers.clear();
		markerTypes.clear();
	}
}
