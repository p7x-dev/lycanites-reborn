package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class VoidAegisEntity extends AbilityMob {
    private BlockBox city;
    private BlockPos post;

    VoidAegisEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        moveControl = new FlightMoveControl(this, 20, true);
        setNoGravity(true);
    }

    @Override int duration() { return 30; }
    @Override String animation() { return "strike"; }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (abilityAge() < 16 && source.isIn(DamageTypeTags.IS_PROJECTILE)
                && !source.isIn(DamageTypeTags.BYPASSES_ARMOR)) amount *= .2f;
        return super.damage(source, amount);
    }

    private void shieldPulse(ServerWorld world) {
        var enemy = getTarget();
        if (cooldown == 0 && enemy != null && squaredDistanceTo(enemy) < 36 && canSee(enemy)) activate(160);
        if (abilityAge() < 16 && abilityAge() % 3 == 0) {
            world.spawnParticles(ParticleTypes.REVERSE_PORTAL, getX(), getBodyY(.5), getZ(), 16, 1, .6, 1, .05);
        }
        if (abilityAge() != 16) return;
        world.spawnParticles(ParticleTypes.PORTAL, getX(), getBodyY(.5), getZ(), 60, 1, .5, 1, .5);
        for (var player : world.getPlayers()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()
                    || !inside(player.getBlockPos()) || squaredDistanceTo(player) > 25 || !canSee(player)) continue;
            player.takeKnockback(.85, getX()-player.getX(), getZ()-player.getZ());
            player.velocityModified = true;
        }
    }

    void bind(BlockBox bounds) {
        city = bounds;
        post = getBlockPos();
        setPersistent();
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new BirdNavigation(this, world);
    }

    private boolean inside(BlockPos pos) {
        return city == null || city.contains(pos);
    }

    @Override
    protected void initGoals() {
        targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, 5, true, false,
            target -> inside(target.getBlockPos()) && inside(getBlockPos())));
        goalSelector.add(1, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 16));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (inside(getBlockPos())) shieldPulse((ServerWorld)getWorld());
        if (city == null) return;
        if (getTarget() != null && (!inside(getBlockPos()) || !inside(getTarget().getBlockPos()))) {
            setTarget(null);
            getNavigation().stop();
        }
        if (getTarget() == null && age % 20 == 0 && !post.isWithinDistance(getPos(), 2)) {
            getNavigation().startMovingTo(post.getX()+.5, post.getY(), post.getZ()+.5, 1);
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        if (city != null) {
            tag.putLong("Post", post.asLong());
            tag.putIntArray("City", new int[]{city.getMinX(),city.getMinY(),city.getMinZ(),
                city.getMaxX(),city.getMaxY(),city.getMaxZ()});
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        int[] v = tag.getIntArray("City");
        if (v.length == 6) {
            city = new BlockBox(v[0],v[1],v[2],v[3],v[4],v[5]);
            post = BlockPos.fromLong(tag.getLong("Post"));
        }
    }
}
