package dev.wiji.pixelparty.util;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

public class BlockDataUtil {
    public static Material getMaterialForColor(byte colorData, boolean isWool) {
        if (isWool) return getMaterial(colorData);
        else {
            return switch(colorData) {
				case 1 -> Material.ORANGE_TERRACOTTA;
                case 2 -> Material.MAGENTA_TERRACOTTA;
                case 3 -> Material.LIGHT_BLUE_TERRACOTTA;
                case 4 -> Material.YELLOW_TERRACOTTA;
                case 5 -> Material.LIME_TERRACOTTA;
                case 6 -> Material.PINK_TERRACOTTA;
                case 7 -> Material.GRAY_TERRACOTTA;
                case 8 -> Material.LIGHT_GRAY_TERRACOTTA;
                case 9 -> Material.CYAN_TERRACOTTA;
                case 10 -> Material.PURPLE_TERRACOTTA;
                case 11 -> Material.BLUE_TERRACOTTA;
                case 12 -> Material.BROWN_TERRACOTTA;
                case 13 -> Material.GREEN_TERRACOTTA;
                case 14 -> Material.RED_TERRACOTTA;
                case 15 -> Material.BLACK_TERRACOTTA;
                default -> Material.WHITE_TERRACOTTA;
            };
        }
    }

    public static Material getMaterial(byte colorData) {
        return switch(colorData) {
			case 1 -> Material.ORANGE_WOOL;
            case 2 -> Material.MAGENTA_WOOL;
            case 3 -> Material.LIGHT_BLUE_WOOL;
            case 4 -> Material.YELLOW_WOOL;
            case 5 -> Material.LIME_WOOL;
            case 6 -> Material.PINK_WOOL;
            case 7 -> Material.GRAY_WOOL;
            case 8 -> Material.LIGHT_GRAY_WOOL;
            case 9 -> Material.CYAN_WOOL;
            case 10 -> Material.PURPLE_WOOL;
            case 11 -> Material.BLUE_WOOL;
            case 12 -> Material.BROWN_WOOL;
            case 13 -> Material.GREEN_WOOL;
            case 14 -> Material.RED_WOOL;
            case 15 -> Material.BLACK_WOOL;
            default -> Material.WHITE_WOOL;
        };
    }

    public static BlockData createFloorBlockData(byte colorData, boolean isWool) {
        Material material = getMaterialForColor(colorData, isWool);
        return material.createBlockData();
    }
}
