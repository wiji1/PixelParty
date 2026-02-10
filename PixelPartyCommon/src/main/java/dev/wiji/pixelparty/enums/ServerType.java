package dev.wiji.pixelparty.enums;

public enum ServerType {
	PRACTICE(5, "world", "&bPractice", "practice"),
	NORMAL(5, "world", "&eNormal", "normal"),
	HYPER(5, "world", "&dHyper", "hyper"),
	LOBBY(3, "lobby", null, "lobby"),
	RANKED_NORMAL(-1, "world", "&cRanked", "ranked-normal"),
	RANKED_HYPER(-1, "world", "&cRanked", "ranked-hyper");


	public final int maxServers;
	public final String worldName;
	public final String displayName;
	public final String deploymentName;

	ServerType(int maxServers, String worldName, String displayName, String deploymentName) {
		this.maxServers = maxServers;
		this.worldName = worldName;
		this.displayName = displayName;
		this.deploymentName = deploymentName;
	}
	
	public String getIdentifier() {
		return name().substring(0, 3);
	}

	public String getDeploymentName() {
		return deploymentName;
	}

	public static ServerType getServerType(String serverName) {
		for(ServerType type : values()) {
			if(serverName.contains(type.getIdentifier())) return type;
		}
		return null;
	}
}
