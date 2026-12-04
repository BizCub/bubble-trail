package io.github.bizcub.bubbletrail.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class BubbleTrail {
    private static final double SAMPLE_DISTANCE = 0.35;
    private static final double REJOIN_DISTANCE = 0.45;
    private static final double REJOIN_LOOKBACK = 4.0;
    private static final int MAX_WAYPOINTS = 4096;
    private static final double RETURN_BLOCKS_PER_TICK = 0.16;
    private static final int RESERVE_TICKS = 40;
    private static final double BUBBLE_SPACING = 0.8;
    private static final double VISIBLE_DISTANCE = 24.0;
    private static final int EMISSION_INTERVAL = 4;

    private final List<Waypoint> route = new ArrayList<>();
    private ClientLevel level;
    private LocalPlayer player;
    private Vec3 previousPosition;
    private boolean knownAirSource;
    private boolean returning;

    public void tick(Minecraft client) {
        if (client.level != level || client.player != player) {
            clearRoute();
            previousPosition = null;
            level = client.level;
            player = client.player;
        }
        if (level == null || player == null) {
            return;
        }
        if (!player.isAlive() || player.getAbilities().invulnerable || player.isSpectator()) {
            clearRoute();
            previousPosition = null;
            return;
        }
        if (client.isPaused() || level.tickRateManager().isEntityFrozen(player)) {
            return;
        }

        Vec3 position = player.position();
        if (previousPosition != null && position.distanceToSqr(previousPosition) > 16.0) {
            clearRoute();
        }
        previousPosition = position;

        Vec3 eye = player.getEyePosition();
        BlockPos eyeBlock = BlockPos.containing(eye);
        if (!level.isLoaded(eyeBlock)) {
            clearRoute();
            return;
        }
        if (!isInWater(eye, eyeBlock) || level.getBlockState(eyeBlock).is(Blocks.BUBBLE_COLUMN)) {
            clearRoute();
            knownAirSource = true;
            return;
        }
        if (!knownAirSource) {
            return;
        }
        if (route.isEmpty()) {
            route.add(new Waypoint(eye, 0.0));
        } else {
            recordWaypoint(eye);
        }
        if (player.canBreatheUnderwater() || MobEffectUtil.hasWaterBreathing(player)) {
            returning = false;
            return;
        }
        if (route.isEmpty()) {
            return;
        }

        Waypoint last = route.getLast();
        double distance = last.distance() + eye.distanceTo(last.position());
        double oxygenBonus = player.getAttributeValue(Attributes.OXYGEN_BONUS);
        double remainingTicks = player.getAirSupply() * (1.0 + oxygenBonus);
        if (distance >= 0.75 && remainingTicks <= distance / RETURN_BLOCKS_PER_TICK + RESERVE_TICKS) {
            returning = true;
        }
        if (returning && player.tickCount % EMISSION_INTERVAL == 0) {
            emitBubbles(eye);
        }
    }

    private void recordWaypoint(Vec3 eye) {
        Waypoint last = route.getLast();
        double step = eye.distanceTo(last.position());
        if (step < SAMPLE_DISTANCE) {
            return;
        }
        for (int index = route.size() - 2; index >= 0; index--) {
            Waypoint earlier = route.get(index);
            double backtrack = last.distance() - earlier.distance();
            if (backtrack > REJOIN_LOOKBACK) {
                break;
            }
            if (backtrack >= 2 * SAMPLE_DISTANCE && eye.distanceToSqr(earlier.position()) <= REJOIN_DISTANCE * REJOIN_DISTANCE
                    && level.clip(new ClipContext(eye, earlier.position(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                route.subList(index + 1, route.size()).clear();
                return;
            }
        }
        if (route.size() == MAX_WAYPOINTS) {
            clearRoute();
            return;
        }
        route.add(new Waypoint(eye, last.distance() + step));
    }

    private void emitBubbles(Vec3 eye) {
        int phase = player.tickCount / EMISSION_INTERVAL % 4;
        double nextBubble = 0.55 + phase * BUBBLE_SPACING / 4.0;
        double traveled = 0.0;
        Vec3 from = eye;
        for (int index = route.size() - 1; index >= 0 && nextBubble <= VISIBLE_DISTANCE; index--) {
            Vec3 to = route.get(index).position();
            double length = from.distanceTo(to);
            if (length > 0.0) {
                Vec3 direction = to.subtract(from).scale(0.12 / length);
                while (nextBubble <= traveled + length && nextBubble <= VISIBLE_DISTANCE) {
                    Vec3 point = from.lerp(to, (nextBubble - traveled) / length);
                    BlockPos block = BlockPos.containing(point);
                    if (level.isLoaded(block) && isInWater(point, block)) {
                        level.addParticle(ParticleTypes.BUBBLE, point.x, point.y, point.z,
                                direction.x, direction.y, direction.z);
                    }
                    nextBubble += BUBBLE_SPACING;
                }
            }
            traveled += length;
            from = to;
        }
    }

    private boolean isInWater(Vec3 point, BlockPos block) {
        FluidState fluid = level.getFluidState(block);
        return fluid.is(FluidTags.WATER) && point.y < block.getY() + fluid.getHeight(level, block);
    }

    private void clearRoute() {
        route.clear();
        knownAirSource = false;
        returning = false;
    }

    private record Waypoint(Vec3 position, double distance) {}
}
