package dev.wiji.pixelparty.objects;

import dev.wiji.pixelparty.PixelParty;
import org.bukkit.Location;
import org.bukkit.entity.Villager;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class PixelVillager {
	private Villager villager;
	private BukkitTask task;
	private final Location spawnLocation;

	public PixelVillager(Location location) {
		this.spawnLocation = location;
		spawn();
	}

	private void spawn() {
		villager = spawnLocation.getWorld().spawn(spawnLocation, Villager.class, entity -> {
			entity.setAI(true);
			entity.setProfession(Villager.Profession.NITWIT);
			entity.setAdult();
			entity.setSilent(true);
		});

		//TODO: This pathfinding sucks
		task = new BukkitRunnable() {
			@Override
			public void run() {
				if (villager == null || !villager.isValid()) {
					cancel();
					return;
				}

				double x = villager.getLocation().getX() + (Math.random() - 0.5) * 10;
				double y = villager.getLocation().getY();
				double z = villager.getLocation().getZ() + (Math.random() - 0.5) * 10;

				Location target = new Location(villager.getWorld(), x, y, z);
				villager.getPathfinder().moveTo(target, 0.15);
			}
		}.runTaskTimer(PixelParty.INSTANCE, 0, 10);
	}

	public void remove() {
		if (task != null) task.cancel();
		if (villager != null) villager.remove();
	}
}
