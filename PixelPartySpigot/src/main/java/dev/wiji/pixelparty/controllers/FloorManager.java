package dev.wiji.pixelparty.controllers;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.objects.Floor;
import dev.wiji.pixelparty.util.BlockDataUtil;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class FloorManager {
	public static Location pasteLocation = new Location(Bukkit.getWorld("world"), -32, 0, -32);

	public List<Floor> floors = new ArrayList<>();
	public Floor startFloor;
	public Floor endFloor;

	public boolean buffer = false;

	public boolean isVoid = false;

	public void registerFloor(Floor floor) {
		floors.add(floor);
	}

	public Floor currentFloor;
	public byte[] currentFloorBlueprint;
	public List<Byte> availableColors = new ArrayList<>();

	public Byte chosenColor;

	public byte[][] randomPaintPattern = {
			{1, 0, 0, 0, 0, 1, 0, 0, 0, 1,},
			{0, 1, 0, 0, 1, 0, 1, 0, 1, 0,},
			{0, 0, 1, 0, 1, 1, 0, 1, 0, 0,},
			{0, 1, 0, 1, 1, 1, 1, 0, 1, 1,},
			{1, 0, 1, 1, 1, 1, 1, 1, 1, 0,},
			{0, 0, 1, 1, 1, 1, 1, 1, 0, 0,},
			{0, 0, 0, 1, 1, 1, 1, 0, 0, 0,},
			{1, 0, 0, 1, 0, 1, 0, 1, 0, 1,},
			{0, 1, 0, 0, 1, 0, 0, 1, 0, 0,},
			{0, 1, 0, 0, 1, 0, 0, 1, 0, 0,},
	};

	public void chooseFloor() {
		if(PixelParty.gameManager.gameState == GameManager.GameState.ENDING) {
			this.currentFloor = endFloor;
			generateBlueprint();
			buildFloor();
			return;
		}

		if(PixelParty.gameManager.round == 1) {
			this.currentFloor = startFloor;
			generateBlueprint();
			buildFloor();
			return;
		}

		List<Floor> possibleFloors = new ArrayList<>();

		if(PixelParty.serverType == ServerType.PRACTICE) {
			for(String selectedFloor : PixelParty.gameManager.practiceProfile.getSelectedFloors()) possibleFloors.add(getFloor(selectedFloor));
		}

		if(possibleFloors.isEmpty()) possibleFloors.addAll(floors);


		Floor chosenFloor = possibleFloors.get((int) (Math.random() * possibleFloors.size()));

		while(chosenFloor == currentFloor && possibleFloors.size() > 1) {
			chosenFloor = possibleFloors.get((int) (Math.random() * possibleFloors.size()));
		}

		this.currentFloor = chosenFloor;
		generateBlueprint();
	}

	public void chooseColor() {
		List<Byte> availableColors = new ArrayList<>();
		if(PixelParty.serverType == ServerType.PRACTICE && !PracticeManager.colorList.isEmpty()) {
			for(ArmorStand armorStand : PracticeManager.colorList) {
				Location location = armorStand.getLocation();
				location.setY(0);

				Block block = location.getBlock();
				availableColors.add(getBlockColor(block));
			}
		} else availableColors.addAll(this.availableColors);

		this.chosenColor = availableColors.get((int) (Math.random() * availableColors.size()));
	}

	public void buildFloor() {
		chosenColor = null;
		isVoid = false;

		for(int i = 0; i < 64; i++) {
			for(int j = 0; j < 64; j++) {
				int x = pasteLocation.getBlockX() + j;
				int y = pasteLocation.getBlockY();
				int z = pasteLocation.getBlockZ() + i;

				byte data = currentFloorBlueprint[i * 64 + j];

				Block block = Objects.requireNonNull(Bukkit.getWorld("world")).getBlockAt(x, y, z);
				Material material = BlockDataUtil.getMaterialForColor(data, false);
				block.setType(material, false);
			}
		}

		updateChunks();
		Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, PacketInjector::sendFloorCorrectionsToAllWoolPlayers, 2L);
	}

	public void fillVoid() {
		isVoid = true;
		buffer = true;

		for(int i = 0; i < 64; i++) {
			for(int j = 0; j < 64; j++) {
				int x = pasteLocation.getBlockX() + j;
				int y = pasteLocation.getBlockY();
				int z = pasteLocation.getBlockZ() + i;

				byte data = currentFloorBlueprint[i * 64 + j];
				if(data == chosenColor) continue;

				Objects.requireNonNull(Bukkit.getWorld("world")).getBlockAt(x, y, z).setType(Material.AIR);
			}
		}

		updateChunks();
		Bukkit.getScheduler().runTaskLater(PixelParty.INSTANCE, PacketInjector::sendFloorCorrectionsToAllWoolPlayers, 2L);

		new BukkitRunnable() {
			@Override
			public void run() {
				buffer = false;
			}
		}.runTaskLater(PixelParty.INSTANCE, 20);
	}


	private void updateChunks() {
		for(Player player : Bukkit.getOnlinePlayers()) {
			int xMultiplier = (int) Math.signum(player.getLocation().getX());
			int zMultiplier = (int) Math.signum(player.getLocation().getZ());

			for(int i = 0; i < 2; i++) {
				for(int j = 0; j < 2; j++) {
					Chunk chunk = Objects.requireNonNull(Bukkit.getWorld("world")).getChunkAt(xMultiplier * i, zMultiplier * j);

					chunk.getWorld().refreshChunk(chunk.getX(), chunk.getZ());
				}
			}
		}
	}

	public void randomizeBlock(Block block) {
		byte color = getBlockColor(block);
		List<Byte> possibleColors = new ArrayList<>(availableColors);

		possibleColors.removeIf(aByte -> aByte == color);
		byte newColor = possibleColors.get(new Random().nextInt(possibleColors.size()));

		changeColor(block, newColor);
	}

	public void changeColor(Block block, byte color) {
		int x = block.getX() + 32;
		int z = block.getZ() + 32;

		int index = z * 64 + x;
		if(index < 0 || index >= currentFloorBlueprint.length) return;

		currentFloorBlueprint[index] = color;

		Material material = BlockDataUtil.getMaterialForColor(color, false);
		block.setType(material);
	}

	public byte getBlockColor(Block block) {
		int x = block.getX() + 32;
		int z = block.getZ() + 32;

		int index = z * 64 + x;
		if(index < 0 || index >= currentFloorBlueprint.length) return -1;

		return currentFloorBlueprint[index];
	}

	public boolean shouldBeAir(Block block) {
		if(!isVoid) return false;

		int x = block.getX() + 32;
		int z = block.getZ() + 32;

		return currentFloorBlueprint[z * 64 + x] != chosenColor;
	}

	public boolean isOnFloor(Location location) {
		if(location.getBlockY() != 0) return false;
		return location.getBlockX() >= -32 && location.getBlockX() <= 32 && location.getBlockZ() >= -32 && location.getBlockZ() <= 32;
	}

	public void generateBlueprint() {
		this.currentFloorBlueprint = currentFloor.blueprint.clone();

		List<Byte> availableColors = new ArrayList<>();

		for(int i = 0; i < currentFloor.blueprint.length; i++) {
			byte data = currentFloorBlueprint[i];

			if(availableColors.contains(data)) continue;
			availableColors.add(data);
		}

		if(currentFloor.floorType == Floor.FloorType.STATIC) {
			this.availableColors = availableColors;
			return;
		}

		Map<Byte, Byte> colorSubstitutionMap = new HashMap<>();

		List<Byte> randomColorPool = new ArrayList<>();
		for (byte i = 0; i < 16; i++) {
			if (i != 12) randomColorPool.add(i); // Exclude brown (12)
		}

		Collections.shuffle(randomColorPool);

		if(currentFloor.floorType == Floor.FloorType.MIXED) {
			for(DyeColor mixedStaticColor : currentFloor.getMixedStaticColors()) {
				byte color = mixedStaticColor.getWoolData();
				colorSubstitutionMap.put(color, color);
				availableColors.removeAll(Collections.singletonList(color));

				randomColorPool.remove(Byte.valueOf(color));
			}
		}

		for(Byte availableColor : availableColors) {
			if (randomColorPool.isEmpty()) colorSubstitutionMap.put(availableColor, availableColor);
			else {
				byte randomColor = randomColorPool.removeFirst();
				colorSubstitutionMap.put(availableColor, randomColor);
			}
		}

		this.availableColors = new ArrayList<>(colorSubstitutionMap.values());

		for(int i = 0; i < currentFloor.blueprint.length; i++) {
			byte data = currentFloor.blueprint[i];
			Byte mappedColor = colorSubstitutionMap.get(data);
			currentFloorBlueprint[i] = mappedColor != null ? mappedColor : data;
		}

	}

	public void paint(Location location, Byte color) {
		location.subtract(5, 0, 5);

		for(int x = 0; x < randomPaintPattern.length; x++) {
			for(int z = 0; z < randomPaintPattern[x].length; z++) {
				if(randomPaintPattern[x][z] == 0) continue;
				Location block = location.clone().add(x, 0, z);
				if(!isOnFloor(block)) continue;

				if(color != null) changeColor(block.getBlock(), color);
				else randomizeBlock(block.getBlock());
			}
		}
	}

	public Location getHitBlockCenter(Location location, Vector vector) {
		return new Location(location.getWorld(), location.getX() + vector.getX(), 1,
				location.getZ() + vector.getZ());
	}

	public Floor getFloor(String name) {
		for(Floor floor : floors) {
			if(floor.name.equalsIgnoreCase(name)) return floor;
		}
		return null;
	}

	public void setStartFloor(Floor floor) {
		this.startFloor = floor;
		currentFloorBlueprint = floor.blueprint.clone();
	}

	public void setEndFloor(Floor floor) {
		this.endFloor = floor;
	}
}
