package dev.wiji.pixelparty.controllers;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.BlockPosition;
import com.comphenix.protocol.wrappers.WrappedBlockData;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import com.comphenix.protocol.wrappers.WrappedWatchableObject;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.events.PacketReceiveEvent;
import dev.wiji.pixelparty.events.PacketSendEvent;
import dev.wiji.pixelparty.playerdata.PixelPlayer;
import dev.wiji.pixelparty.util.BlockDataUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class PacketInjector {
	private static ProtocolManager protocolManager;
	private static PacketAdapter sendAdapter;
	private static PacketAdapter receiveAdapter;
	private static PacketAdapter blockChangeAdapter;
	private static PacketAdapter armorStandVisibilityAdapter;

	private static final Map<Material, Material> TERRACOTTA_TO_WOOL = new HashMap<>();
	private static final Map<Material, Material> WOOL_TO_TERRACOTTA = new HashMap<>();

	static {
		TERRACOTTA_TO_WOOL.put(Material.WHITE_TERRACOTTA, Material.WHITE_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.ORANGE_TERRACOTTA, Material.ORANGE_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.MAGENTA_TERRACOTTA, Material.MAGENTA_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.LIGHT_BLUE_TERRACOTTA, Material.LIGHT_BLUE_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.YELLOW_TERRACOTTA, Material.YELLOW_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.LIME_TERRACOTTA, Material.LIME_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.PINK_TERRACOTTA, Material.PINK_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.GRAY_TERRACOTTA, Material.GRAY_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.LIGHT_GRAY_TERRACOTTA, Material.LIGHT_GRAY_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.CYAN_TERRACOTTA, Material.CYAN_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.PURPLE_TERRACOTTA, Material.PURPLE_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.BLUE_TERRACOTTA, Material.BLUE_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.BROWN_TERRACOTTA, Material.BROWN_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.GREEN_TERRACOTTA, Material.GREEN_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.RED_TERRACOTTA, Material.RED_WOOL);
		TERRACOTTA_TO_WOOL.put(Material.BLACK_TERRACOTTA, Material.BLACK_WOOL);

		for (Map.Entry<Material, Material> entry : TERRACOTTA_TO_WOOL.entrySet()) {
			WOOL_TO_TERRACOTTA.put(entry.getValue(), entry.getKey());
		}
	}

	public static void initialise() {
		protocolManager = ProtocolLibrary.getProtocolManager();

		sendAdapter = new PacketAdapter(PixelParty.INSTANCE, ListenerPriority.NORMAL,
			PacketType.Play.Server.getInstance().values()) {

			@Override
			public void onPacketSending(PacketEvent event) {
				Player player = event.getPlayer();
				if (player == null || !player.isOnline()) return;

				PacketSendEvent customEvent = new PacketSendEvent(player, event.getPacket().getHandle(),
					event.getPacketType());

				Bukkit.getPluginManager().callEvent(customEvent);

				if (customEvent.isCancelled()) event.setCancelled(true);
			}
		};

		receiveAdapter = new PacketAdapter(PixelParty.INSTANCE, ListenerPriority.NORMAL,
			PacketType.Play.Client.getInstance().values()) {

			@Override
			public void onPacketReceiving(PacketEvent event) {
				Player player = event.getPlayer();
				if (player == null || !player.isOnline()) return;

				Bukkit.getScheduler().runTask(PixelParty.INSTANCE, () -> {
					if (!player.isOnline()) return;

					PacketReceiveEvent customEvent = new PacketReceiveEvent(player, event.getPacket().getHandle(),
						event.getPacketType());

					Bukkit.getPluginManager().callEvent(customEvent);
				});
			}
		};

		protocolManager.addPacketListener(sendAdapter);
		protocolManager.addPacketListener(receiveAdapter);

		blockChangeAdapter = new PacketAdapter(PixelParty.INSTANCE, ListenerPriority.HIGHEST,
			PacketType.Play.Server.BLOCK_CHANGE, PacketType.Play.Server.MULTI_BLOCK_CHANGE) {

			@Override
			public void onPacketSending(PacketEvent event) {
				if (PixelParty.serverType == ServerType.LOBBY) return;
				if (PixelParty.gameManager == null) return;

				Player player = event.getPlayer();
				if (player == null || !player.isOnline()) return;

				PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);

				if (!pixelPlayer.woolFloor) return;

				PacketType packetType = event.getPacketType();
				PacketContainer packet = event.getPacket().deepClone();

				boolean modified = false;
				if (packetType.equals(PacketType.Play.Server.BLOCK_CHANGE)) modified = handleBlockChange(packet, player);
				else if (packetType.equals(PacketType.Play.Server.MULTI_BLOCK_CHANGE)) modified = handleMultiBlockChange(packet, player);

				if (modified) event.setPacket(packet);
			}
		};

		protocolManager.addPacketListener(blockChangeAdapter);

		armorStandVisibilityAdapter = new PacketAdapter(PixelParty.INSTANCE, ListenerPriority.NORMAL,
			PacketType.Play.Server.ENTITY_METADATA) {

			@Override
			public void onPacketSending(PacketEvent event) {
				if (PixelParty.serverType != ServerType.PRACTICE) return;

				Player receiver = event.getPlayer();
				if (receiver == null || !receiver.isOnline()) return;

				try {
					PacketContainer packet = event.getPacket();
					int entityId = packet.getIntegers().read(0);

					if (!ArmorStandVisibilityManager.isMarker(entityId)) return;

					Entity entity = null;
					for (Entity e : receiver.getWorld().getEntities()) {
						if (e.getEntityId() == entityId) {
							entity = e;
							break;
						}
					}

					if (!(entity instanceof ArmorStand stand)) return;

					boolean shouldBeVisible = ArmorStandVisibilityManager.shouldBeVisible(receiver, stand);

					PacketContainer modifiedPacket = packet.deepClone();

					java.util.List<com.comphenix.protocol.wrappers.WrappedWatchableObject> metadata =
						modifiedPacket.getWatchableCollectionModifier().read(0);

					if (metadata == null) metadata = new java.util.ArrayList<>();
					else metadata = new java.util.ArrayList<>(metadata);

					boolean foundEntityFlags = false;
					for (int i = 0; i < metadata.size(); i++) {
						com.comphenix.protocol.wrappers.WrappedWatchableObject obj = metadata.get(i);
						if (obj.getIndex() == 0) {
							byte currentFlags = (byte) obj.getValue();

							byte newFlags = shouldBeVisible
								? (byte) (currentFlags & ~0x20)  // Clear invisibility
								: (byte) (currentFlags | 0x20);   // Set invisibility

							WrappedDataWatcher.WrappedDataWatcherObject watcher = new WrappedDataWatcher.WrappedDataWatcherObject(
									0, WrappedDataWatcher.Registry.get((Type) Byte.class));

							metadata.set(i, new WrappedWatchableObject(watcher, newFlags));
							foundEntityFlags = true;
							break;
						}
					}

					if (!foundEntityFlags && !shouldBeVisible) {
						WrappedDataWatcher.WrappedDataWatcherObject watcher = new WrappedDataWatcher.WrappedDataWatcherObject(
								0, WrappedDataWatcher.Registry.get((Type) Byte.class));

						metadata.add(new WrappedWatchableObject(watcher, (byte) 0x20));
					}

					modifiedPacket.getWatchableCollectionModifier().write(0, metadata);
					event.setPacket(modifiedPacket);

				} catch (Exception e) {
					Bukkit.getLogger().fine("[ArmorStandVisibility] Packet handling error: " + e.getMessage());
				}
			}
		};

		protocolManager.addPacketListener(armorStandVisibilityAdapter);

		setupChunkLoadCorrection();
	}

	private static final int MAX_CHUNK_RADIUS = 8;

	private static void setupChunkLoadCorrection() {
		PacketAdapter chunkAdapter = new PacketAdapter(PixelParty.INSTANCE, ListenerPriority.HIGHEST,
			PacketType.Play.Server.MAP_CHUNK) {

			@Override
			public void onPacketSending(PacketEvent event) {
				Player player = event.getPlayer();
				if (player == null || !player.isOnline()) return;

				try {
					PacketContainer packet = event.getPacket();

					int chunkX = packet.getIntegers().read(0);
					int chunkZ = packet.getIntegers().read(1);

					if (chunkX < -MAX_CHUNK_RADIUS || chunkX > MAX_CHUNK_RADIUS ||
						chunkZ < -MAX_CHUNK_RADIUS || chunkZ > MAX_CHUNK_RADIUS) {
						event.setCancelled(true);
						return;
					}

					if (PixelParty.serverType == ServerType.LOBBY) return;
					if (PixelParty.gameManager == null) return;

					PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
					if (!pixelPlayer.woolFloor) return;

					int minBlockX = chunkX * 16;
					int maxBlockX = minBlockX + 15;
					int minBlockZ = chunkZ * 16;
					int maxBlockZ = minBlockZ + 15;

					if (maxBlockX < -32 || minBlockX > 31) return;
					if (maxBlockZ < -32 || minBlockZ > 31) return;

					final int finalChunkX = chunkX;
					final int finalChunkZ = chunkZ;
					Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, () -> {
						sendFloorCorrectionPackets(player, finalChunkX, finalChunkZ);
					}, 1L); // 1 tick delay to ensure chunk is processed

				} catch (Exception e) {
					Bukkit.getLogger().fine("[PacketInjector] Chunk handling failed: " + e.getMessage());
				}
			}
		};

		protocolManager.addPacketListener(chunkAdapter);
	}

	private static void sendFloorCorrectionPackets(Player player, int chunkX, int chunkZ) {
		if (!player.isOnline()) return;
		if (PixelParty.gameManager == null) return;

		FloorManager floorManager = PixelParty.gameManager.floorManager;
		if (floorManager == null || floorManager.currentFloorBlueprint == null) return;

		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		if (!pixelPlayer.woolFloor) return;

		int minBlockX = chunkX * 16;
		int minBlockZ = chunkZ * 16;

		for (int dx = 0; dx < 16; dx++) {
			for (int dz = 0; dz < 16; dz++) {
				int blockX = minBlockX + dx;
				int blockZ = minBlockZ + dz;

				if (blockX < -32 || blockX > 31) continue;
				if (blockZ < -32 || blockZ > 31) continue;

				int floorX = blockX + 32;
				int floorZ = blockZ + 32;
				int index = floorZ * 64 + floorX;

				if (index >= floorManager.currentFloorBlueprint.length) continue;

				byte colorData = floorManager.currentFloorBlueprint[index];
				if (floorManager.isVoid && floorManager.chosenColor != null && colorData != floorManager.chosenColor) continue;

				Material woolMaterial = getWoolForColor(colorData);

				try {
					PacketContainer blockChange = protocolManager.createPacket(PacketType.Play.Server.BLOCK_CHANGE);
					blockChange.getBlockPositionModifier().write(0, new BlockPosition(blockX, 0, blockZ));
					blockChange.getBlockData().write(0, WrappedBlockData.createData(woolMaterial));
					protocolManager.sendServerPacket(player, blockChange, false);
				} catch (Exception e) {
					// Ignore individual packet failures
				}
			}
		}
	}

	public static void sendFullFloorCorrection(Player player) {
		if (!player.isOnline()) return;
		if (PixelParty.gameManager == null) return;

		PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
		if (!pixelPlayer.woolFloor) return;

		FloorManager floorManager = PixelParty.gameManager.floorManager;
		if (floorManager == null || floorManager.currentFloorBlueprint == null) return;

		for (int chunkX = -2; chunkX <= 1; chunkX++) {
			for (int chunkZ = -2; chunkZ <= 1; chunkZ++) sendFloorCorrectionPackets(player, chunkX, chunkZ);
		}
	}

	public static void sendFloorCorrectionsToAllWoolPlayers() {
		if (PixelParty.gameManager == null) return;

		for (Player player : Bukkit.getOnlinePlayers()) {
			PixelPlayer pixelPlayer = PixelPlayer.getPixelPlayer(player);
			if (pixelPlayer.woolFloor) sendFullFloorCorrection(player);
		}
	}

	private static Material getWoolForColor(byte colorData) {
		return BlockDataUtil.getMaterial(colorData);
	}

	private static boolean handleBlockChange(PacketContainer packet, Player _player) {
		try {
			BlockPosition pos = packet.getBlockPositionModifier().read(0);
			if (pos == null || pos.getY() != 0) return false;

			int x = pos.getX();
			int z = pos.getZ();
			if (x < -32 || x > 31 || z < -32 || z > 31) return false;

			WrappedBlockData blockData = packet.getBlockData().read(0);
			if (blockData == null) return false;

			Material original = blockData.getType();

			if (original == Material.AIR) return false;

			Material swapped = TERRACOTTA_TO_WOOL.get(original);

			if (swapped != null) {
				WrappedBlockData newBlockData = WrappedBlockData.createData(swapped);
				packet.getBlockData().write(0, newBlockData);
				return true;
			}
		} catch (Exception e) {
			// Silently ignore - packet format may vary
		}
		return false;
	}

	private static boolean handleMultiBlockChange(PacketContainer packet, Player _player) {
		try {
			WrappedBlockData[] blockDataArray = packet.getBlockDataArrays().read(0);
			if (blockDataArray == null || blockDataArray.length == 0) return false;

			boolean modified = false;
			for (int i = 0; i < blockDataArray.length; i++) {
				WrappedBlockData blockData = blockDataArray[i];
				if (blockData == null) continue;

				Material original = blockData.getType();

				if (original == Material.AIR) continue;

				Material swapped = TERRACOTTA_TO_WOOL.get(original);

				if (swapped != null) {
					blockDataArray[i] = WrappedBlockData.createData(swapped);
					modified = true;
				}
			}

			if (modified) packet.getBlockDataArrays().write(0, blockDataArray);

			return modified;
		} catch (Exception e) {
			// Silently ignore - packet format may vary
		}
		return false;
	}

	public static void cleanup() {
		if (protocolManager != null) {
			if (sendAdapter != null) protocolManager.removePacketListener(sendAdapter);
			if (receiveAdapter != null) protocolManager.removePacketListener(receiveAdapter);
			if (blockChangeAdapter != null) protocolManager.removePacketListener(blockChangeAdapter);
			if (armorStandVisibilityAdapter != null) protocolManager.removePacketListener(armorStandVisibilityAdapter);
		}

		ArmorStandVisibilityManager.cleanup();
	}
}
