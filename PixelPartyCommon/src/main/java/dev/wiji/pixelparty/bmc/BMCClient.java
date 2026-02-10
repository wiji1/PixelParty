package dev.wiji.pixelparty.bmc;

import dev.kyriji.bigminecraftapi.BigMinecraftAPI;
import dev.kyriji.bigminecraftapi.controllers.NetworkManager;
import dev.kyriji.bigminecraftapi.controllers.ShutdownNegotiationHandler;
import dev.kyriji.bigminecraftapi.enums.InstanceState;
import dev.kyriji.bigminecraftapi.objects.MinecraftInstance;
import dev.kyriji.bigminecraftapi.objects.ShutdownProposal;
import dev.kyriji.bigminecraftapi.objects.ShutdownResponse;
import dev.wiji.pixelparty.enums.ServerType;
import org.apache.logging.log4j.core.jmx.Server;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Wrapper around BigMinecraftAPI for PixelParty integration.
 * Provides a simplified interface for server lifecycle management and player queuing.
 */
public class BMCClient {

    private static BMCClient instance;
    private final NetworkManager networkManager;

	private BMCClient() {
        BigMinecraftAPI.setShutdownHandler(getShutdownHandler());
        BigMinecraftAPI.init();

        this.networkManager = BigMinecraftAPI.getNetworkManager();
    }

    private ShutdownNegotiationHandler getShutdownHandler() {
        return new ShutdownNegotiationHandler() {
            @Override
            protected ShutdownResponse.ResponseType decideShutdownResponse(ShutdownProposal proposal) {
                return ShutdownResponse.ResponseType.ACCEPT;
            }

            @Override
            protected int getRequestedDelaySeconds(ShutdownProposal proposal) {
                return 60;
            }
        };
    }

    public static void init() {
        if (instance == null) instance = new BMCClient();
    }

    public static BMCClient getInstance() {
        if (instance == null) throw new IllegalStateException("BMCClient not initialized!");
        return instance;
    }

    public void queuePlayer(UUID playerUuid, String deployment) {
        networkManager.queuePlayer(playerUuid, deployment);
    }

    public void transferPlayer(UUID playerUuid, String instanceIp) {
        networkManager.transferPlayer(playerUuid, instanceIp);
    }

    public void transferPlayer(UUID playerUuid, MinecraftInstance instance) {
        networkManager.transferPlayer(playerUuid, instance);
    }

    public List<MinecraftInstance> getInstances(String deployment) {
        return networkManager.getInstances(deployment);
    }

    public List<MinecraftInstance> getInstances() {
        return networkManager.getInstances();
    }

    public Map<String, Integer> getPlayerCounts() {
        Map<String, Integer> counts = new HashMap<>();

        ServerType[] serverTypes = ServerType.values();

        for (ServerType serverType : serverTypes) {
            Map<UUID, String> players = networkManager.getPlayers(serverType.getDeploymentName());
            counts.put(serverType.getDeploymentName(), players.size());
        }

        return counts;
    }

    public void setInstanceState(InstanceState state) {
        NetworkManager.setInstanceState(state);
    }

    public static String getIPAddress() {
        return NetworkManager.getIPAddress();
    }
}
