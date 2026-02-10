package dev.wiji.pixelparty.util;

import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.NBTTag;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;

public class ItemNBTUtil {
	private static final Map<String, NamespacedKey> keyCache = new HashMap<>();

	private static NamespacedKey getKey(String tag) {
		return keyCache.computeIfAbsent(tag, k -> new NamespacedKey(PixelParty.INSTANCE, k));
	}

	private static NamespacedKey getKey(NBTTag tag) {
		return getKey(tag.getRef());
	}

	public static ItemStack setBoolean(ItemStack item, NBTTag tag, boolean value) {
		if (item == null) return null;
		ItemMeta meta = item.getItemMeta();
		if (meta == null) return item;

		meta.getPersistentDataContainer().set(getKey(tag), PersistentDataType.BOOLEAN, value);
		item.setItemMeta(meta);
		return item;
	}

	public static boolean hasTag(ItemStack item, NBTTag tag) {
		if (item == null) return false;
		ItemMeta meta = item.getItemMeta();
		if (meta == null) return false;

		return meta.getPersistentDataContainer().has(getKey(tag));
	}
}
