package dev.wiji.pixelparty.objects;

import dev.wiji.pixelparty.PixelParty;
import org.bukkit.Location;
import org.bukkit.entity.MushroomCow;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class PixelMooshroom {
	private MushroomCow mooshroom;
	private BukkitTask task;
	private final Location spawnLocation;

	public PixelMooshroom(Location location) {
		this.spawnLocation = location;
		spawn();
	}

	private void spawn() {
		mooshroom = spawnLocation.getWorld().spawn(spawnLocation, MushroomCow.class, m -> {
			m.setAI(true);
			m.setBaby();
			m.setAgeLock(true);
			m.setSilent(true);
			m.setVariant(MushroomCow.Variant.RED);
		});

		//TODO: This pathfinding sucks
		task = new BukkitRunnable() {
			@Override
			public void run() {
				if (mooshroom == null || !mooshroom.isValid()) {
					cancel();
					return;
				}

				double x = mooshroom.getLocation().getX() + (Math.random() - 0.5) * 10;
				double y = mooshroom.getLocation().getY();
				double z = mooshroom.getLocation().getZ() + (Math.random() - 0.5) * 10;

				Location target = new Location(mooshroom.getWorld(), x, y, z);
				mooshroom.getPathfinder().moveTo(target, 0.17);
			}
		}.runTaskTimer(PixelParty.INSTANCE, 0, 1);
	}

	public void remove() {
		if (task != null) task.cancel();
		if (mooshroom != null) mooshroom.remove();
	}

	public MushroomCow getMooshroom() {
		return mooshroom;
	}
}
