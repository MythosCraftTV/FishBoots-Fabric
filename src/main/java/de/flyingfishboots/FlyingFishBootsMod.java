package de.flyingfishboots;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

public final class FlyingFishBootsMod implements ModInitializer {
    public static final String MOD_ID = "flyingfishboots";

    @Override
    public void onInitialize() {
        GlideController controller = new GlideController();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                controller.tick(player);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> controller.forget(handler.player));
    }
}
