package dev.wiji.pixelparty.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.wiji.pixelparty.sql.SQLResult;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import dev.wiji.pixelparty.enums.Group;
import dev.wiji.pixelparty.enums.Skin;
import dev.wiji.pixelparty.sql.Constraint;
import dev.wiji.pixelparty.sql.Field;
import dev.wiji.pixelparty.sql.SQLTable;
import dev.wiji.pixelparty.sql.TableManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.net.URL;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MetaDataUtil {

	public static Map<UUID, MetaData> metaData = new HashMap<>();

	public static String getDisplayName(Player player) {
		return getDisplayName(player.getUniqueId());
	}

	public static String getDisplayName(UUID uuid) {

		Group group = Group.DEFAULT;
		String name = "NULL";

		if(metaData.containsKey(uuid)) {
			MetaData data = metaData.get(uuid);

			group = data.getGroup();
			name = ChatColor.stripColor(data.getName());
		} else {
			try (SQLResult result = getCachedPlayerData(uuid)) {
				ResultSet rs = result.getResultSet();
				if(rs.next()) {
					name = rs.getString("name");
					group = Group.fromString(rs.getString("user_group"));
				}
			} catch(Exception e) { e.printStackTrace(); }
		}

		metaData.put(uuid, new MetaData(name, group, getCachedSkin(uuid)));

		return ChatColor.translateAlternateColorCodes('&',
				group.getChatColor() + name);
	}

	public static String getNameAndRank(Player player) {
		return getNameAndRank(player.getUniqueId());
	}

	public static String getNameAndRank(UUID uuid) {
		String name = getDisplayName(uuid);

		Group group;

		if(metaData.containsKey(uuid)) group = metaData.get(uuid).getGroup();
		else group = Group.getGroup(uuid);

		String groupPrefix = group.getChatColor().toString();
		String rankName = group == Group.DEFAULT ? "" : "[" + group.getDisplayName() + "] " ;

		metaData.put(uuid, new MetaData(name, group, getCachedSkin(uuid)));

		return ChatColor.translateAlternateColorCodes('&', groupPrefix + rankName + name);
	}

	public static SQLResult getCachedPlayerData(UUID uuid) {
		SQLTable table = TableManager.getTable("PlayerCache");
		if(table == null) throw new RuntimeException("SQL Table failed to register!");

		return table.selectRow(new Constraint("uuid", uuid.toString()));

	}

	public static MinecraftSkin getCachedSkin(UUID uuid) {
		if(metaData.containsKey(uuid)) return metaData.get(uuid).getSkin();

		SQLTable table = TableManager.getTable("PlayerCache");
		if(table == null) throw new RuntimeException("SQL Table failed to register!");

		try (SQLResult result = table.selectRow(new Constraint("uuid", uuid.toString()),
				new Field("skin_texture"),
				new Field("skin_signature")
		)) {
			ResultSet rs = result.getResultSet();
			if(rs.next()) {
				return new MinecraftSkin(rs.getString("skin_texture"), rs.getString("skin_signature"));
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return null;
	}

	public static ItemStack getPlayerSkull(MinecraftSkin skin) {
		return getPlayerSkull(skin.texture, skin.signature);
	}

	public static ItemStack getPlayerSkull(Skin skin) {
		return getPlayerSkull(skin.getTexture(), skin.getSignature());
	}

	//TODO: Change this to a non-deprecated method
	public static ItemStack getPlayerSkull(String texture, String signature) {
		ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
		SkullMeta meta = (SkullMeta) head.getItemMeta();

		try {
			String decoded = new String(Base64.getDecoder().decode(texture));
			JsonObject json = JsonParser.parseString(decoded).getAsJsonObject();
			JsonObject texturesObj = json.getAsJsonObject("textures");
			JsonObject skinObj = texturesObj.getAsJsonObject("SKIN");
			String skinUrl = skinObj.get("url").getAsString();

			PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID(), "");
			PlayerTextures textures = profile.getTextures();
			textures.setSkin(new URL(skinUrl));
			profile.setTextures(textures);

			meta.setOwnerProfile(profile);
		} catch (Exception error) {
			Bukkit.getLogger().warning("Failed to set custom skull texture: " + error.getMessage());
		}

		head.setItemMeta(meta);
		return head;
	}


	public static class MinecraftSkin {
		public String texture;
		public String signature;

		public MinecraftSkin(String texture, String signature) {
			this.texture = texture;
			this.signature = signature;
		}
	}

	public static class MetaData {
		private final String name;
		private final Group group;
		private final MinecraftSkin skin;

		public MetaData(String name, Group group, MinecraftSkin skin) {
			this.name = name;
			this.group = group;
			this.skin = skin;
		}

		public String getName() {
			return name;
		}

		public Group getGroup() {
			return group;
		}

		public MinecraftSkin getSkin() {
			return skin;
		}
	}

}
