package dev.wiji.pixelparty.util;

import de.tr7zw.nbtapi.NBT;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;
import dev.wiji.pixelparty.PixelParty;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public class SchematicTools {

	private static final int FLOOR_SIZE = 64;
	private static final int WOOL_BLOCK_ID = 35;
	private static final int STAINED_CLAY_BLOCK_ID = 159;

	public static byte[] getSchematicMaterialData(File schematic) {
		if (!schematic.exists()) throw new IllegalArgumentException("Schematic file not found: " + schematic.getPath());

		try {
			try (InputStream fileStream = new FileInputStream(schematic)) {
				ReadWriteNBT nbt = NBT.readNBT(fileStream);

				short width = nbt.getShort("Width");
				short height = nbt.getShort("Height");
				short length = nbt.getShort("Length");

				byte[] blocks = nbt.getByteArray("Blocks");
				byte[] data = nbt.getByteArray("Data");

				if (blocks == null || blocks.length == 0) throw new IllegalStateException("Schematic file missing 'Blocks' data");
				if (data == null) data = new byte[blocks.length];

				return extractFloorPattern(blocks, data, width, height, length);
			}

		} catch (Exception e) {
			PixelParty.INSTANCE.getLogger().severe("[SchematicTools] Failed to load schematic: " + e.getMessage());
			return getFallbackPattern(schematic.getName().toLowerCase());
		}
	}

	private static byte[] extractFloorPattern(byte[] blocks, byte[] data, int width, int height, int length) {
		byte[] pattern = new byte[FLOOR_SIZE * FLOOR_SIZE];

		int floorY = findFloorLayer(blocks, width, height, length);

		if (floorY == -1) {
			PixelParty.INSTANCE.getLogger().warning("[SchematicTools] No floor blocks (wool/stained clay) found in schematic");
			return getFallbackPattern("unknown");
		}

		for (int x = 0; x < Math.min(width, FLOOR_SIZE); x++) {
			for (int z = 0; z < Math.min(length, FLOOR_SIZE); z++) {
				int schematicIndex = (floorY * length + z) * width + x;

				if (schematicIndex >= blocks.length) continue;
				byte blockId = blocks[schematicIndex];

				if (isFloorBlock(blockId) && schematicIndex < data.length) {
					byte color = data[schematicIndex];

					int patternIndex = x * FLOOR_SIZE + z;
					pattern[patternIndex] = color;
				}
			}
		}

		PixelParty.INSTANCE.getLogger().info("[SchematicTools] Successfully loaded floor pattern from Y=" + floorY);
		return pattern;
	}

	private static int findFloorLayer(byte[] blocks, int width, int height, int length) {
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				for (int z = 0; z < length; z++) {
					int index = (y * length + z) * width + x;
					if (index < blocks.length && isFloorBlock(blocks[index])) return y;
				}
			}
		}
		return -1;
	}

	private static boolean isFloorBlock(byte blockId) {
		int unsignedId = blockId & 0xFF;
		return unsignedId == WOOL_BLOCK_ID || unsignedId == STAINED_CLAY_BLOCK_ID;
	}

	private static byte[] getFallbackPattern(String name) {
		byte[] fallbackBlueprint = new byte[FLOOR_SIZE * FLOOR_SIZE];

		for (int x = 0; x < FLOOR_SIZE; x++) {
			for (int z = 0; z < FLOOR_SIZE; z++) {
				int index = x * FLOOR_SIZE + z;
				fallbackBlueprint[index] = (byte) ((x * 7 + z * 11) % 16);
			}
		}

		return fallbackBlueprint;
	}
}

