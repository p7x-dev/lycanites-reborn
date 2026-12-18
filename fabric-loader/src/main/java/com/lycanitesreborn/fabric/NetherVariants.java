package com.lycanitesreborn.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

final class NetherVariants extends AbilityMob {
    private Vec3d destination;
    private Vec3d roots;

    @Override int duration() { return fish() ? 10 : 18; }
    @Override String animation() { return fish() ? "swim" : "cast"; }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && !fish()) target.setOnFireFor(3);
        return hit;
    }

    private void rootTrap(ServerWorld world) {
        var target = getTarget();
        if (cooldown == 0 && target != null && target.isOnGround()
                && squaredDistanceTo(target) <= 100 && canSee(target)) {
            roots = target.getPos();
            activate(140);
        }
        if (roots == null) return;
        if (abilityAge() < 15) {
            if (abilityAge() % 3 == 0) world.spawnParticles(ParticleTypes.CRIMSON_SPORE,
                roots.x, roots.y + .2, roots.z, 14, .6, .15, .6, .01);
            return;
        }
        world.spawnParticles(ParticleTypes.FLAME, roots.x, roots.y, roots.z, 24, .65, .25, .65, .05);
        if (target != null && target.isAlive() && target.squaredDistanceTo(roots) <= 2.25 && canSee(target)) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 3));
            target.setOnFireFor(3);
        }
        roots = null;
    }

    private boolean escape(ServerWorld world) {
        if (cooldown == 0 && age % 5 == 0) {
            var threat = world.getClosestPlayer(getX(), getY(), getZ(), 5, true);
            if (threat != null && canSee(threat)) {
                Vec3d away = getPos().subtract(threat.getPos()).multiply(1,.15,1).normalize();
                for (float turn : new float[]{0, 1, -1, 1.57f, -1.57f}) {
                    Vec3d dir = away.rotateY(turn);
                    if (dir.lengthSquared() < .5 || !lavaAhead(world, dir.multiply(2))) continue;
                    destination = getPos().add(dir.multiply(5));
                    activate(90);
                    break;
                }
            }
        }
        if (abilityAge() >= duration() || destination == null) return false;
        Vec3d dir = destination.subtract(getPos()).normalize();
        if (!lavaAhead(world, dir.multiply(.7))) {
            destination = null;
            setVelocity(Vec3d.ZERO);
            return false;
        }
        setYaw((float)Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        setBodyYaw(getYaw());
        setVelocity(dir.multiply(.46));
        world.spawnParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 2, .15, .1, .15, 0);
        return true;
    }

    private boolean lavaAhead(ServerWorld world, Vec3d offset) {
        return world.getFluidState(BlockPos.ofFloored(getPos().add(offset))).isIn(FluidTags.LAVA)
            && world.isSpaceEmpty(this, getBoundingBox().offset(offset));
    }

    NetherVariants(EntityType<? extends NetherVariants> type, World world) {
        super(type, world);
    }

    private void absorbHeat(ServerWorld world) {
        if (world.getRegistryKey() != World.NETHER || getHealth() >= getMaxHealth() || age % 40 != 0) return;
        int recovery = isInLava() ? 2 : 0;
        for (var pos : BlockPos.iterateOutwards(getBlockPos(), 3, 1, 3)) {
            if (!world.isChunkLoaded(pos)) continue;
            var state = world.getBlockState(pos);
            if (!state.isOf(Blocks.CRIMSON_FUNGUS) && !state.isOf(Blocks.WARPED_FUNGUS)) continue;
            recovery++;
            world.spawnParticles(state.isOf(Blocks.WARPED_FUNGUS) ? ParticleTypes.WARPED_SPORE : ParticleTypes.CRIMSON_SPORE,
                pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5, 8, .2, .2, .2, .02);
            break;
        }
        if (recovery > 0) {
            heal(recovery);
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getBodyY(.5), getZ(), 5, .45, .6, .45, .02);
        }
    }

    private static boolean isNylium(net.minecraft.block.BlockState state) {
        return state.isOf(Blocks.CRIMSON_NYLIUM) || state.isOf(Blocks.WARPED_NYLIUM);
    }

    private boolean fish() {
        return isLavaFish(CreatureCatalog.TYPES.get(getType()).name());
    }

    static boolean isLavaFish(String name) {
        return name.equals("magma_silex") || name.equals("cephignis");
    }

    static void register(EntityType<NetherVariants> type, boolean fish) {
        SpawnRestriction.register(type, fish ? SpawnLocationTypes.IN_LAVA : SpawnLocationTypes.ON_GROUND,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (entity, world, reason, pos, random) ->
                fish ? world.getFluidState(pos).isIn(FluidTags.LAVA) && world.getFluidState(pos.down()).isIn(FluidTags.LAVA)
                     : isNylium(world.getBlockState(pos.down())));
        BiomeModifications.addSpawn(fish ? BiomeSelectors.foundInTheNether() : BiomeSelectors.includeByKey(BiomeKeys.CRIMSON_FOREST, BiomeKeys.WARPED_FOREST),
            SpawnGroup.CREATURE, type, fish ? 6 : 3, 1, fish ? 3 : 1);
    }

    @Override
    protected void initGoals() {
        if (fish()) return;
        goalSelector.add(1, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.add(4, new WanderAroundFarGoal(this, 1));
        targetSelector.add(1, new RevengeGoal(this));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!fish()) {
            rootTrap((ServerWorld)getWorld());
            absorbHeat((ServerWorld)getWorld());
            return;
        }
        if (!isInLava() || escape((ServerWorld)getWorld())) return;
        if (destination == null || age % 40 == 0 || horizontalCollision || squaredDistanceTo(destination) < 1) {
            BlockPos p = getBlockPos().add(random.nextInt(9)-4,random.nextInt(5)-2,random.nextInt(9)-4);
            destination = getWorld().getFluidState(p).isIn(FluidTags.LAVA) ? p.toCenterPos() : null;
        }
        if (destination != null) {
            var dir = destination.subtract(getPos()).normalize();
            setYaw((float)Math.toDegrees(Math.atan2(-dir.x, dir.z)));
            setBodyYaw(getYaw());
            setVelocity(getVelocity().multiply(.7).add(dir.multiply(.08)));
        }
    }

    @Override
    public void travel(Vec3d input) {
        if (fish() && isInLava() && isLogicalSideForUpdatingMovement()) {
            move(MovementType.SELF, getVelocity());
            setVelocity(getVelocity().multiply(.9));
        } else super.travel(input);
    }
}
