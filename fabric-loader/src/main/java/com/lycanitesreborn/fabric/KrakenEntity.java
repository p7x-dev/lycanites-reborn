package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

final class KrakenEntity extends PathAwareEntity {
    KrakenEntity(EntityType<? extends KrakenEntity> type, World world) {
        super(type, world);
        setPersistent();
        setNoGravity(true);
        setAiDisabled(true);
        noClip = true;
        ignoreCameraFrustum = true;
    }

    // The persistent encounter owns the UUID and anchor. Never serialize a second copy in a chunk.
    @Override public boolean shouldSave() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    // The anchored body never floats or swims. The encounter checks the portal separately.
    @Override public boolean updateMovementInFluid(net.minecraft.registry.tag.TagKey<net.minecraft.fluid.Fluid> fluid, double speed) { return false; }
    @Override public boolean canUsePortals(boolean vehicles) { return false; }
    @Override public boolean isInsideWall() { return false; }
    @Override public boolean shouldRender(double squaredDistance) { return squaredDistance < 320 * 320; }

    @Override
    public void tick() {
        setAir(getMaxAir());
        setVelocity(Vec3d.ZERO);
        super.tick();
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
        if (getWorld() instanceof ServerWorld world) {
            var state = KrakenState.get(world.getServer());
            if (!state.data.contains("Anchor") || !getUuid().equals(state.data.getUuid("Identity"))
                    || state.data.getBoolean("Defeated")
                    || !world.getRegistryKey().getValue().toString().equals(state.data.getString("World"))) {
                discard();
                return;
            }
            setYaw(net.minecraft.util.math.Direction.fromHorizontal(state.data.getInt("Facing")).asRotation());
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!(getWorld() instanceof ServerWorld world) || amount <= 0 || !isAlive()) return false;
        // The hull registers a hit without subtracting from a second health pool.
        world.sendEntityStatus(this, (byte) 62);
        return true;
    }

    @Override
    public void handleStatus(byte status) {
        if (status == 62) hurtTime = maxHurtTime = 10;
        else super.handleStatus(status);
    }
}
