package dev.wiji.pixelparty.powerups;

import dev.wiji.pixelparty.util.ItemNBTUtil;
import dev.wiji.pixelparty.enums.NBTTag;
import dev.wiji.pixelparty.objects.PowerUp;
import dev.wiji.pixelparty.util.Misc;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;

public class JumpPotion extends PowerUp {

	public JumpPotion() {
		super("JumpPotion");
	}

	@Override
	public void onActivate(Player player, Location location) {
		ItemStack potionItem = new ItemStack(Material.SPLASH_POTION);
		PotionMeta meta = (PotionMeta) potionItem.getItemMeta();

		meta.setBasePotionType(PotionType.LEAPING);
		meta.setDisplayName(Misc.color("&a&lJump Boost"));

		List<String> lore = new ArrayList<>();
		lore.add(Misc.color("&7Gives you and nearby players a"));
		lore.add(Misc.color("&7jump boost for 30 seconds!"));

		meta.setLore(lore);
		potionItem.setItemMeta(meta);
		ItemNBTUtil.setBoolean(potionItem, NBTTag.JUMP_POTION, true);

		player.getInventory().addItem(potionItem);
	}

	@EventHandler
	public void onPotionSplash(PotionSplashEvent event) {
		ItemStack potion = event.getPotion().getItem();
		if(!ItemNBTUtil.hasTag(potion, NBTTag.JUMP_POTION)) return;

		event.setCancelled(true);

		for(LivingEntity player : event.getAffectedEntities()) {
			player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20 * 30, 1));
		}
	}
}
