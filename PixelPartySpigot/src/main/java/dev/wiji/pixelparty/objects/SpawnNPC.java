package dev.wiji.pixelparty.objects;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import de.tr7zw.nbtapi.NBT;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.enums.Skin;
import dev.wiji.pixelparty.holograms.Hologram;
import dev.wiji.pixelparty.util.Misc;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.*;

public abstract class SpawnNPC {
	private static final Map<UUID, SpawnNPC> npcRegistry = new HashMap<>();

	private final UUID uuid;
	private final String name;
	private final Skin skin;
	private Mannequin mannequin;
	private Hologram playerCountHolo;

	public SpawnNPC(String name, Skin skin) {
		this.uuid = UUID.randomUUID();
		this.name = name;
		this.skin = skin;
	}

	public void spawn() {
		Location loc = getLocation();
		if (loc == null || loc.getWorld() == null) return;

		mannequin = loc.getWorld().spawn(loc, Mannequin.class, entity -> {
			entity.setImmovable(true);

			entity.setCustomName(name);
			entity.setCustomNameVisible(true);

			if (skin != null) applySkin(entity, skin.getTexture());

			entity.setAI(false);
			entity.setGravity(false);

			NBT.modify(entity, nbt -> {
				nbt.setBoolean("hide_description", true);
			});
		});

		npcRegistry.put(mannequin.getUniqueId(), this);
		int playerCount = getPlayerCount();

		if (playerCount >= 0) {
			playerCountHolo = new Hologram(loc.clone().add(new Vector(0, 2.0, 0))) {
				@Override
				public List<String> getStrings(Player player) {

					return List.of(Misc.color("&e" + getPlayerCount() + " Playing"));
				}
			};
		}
	}

	private void applySkin(Mannequin mannequin, String texture) {
		try {
			PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), "NPC");
			profile.setProperty(new ProfileProperty("textures", texture));

			mannequin.setProfile(ResolvableProfile.resolvableProfile(profile));
		} catch (Exception e) {
			PixelParty.INSTANCE.getLogger().warning("[PacketPlayer] Failed to apply skin: " + e.getMessage());
		}
	}

	public void onClick(Player player) {
		onRightClick(player);
	}

	public abstract void onRightClick(Player player);

	public int getPlayerCount() {
		return -1;
	}

	public void remove() {
		if (mannequin != null) {
			npcRegistry.remove(mannequin.getUniqueId());
			mannequin.remove();
			mannequin = null;
		}

		if (playerCountHolo != null) {
			playerCountHolo.remove();
			playerCountHolo = null;
		}
	}

	public UUID getUUID() {
		return uuid;
	}

	public String getName() {
		return name;
	}

	public abstract Location getLocation();


	public static SpawnNPC getNPC(UUID entityUUID) {
		return npcRegistry.get(entityUUID);
	}

	public static void removeAllNPCs() {
		for (SpawnNPC npc : new ArrayList<>(npcRegistry.values())) npc.remove();
		npcRegistry.clear();
	}
}
