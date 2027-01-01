package de.flyingfishboots;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Server side state machine: water -> launched (ARMED) -> GLIDING. */
public final class GlideController {
    private static final Identifier SWIM_MODIFIER =
            Identifier.fromNamespaceAndPath(FlyingFishBootsMod.MOD_ID, "swim_boost");

    private enum Phase { IDLE, ARMED, GLIDING }

    private static final class State {
        Phase phase = Phase.IDLE;
        int waterTicks;
        int airTicks;
        int glideTicks;
        int cooldown;

        void reset() {
            phase = Phase.IDLE;
            waterTicks = 0;
            airTicks = 0;
            glideTicks = 0;
        }
    }

    private final Map<UUID, State> states = new HashMap<>();

    public void forget(ServerPlayer player) {
        states.remove(player.getUUID());
    }

    public void tick(ServerPlayer player) {
        boolean wearing = player.isAlive() && BootsCheck.isWearing(player);
        updateSwimBoost(player, wearing);
        if (!wearing) {
            forget(player);
            return;
        }

        State state = states.computeIfAbsent(player.getUUID(), id -> new State());
        if (state.cooldown > 0) {
            state.cooldown--;
        }

        // Elytra, creative flight, vehicles etc. take over completely.
        if (isBlocked(player)) {
            state.reset();
            return;
        }

        if (player.isInWater()) {
            if (state.phase == Phase.GLIDING) {
                state.cooldown = GlideConfig.COOLDOWN_TICKS;
            }
            int waterTicks = state.waterTicks + 1;
            state.reset();
            state.waterTicks = waterTicks;
            return;
        }

        if (player.onGround()) {
            state.reset();
            return;
        }

        boolean jumping = player.getLastClientInput().jump();

        if (state.waterTicks > 0) {
            // First tick above the surface.
            boolean leftUpwards = player.getKnownMovement().y > 0.0;
            if (leftUpwards && state.waterTicks >= GlideConfig.MIN_WATER_TICKS && state.cooldown == 0) {
                state.phase = Phase.ARMED;
                state.airTicks = 0;
                if (jumping) {
                    push(player, GlideConfig.LAUNCH_FORWARD, GlideConfig.LAUNCH_UP);
                }
            }
            state.waterTicks = 0;
            return;
        }

        if (state.phase == Phase.ARMED) {
            state.airTicks++;
            double verticalSpeed = player.getKnownMovement().y;
            if (verticalSpeed > 0.0) {
                player.resetFallDistance();
            }
            // Wait a few ticks and for the top of the jump arc, then glide.
            if (jumping && state.airTicks >= 4 && verticalSpeed <= 0.05) {
                state.phase = Phase.GLIDING;
                state.glideTicks = 0;
            }
        }

        if (state.phase == Phase.GLIDING) {
            if (!jumping || state.glideTicks >= GlideConfig.MAX_GLIDE_TICKS) {
                state.phase = Phase.IDLE;
                return;
            }
            state.glideTicks++;
            push(player, GlideConfig.GLIDE_FORWARD, GlideConfig.GLIDE_FALL_SPEED);
            player.resetFallDistance();
        }
    }

    private static boolean isBlocked(ServerPlayer player) {
        return player.isFallFlying()
                || player.getAbilities().flying
                || player.isSpectator()
                || player.isPassenger()
                || player.isSleeping()
                || player.isInLava()
                || player.onClimbable()
                || player.hasEffect(MobEffects.LEVITATION);
    }

    /** Movement is client authoritative, so the new velocity has to be sent to the client. */
    private static void push(ServerPlayer player, double forward, double vertical) {
        Vec3 direction = Vec3.directionFromRotation(0.0F, player.getYRot());
        player.setDeltaMovement(direction.x * forward, vertical, direction.z * forward);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void updateSwimBoost(ServerPlayer player, boolean active) {
        AttributeInstance attribute = player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (attribute == null) {
            return;
        }
        if (!active) {
            attribute.removeModifier(SWIM_MODIFIER);
        } else if (!attribute.hasModifier(SWIM_MODIFIER)) {
            attribute.addTransientModifier(new AttributeModifier(
                    SWIM_MODIFIER, GlideConfig.SWIM_BONUS, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
