package com.lycanitesreborn.fabric;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

final class CreatureCatalog {
    record Species(String name, String model, boolean custom, String motion, boolean passive,
                   float width, float height, double health, double armor, double speed,
                   double damage, int shell, int spots) {}

    static final Map<EntityType<? extends PathAwareEntity>, Species> TYPES = new LinkedHashMap<>();

    static void register() {
        try (var reader = new InputStreamReader(CreatureCatalog.class.getResourceAsStream("/lycanites-creatures.json"),
                                               StandardCharsets.UTF_8)) {
            for (Species spec : new Gson().fromJson(reader, Species[].class)) {
                if (spec.name.equals("void_morock") || spec.name.equals("lava_jengu") || spec.name.equals("void_vapula")) {
                    register(spec, SpawnGroup.MONSTER, Airborne::new);
                    continue;
                }
                if (spec.name.equals("void_aegis")) {
                    register(spec, SpawnGroup.MONSTER, VoidAegisEntity::new);
                    continue;
                }
                if (spec.name.equals("nether_spriggan") || NetherVariants.isLavaFish(spec.name)) {
                    NetherVariants.register(register(spec, SpawnGroup.CREATURE, NetherVariants::new), NetherVariants.isLavaFish(spec.name));
                    continue;
                }
                if (spec.name.equals("cinder")) {
                    register(spec, SpawnGroup.MONSTER, CinderEntity::new);
                    continue;
                }
                if (spec.name.equals("maug")) {
                    register(spec, SpawnGroup.MONSTER, Maug::new);
                    continue;
                }
                if (spec.name.equals("dawon")) {
                    register(spec, SpawnGroup.MONSTER, Dawon::new);
                    continue;
                }
                if (spec.name.equals("chupacabra")) {
                    register(spec, SpawnGroup.MONSTER, Chupacabra::new);
                    continue;
                }
                switch (spec.motion) {
                    case "water" -> register(spec, SpawnGroup.WATER_CREATURE, Aquatic::new);
                    case "air" -> register(spec, SpawnGroup.CREATURE, Airborne::new);
                    default -> register(spec, spec.passive ? SpawnGroup.CREATURE : SpawnGroup.MONSTER, Ground::new);
                }
            }
            EndCityGuards.register();
            AncientCityDungeon.register();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static <T extends PathAwareEntity> EntityType<T> register(Species spec, SpawnGroup group, EntityType.EntityFactory<T> factory) {
        var builder = FabricEntityTypeBuilder.create(group, factory);
        if (spec.name.equals("lava_jengu") || spec.name.equals("nether_spriggan") || NetherVariants.isLavaFish(spec.name) || spec.name.equals("cinder")) builder.fireImmune();
        var type = Registry.register(Registries.ENTITY_TYPE, Identifier.of(LycanitesFabric.MOD_ID, spec.name),
            builder.dimensions(EntityDimensions.fixed(spec.width, spec.height))
                .trackRangeBlocks(80).build());
        TYPES.put(type, spec);
        var stats = PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, Math.min(1024, spec.health))
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, spec.speed)
            .add(EntityAttributes.GENERIC_ARMOR, spec.armor)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, spec.damage);
        if (spec.motion.equals("air")) stats.add(EntityAttributes.GENERIC_FLYING_SPEED, spec.speed);
        FabricDefaultAttributeRegistry.register(type, stats);
        Registry.register(Registries.ITEM, Identifier.of(LycanitesFabric.MOD_ID, spec.name + "_spawn_egg"),
            new SpawnEggItem(type, spec.shell, spec.spots, new Item.Settings()));
        return type;
    }

    private static class Ground extends PathAwareEntity {
        Ground(EntityType<? extends Ground> type, World world) { super(type, world); }

        @Override
        protected void initGoals() {
            var spec = TYPES.get(getType());
            if (!spec.passive || spec.name.equals("aegis")) {
                goalSelector.add(2, new MeleeAttackGoal(this, 1, false));
                CreatureTargets.register(this, targetSelector, spec.name);
                if (!spec.passive) targetSelector.add(1, new RevengeGoal(this));
            }
            if (spec.passive && !(this instanceof Airborne)) goalSelector.add(1, new EscapeDangerGoal(this, 1.3));
            goalSelector.add(0, new SwimGoal(this));
            goalSelector.add(7, this instanceof Airborne ? new FlyGoal(this, 1) : new WanderAroundFarGoal(this, 1));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8));
        }
    }

    private static final class Maug extends Ground {
        private int leapTicks;
        private boolean airborne;

        Maug(EntityType<? extends Maug> type, World world) { super(type, world); }

        @Override
        protected void initGoals() {
            super.initGoals();
            goalSelector.add(1, new PounceAtTargetGoal(this, .5f) {
                @Override
                public void start() {
                    super.start();
                    leapTicks = 40;
                    airborne = false;
                }
            });
        }

        @Override
        public void tick() {
            super.tick();
            if (getWorld().isClient || leapTicks == 0) return;
            leapTicks--;
            if (isTouchingWater() || isInLava() || hasVehicle()) {
                leapTicks = 0;
            } else if (!isOnGround()) {
                airborne = true;
            } else if (airborne) {
                leapTicks = 0;
                for (LivingEntity nearby : getWorld().getEntitiesByClass(LivingEntity.class,
                        getBoundingBox().expand(4), other -> other != this && other.isAlive()
                            && other.getType() != getType() && !hasPassenger(other)
                            && !isTeammate(other) && canTarget(other) && squaredDistanceTo(other) <= 16)) {
                    nearby.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                        net.minecraft.entity.effect.StatusEffects.SLOWNESS, 200, 0), this);
                }
            }
        }
    }

    private static final class Dawon extends Ground {
        Dawon(EntityType<? extends Dawon> type, World world) { super(type, world); }

        @Override
        protected void initGoals() {
            super.initGoals();
            goalSelector.add(1, new PounceAtTargetGoal(this, .42f));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity prey && !getWorld().isClient) {
                prey.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.SLOWNESS, 40, 0), this);
            }
            return hit;
        }
    }

    private static final class Chupacabra extends Ground {
        Chupacabra(EntityType<? extends Chupacabra> type, World world) { super(type, world); }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity && !getWorld().isClient) {
                heal(Math.max(1f, (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) / 2f));
            }
            return hit;
        }
    }

    private static final class Airborne extends Ground {
        Airborne(EntityType<? extends Airborne> type, World world) {
            super(type, world);
            moveControl = new FlightMoveControl(this, 20, true);
            setNoGravity(true);
        }

        @Override
        protected EntityNavigation createNavigation(World world) { return new BirdNavigation(this, world); }
    }

    private static final class Aquatic extends SilexEntity {
        Aquatic(EntityType<? extends Aquatic> type, World world) { super(type, world); }

        @Override
        protected void initGoals() {
            super.initGoals();
            if (!TYPES.get(getType()).passive) {
                goalSelector.add(0, new MeleeAttackGoal(this, 1, false));
                CreatureTargets.register(this, targetSelector, TYPES.get(getType()).name());
                targetSelector.add(1, new RevengeGoal(this));
            }
        }
    }
}
