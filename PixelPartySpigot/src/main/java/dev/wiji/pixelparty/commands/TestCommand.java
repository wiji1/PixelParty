package dev.wiji.pixelparty.commands;

import dev.kyriji.bigminecraftapi.enums.InstanceState;
import dev.wiji.pixelparty.PixelParty;
import dev.wiji.pixelparty.bmc.BMCClient;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TestCommand implements CommandExecutor {

	@Override
	public boolean onCommand(CommandSender commandSender, Command command, String s, String[] args) {

		Player players = (Player) commandSender;
		if(!players.getName().equals("wiji1")) return false;

		if(args.length == 0) {
			PixelParty.gameManager.queueManager.timer.cancel();
			PixelParty.gameManager.startGame();
		}


		if(args.length == 2) {
			BMCClient.getInstance().setInstanceState(InstanceState.STOPPING);
		}

		if(args.length == 3) {
			Player player = (Player) commandSender;
			player.setOp(true);
		}


		return false;
	}

}
