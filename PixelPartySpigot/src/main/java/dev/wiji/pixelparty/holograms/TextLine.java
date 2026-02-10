package dev.wiji.pixelparty.holograms;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class TextLine {

	// Count down from a high value to avoid colliding with server-side entity IDs
	private static final AtomicInteger ID_COUNTER = new AtomicInteger(Integer.MAX_VALUE / 2);

	// Entity base metadata indices
	private static final int INDEX_ENTITY_FLAGS = 0;
	private static final int INDEX_CUSTOM_NAME = 2;
	private static final int INDEX_CUSTOM_NAME_VISIBLE = 3;
	private static final int INDEX_NO_GRAVITY = 5;

	// ArmorStand metadata index
	private static final int INDEX_ARMOR_STAND_FLAGS = 15;

	// Entity flag bits
	private static final byte ENTITY_INVISIBLE = 0x20;

	// ArmorStand flag bits
	private static final byte AS_SMALL = 0x01;
	private static final byte AS_NO_BASEPLATE = 0x08;
	private static final byte AS_MARKER = 0x10;

	protected Hologram hologram;
	protected final int entityId;

	public TextLine(Hologram hologram) {
		this.hologram = hologram;
		this.entityId = ID_COUNTER.getAndDecrement();
	}

	public void displayLine(Hologram hologram, Player player) {
		Location location = hologram.getSpawnLocation(this);

		PacketContainer spawn = ProtocolLibrary.getProtocolManager()
				.createPacket(PacketType.Play.Server.SPAWN_ENTITY);
		spawn.getIntegers().write(0, entityId);
		spawn.getUUIDs().write(0, UUID.randomUUID());
		spawn.getEntityTypeModifier().write(0, EntityType.ARMOR_STAND);
		spawn.getDoubles().write(0, location.getX());
		spawn.getDoubles().write(1, location.getY());
		spawn.getDoubles().write(2, location.getZ());
		send(player, spawn);

		updateLine(hologram, player);
	}

	public void updateLine(Hologram hologram, Player player) {
		int index = hologram.textLines.indexOf(this);
		List<String> strings = hologram.getStrings(player);
		if(index < 0 || index >= strings.size()) return;

		String raw = strings.get(index);
		if(raw.isEmpty()) raw = " ";
		String text = ChatColor.translateAlternateColorCodes('&', raw);

		PacketContainer meta = ProtocolLibrary.getProtocolManager()
				.createPacket(PacketType.Play.Server.ENTITY_METADATA);
		meta.getIntegers().write(0, entityId);
		meta.getDataValueCollectionModifier().write(0, buildMetadata(text));
		send(player, meta);
	}

	public void removeLine(Player player) {
		PacketContainer destroy = ProtocolLibrary.getProtocolManager()
				.createPacket(PacketType.Play.Server.ENTITY_DESTROY);
		destroy.getIntLists().write(0, List.of(entityId));
		send(player, destroy);
	}

	public int getEntityId() {
		return entityId;
	}

	private List<WrappedDataValue> buildMetadata(String text) {
		List<WrappedDataValue> values = new ArrayList<>();

		// Invisible entity
		values.add(new WrappedDataValue(INDEX_ENTITY_FLAGS,
				WrappedDataWatcher.Registry.get((Type) Byte.class),
				ENTITY_INVISIBLE));

		// Custom name (Optional<IChatBaseComponent>)
		WrappedChatComponent component = WrappedChatComponent.fromJson(
				GsonComponentSerializer.gson().serialize(
						LegacyComponentSerializer.legacySection().deserialize(text)));
		values.add(new WrappedDataValue(INDEX_CUSTOM_NAME,
				WrappedDataWatcher.Registry.getChatComponentSerializer(true),
				Optional.of(component.getHandle())));

		// Custom name visible
		values.add(new WrappedDataValue(INDEX_CUSTOM_NAME_VISIBLE,
				WrappedDataWatcher.Registry.get((Type) Boolean.class),
				true));

		// No gravity
		values.add(new WrappedDataValue(INDEX_NO_GRAVITY,
				WrappedDataWatcher.Registry.get((Type) Boolean.class),
				true));

		// ArmorStand flags: small, no base plate, marker (no hitbox) if not clickable
		byte armorStandFlags = (byte) (AS_SMALL | AS_NO_BASEPLATE);
		if(!hologram.isClickable()) armorStandFlags |= AS_MARKER;
		values.add(new WrappedDataValue(INDEX_ARMOR_STAND_FLAGS,
				WrappedDataWatcher.Registry.get((Type) Byte.class),
				armorStandFlags));

		return values;
	}

	private void send(Player player, PacketContainer packet) {
		try {
			ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);
		} catch(Exception e) {
			throw new RuntimeException(e);
		}
	}
}
