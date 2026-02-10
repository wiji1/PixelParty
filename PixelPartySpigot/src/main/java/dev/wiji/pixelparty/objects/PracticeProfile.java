package dev.wiji.pixelparty.objects;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.controllers.PracticeManager;
import dev.wiji.pixelparty.enums.ServerType;
import dev.wiji.pixelparty.redis.RedisStateManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static dev.wiji.pixelparty.controllers.AmbienceManager.CENTER;

public class PracticeProfile {

	private int round = 25;
	private boolean isPrivate = false;
	private List<String> selectedFloors = new ArrayList<>();
	private boolean powerups = true;
	private boolean paused = false;
	private final List<UUID> managerList = new ArrayList<>();

	public int getRound() {
		return round;
	}

	public Location getSpawnLocation(Player player) {

		if(PracticeManager.spawnMap.containsKey(player.getUniqueId())) {
			Location location = PracticeManager.spawnMap.get(player.getUniqueId()).getLocation().clone();
			location.setY(1);
			return location;
		}

		return CENTER;
	}

	public boolean isPrivate() {
		return isPrivate;
	}

	public List<String> getSelectedFloors() {
		return selectedFloors;
	}

	public boolean powerupsEnabled() {
		return powerups;
	}

	public boolean isPaused() {
		return paused;
	}

	public void setRound(int round) {
		this.round = round;
		saveToRedis();
	}

	public void setPrivate(boolean isPrivate) {
		this.isPrivate = isPrivate;
		saveToRedis();
	}

	public void setPowerupsEnabled(boolean powerups) {
		this.powerups = powerups;
		saveToRedis();
	}

	public void setPaused(boolean paused) {
		this.paused = paused;
		saveToRedis();
	}

	public List<UUID> getManagerList() {
		return managerList;
	}

	private static final Gson gson = new Gson();

	//TODO: This data needs to be stored by player UUID to playerData. For Redis,
	// it is only currently used for privacy checks when queuing.
	public void loadFromRedis(String instanceId) {
		String json = RedisStateManager.getInstance().getPracticeSettings(instanceId);
		if (json == null || json.isEmpty()) return;

		Type mapType = new TypeToken<Map<String, Object>>(){}.getType();
		Map<String, Object> data = gson.fromJson(json, mapType);

		if (data.containsKey("round")) this.round = ((Number) data.get("round")).intValue();
		if (data.containsKey("isPrivate")) this.isPrivate = (Boolean) data.get("isPrivate");
		if (data.containsKey("powerups")) this.powerups = (Boolean) data.get("powerups");
		if (data.containsKey("paused")) this.paused = (Boolean) data.get("paused");
		if (data.containsKey("selectedFloors")) {
			@SuppressWarnings("unchecked")
			List<String> floors = (List<String>) data.get("selectedFloors");
			this.selectedFloors = new ArrayList<>(floors);
		}
		if (data.containsKey("managers")) {
			@SuppressWarnings("unchecked")
			List<String> managerStrings = (List<String>) data.get("managers");
			this.managerList.clear();
			for (String uuidStr : managerStrings) this.managerList.add(UUID.fromString(uuidStr));
		}

	}

	public void saveToRedis() {
		if (PixelParty.serverType != ServerType.PRACTICE) return;

		String instanceId = PixelParty.INSTANCE.getInstanceId();

		Map<String, Object> data = new HashMap<>();
		data.put("round", round);
		data.put("isPrivate", isPrivate);
		data.put("powerups", powerups);
		data.put("paused", paused);
		data.put("selectedFloors", selectedFloors);
		data.put("managers", managerList.stream().map(UUID::toString).collect(Collectors.toList()));

		String json = gson.toJson(data);
		RedisStateManager.getInstance().setPracticeSettings(instanceId, json);
	}
}
