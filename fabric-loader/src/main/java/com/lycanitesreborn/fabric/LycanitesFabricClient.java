package com.lycanitesreborn.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;

public final class LycanitesFabricClient implements ClientModInitializer {
    private static void spiritTrail(Entity mob, boolean fire, double dx, double dy, double dz) {
        var world = mob.getWorld();
        var random = mob.getRandom();
        if (fire) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = mob.getWidth() * .42;
            world.addParticle(ParticleTypes.SMALL_FLAME,
                mob.getX() + radius * Math.cos(angle), mob.getBodyY(.08 + random.nextDouble() * .87),
                mob.getZ() + radius * Math.sin(angle), .012 * Math.cos(angle),
                .035 + random.nextDouble() * .055, .012 * Math.sin(angle));
        }
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < .02 || distance > 3 || mob.age < 2) return;
        int samples = Math.min(5, (int)Math.ceil(distance / .12));
        for (int i = 0; i < samples; i++) {
            double t = (i + .5) / samples;
            double x = mob.getX() - dx * t;
            double y = mob.getBodyY(.35) - dy * t;
            double z = mob.getZ() - dz * t;
            world.addParticle(fire ? ParticleTypes.FLAME : ParticleTypes.END_ROD, x, y, z,
                -dx * .08, (fire ? .023 : .004) - dy * .08, -dz * .08);
            if (i == 0) world.addParticle(fire ? ParticleTypes.SMALL_FLAME : ParticleTypes.ELECTRIC_SPARK,
                x, y, z, (random.nextDouble() - .5) * .06, .035, (random.nextDouble() - .5) * .06);
        }
    }

    @Override
    public void onInitializeClient() {
        LycanitaryInstaller.installIfIrisIsPresent();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null || client.player == null || client.world.getTime() % 2 != 0) return;
            // Particle effects never reach beyond 120 blocks (the Kraken suction radius).
            // Query the nearby entity sections instead of scanning every loaded entity.
            var playerPos = client.player.getPos();
            var nearby = new Box(playerPos, playerPos).expand(120);
            for (Entity entity : client.world.getEntitiesByClass(Entity.class, nearby, Entity::isAlive)) {
                double dx = entity.getX() - entity.lastRenderX;
                double dz = entity.getZ() - entity.lastRenderZ;
                if (entity.isInvisible()) continue;
                if (entity instanceof KrakenEntity kraken) {
                    if (kraken.squaredDistanceTo(client.player) <= 14400 && kraken.age >= 20)
                        krakenSuctionParticles(client, kraken);
                    continue;
                }
                if (entity.squaredDistanceTo(client.player) > 1024) continue;
                var species = CreatureCatalog.TYPES.get(entity.getType());
                if (species != null && species.name().equals("naxiris")) {
                    NaxirisFlight.update(entity, dx, entity.getY() - entity.lastRenderY, dz);
                    continue;
                }
                if (species != null && switch (species.name()) {
                    case "grigori", "grell", "balayang", "afrit", "epion", "nymph", "pixen", "vespid", "vespidqueen", "reaper", "banshee", "eechetik", "sylph", "wraith", "tremor", "spectre", "malwrath", "geist", "xaphan", "reiver", "zephyr", "jengu", "lava_jengu", "void_vapula", "void_darkling" -> true;
                    default -> false;
                }) {
                    double dy = entity.getY() - entity.lastRenderY;
                    if (dx * dx + dy * dy + dz * dz < .0009 || entity.squaredDistanceTo(client.player) > 1024) continue;
                    var trail = switch (species.name()) {
                        case "nymph" -> entity.age % 6 == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.GLOW;
                        case "pixen" -> ParticleTypes.ENCHANT;
                        case "epion" -> ParticleTypes.CRIMSON_SPORE;
                        case "balayang" -> ParticleTypes.ASH;
                        case "grigori" -> ParticleTypes.CRIMSON_SPORE;
                        case "grell" -> entity.age % 6 == 0 ? ParticleTypes.DRIPPING_LAVA : ParticleTypes.CRIMSON_SPORE;
                        case "afrit" -> entity.age % 6 == 0 ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME;
                        case "vespid" -> ParticleTypes.FALLING_NECTAR;
                        case "vespidqueen" -> entity.age % 6 == 0 ? ParticleTypes.GLOW : ParticleTypes.FALLING_NECTAR;
                        case "reaper" -> entity.age % 8 == 0 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.SMOKE;
                        case "banshee" -> entity.age % 6 == 0 ? ParticleTypes.SOUL : ParticleTypes.WHITE_ASH;
                        case "eechetik" -> ParticleTypes.WITCH;
                        case "sylph" -> ParticleTypes.END_ROD;
                        case "wraith" -> entity.age % 6 == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME;
                        case "tremor" -> entity.age % 6 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.ASH;
                        case "spectre" -> ParticleTypes.REVERSE_PORTAL;
                        case "malwrath" -> entity.age % 8 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE;
                        case "geist" -> ParticleTypes.SOUL;
                        case "xaphan" -> ParticleTypes.ITEM_SLIME;
                        case "reiver" -> ParticleTypes.SNOWFLAKE;
                        case "zephyr" -> entity.age % 8 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD;
                        case "lava_jengu" -> ParticleTypes.SMALL_FLAME;
                        case "void_vapula", "void_darkling" -> ParticleTypes.PORTAL;
                        default -> entity.isTouchingWater() ? ParticleTypes.BUBBLE : ParticleTypes.SPLASH;
                    };
                    client.world.addParticle(trail, entity.getX() - dx, entity.getBodyY(.25),
                        entity.getZ() - dz, -.25 * dx, .025 - .2 * dy, -.25 * dz);
                    continue;
                }
                if (species != null && (species.name().equals("cinder") || species.name().equals("wisp"))) {
                    if (entity.squaredDistanceTo(client.player) < 32 * 32)
                        spiritTrail(entity, species.name().equals("cinder"), dx, entity.getY() - entity.lastRenderY, dz);
                    continue;
                }
                double vertical = entity.getY() - entity.lastRenderY;
                if (dx * dx + dz * dz + vertical * vertical < 0.0009) continue;
                Identifier id = net.minecraft.registry.Registries.ENTITY_TYPE.getId(entity.getType());
                if (!LycanitesFabric.MOD_ID.equals(id.getNamespace())) continue;
                var random = entity.getRandom();
                double x = entity.getX() + (random.nextDouble() - .5) * entity.getWidth();
                double y = entity.getY() + .15 + random.nextDouble() * Math.min(.6, entity.getHeight() * .35);
                double z = entity.getZ() + (random.nextDouble() - .5) * entity.getWidth();
                boolean takeoff = !entity.isOnGround() && entity.getVelocity().y > .08
                    && entity.age < 8;
                switch (id.getPath()) {
                    case "aegis" -> {
                        if (random.nextInt(3) == 0) client.world.addParticle(ParticleTypes.GLOW,
                            x - dx, entity.getBodyY(.52), z - dz, -.15 * dx, .015, -.15 * dz);
                    }
                    case "zoataur", "jouste", "joustealpha" -> {
                        boolean heavy = id.getPath().equals("zoataur");
                        int stride = heavy ? 10 : 4;
                        int tick = entity.age + entity.getId();
                        if (!entity.isOnGround() || tick % stride != 0) continue;
                        double yaw = Math.toRadians(entity.getBodyYaw());
                        double side = (tick / stride % 2 == 0 ? 1 : -1) * entity.getHeight() * (heavy ? .43 : .32);
                        double back = entity.getHeight() * (heavy ? .35 : .30);
                        double footX = entity.getX() + back * Math.sin(yaw) + side * Math.cos(yaw);
                        double footZ = entity.getZ() - back * Math.cos(yaw) + side * Math.sin(yaw);
                        var pos = net.minecraft.util.math.BlockPos.ofFloored(footX, entity.getY() - .05, footZ);
                        var ground = client.world.getBlockState(pos);
                        if (ground.isSolidBlock(client.world, pos))
                            client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                                footX, entity.getY() + .04, footZ, -.25 * dx, .06, -.25 * dz);
                    }
                    case "yale" -> {
                        if (!entity.isOnGround() || entity.age % 13 != 0) continue;
                        double yaw = Math.toRadians(entity.getBodyYaw());
                        double side = (entity.age / 13 % 2 == 0 ? 1 : -1) * entity.getHeight() * .22;
                        double reach = entity.getHeight() * 1.12;
                        double footX = entity.getX() - reach * Math.sin(yaw) + side * Math.cos(yaw);
                        double footZ = entity.getZ() + reach * Math.cos(yaw) + side * Math.sin(yaw);
                        var pos = net.minecraft.util.math.BlockPos.ofFloored(footX, entity.getY() - .05, footZ);
                        var ground = client.world.getBlockState(pos);
                        if (ground.isSolidBlock(client.world, pos))
                            client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                                footX, entity.getY() + .04, footZ, -.15 * dx, .04, -.15 * dz);
                    }
                    case "lacedon" -> {
                        if (entity.isSubmergedInWater() && random.nextInt(3) == 0) {
                            client.world.addParticle(ParticleTypes.BUBBLE, x, entity.getBodyY(.75), z,
                                -.18 * dx, .04, -.18 * dz);
                        }
                    }
                    case "sutiramu", "erepede", "calpod", "gorgomite", "eyewig", "krake" -> {
                        if (entity.isOnGround() && random.nextInt(3) == 0) {
                            var ground = client.world.getBlockState(entity.getBlockPos().down());
                            if (!ground.isAir() && ground.getFluidState().isEmpty()) {
                                client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                                    x, entity.getY() + .06, z, -.22 * dx, .045, -.22 * dz);
                            }
                        }
                    }
                    case "salamander" -> {
                        if (!entity.isTouchingWater() && random.nextInt(3) == 0) {
                            double yaw = Math.toRadians(entity.getBodyYaw());
                            double trail = entity.getWidth() * .85;
                            client.world.addParticle(ParticleTypes.SMALL_FLAME,
                                x + trail * Math.sin(yaw), entity.getBodyY(.52), z - trail * Math.cos(yaw),
                                -.12 * dx, .025, -.12 * dz);
                        }
                    }
                    case "wendigo" -> {
                        if (random.nextBoolean()) client.world.addParticle(ParticleTypes.SNOWFLAKE,
                            x - dx, entity.getBodyY(.72), z - dz, -.14 * dx, -.04, -.14 * dz);
                    }
                    case "maug" -> {
                        if (entity.isOnGround() && random.nextBoolean()) client.world.addParticle(
                            ParticleTypes.SNOWFLAKE, x, entity.getY() + .12, z, -.16 * dx, .04, -.16 * dz);
                    }
                    case "dawon" -> {
                        if (random.nextInt(3) == 0) client.world.addParticle(ParticleTypes.WAX_OFF,
                            x, entity.getBodyY(.75), z, -.12 * dx, .015, -.12 * dz);
                    }
                    case "chupacabra", "warg", "feradon", "barghest" -> {
                        if (!entity.isOnGround() || random.nextInt(3) != 0) continue;
                        var pos = net.minecraft.util.math.BlockPos.ofFloored(x, entity.getY() - .05, z);
                        var ground = client.world.getBlockState(pos);
                        if (ground.isSolidBlock(client.world, pos))
                            client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                                x, entity.getY() + .04, z, -.23 * dx, .045, -.23 * dz);
                    }
                    case "shade" -> {
                        if (random.nextBoolean()) client.world.addParticle(ParticleTypes.LARGE_SMOKE,
                            x - dx, entity.getBodyY(.24), z - dz, -.14 * dx, .015, -.14 * dz);
                    }
                    case "wraamon" -> {
                        if (random.nextBoolean()) client.world.addParticle(ParticleTypes.PORTAL,
                            entity.getX(), entity.getBodyY(.85), entity.getZ(), -.3 * dx, .04, -.3 * dz);
                    }
                    case "frostweaver" -> {
                        if (entity.isOnGround() && random.nextBoolean()) {
                            double yaw = Math.toRadians(entity.getBodyYaw());
                            double back = entity.getHeight() * .45;
                            client.world.addParticle(ParticleTypes.SNOWFLAKE,
                                x + back * Math.sin(yaw), entity.getBodyY(.24), z - back * Math.cos(yaw),
                                -.18 * dx, .015, -.18 * dz);
                        }
                    }
                    case "lycosa" -> {
                        if (entity.isOnGround() && random.nextBoolean()) {
                            double yaw = Math.toRadians(entity.getBodyYaw());
                            double back = entity.getHeight() * .8;
                            client.world.addParticle(ParticleTypes.ITEM_SLIME,
                                entity.getX() + back * Math.sin(yaw), entity.getY() + .06,
                                entity.getZ() - back * Math.cos(yaw), -.12 * dx, .018, -.12 * dz);
                        }
                    }
                    case "crusk", "serpix" -> {
                        if (!entity.isOnGround()) continue;
                        double yaw = Math.toRadians(entity.getBodyYaw());
                        double along = (random.nextDouble() - .5) * entity.getWidth();
                        for (int side : new int[]{-1, 1}) {
                            double offset = side * entity.getHeight() * .46;
                            double px = entity.getX() + along * Math.sin(yaw) + offset * Math.cos(yaw);
                            double pz = entity.getZ() - along * Math.cos(yaw) + offset * Math.sin(yaw);
                            if (id.getPath().equals("serpix")) {
                                client.world.addParticle(ParticleTypes.SNOWFLAKE, px, entity.getY() + .12, pz,
                                    offset * .06 * Math.cos(yaw) - dx * .2, .045, offset * .06 * Math.sin(yaw) - dz * .2);
                                continue;
                            }
                            var pos = net.minecraft.util.math.BlockPos.ofFloored(px, entity.getY() - .05, pz);
                            var ground = client.world.getBlockState(pos);
                            if (ground.isSolidBlock(client.world, pos))
                                client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                                    px, entity.getY() + .06, pz, offset * .1 * Math.cos(yaw) - dx * .2,
                                    .05, offset * .1 * Math.sin(yaw) - dz * .2);
                        }
                    }
                    case "triffid" -> {
                        if (random.nextInt(3) == 0) {
                            var particle = entity.isSubmergedInWater() ? ParticleTypes.BUBBLE : ParticleTypes.SPORE_BLOSSOM_AIR;
                            client.world.addParticle(particle, x, entity.getBodyY(.24), z, -.15 * dx, .03, -.15 * dz);
                        }
                    }
                    case "aspid" -> {
                        if (random.nextInt(3) == 0) {
                            client.world.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, x - dx, entity.getBodyY(.8), z - dz,
                                -.1 * dx, .02, -.1 * dz);
                        }
                    }
                    case "arisaur" -> {
                        if (entity.isOnGround() && random.nextInt(4) == 0) {
                            client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.getDefaultState()),
                                x, entity.getBodyY(.64), z, -.1 * dx, .01, -.1 * dz);
                        }
                    }
                    case "cephignis" -> {
                        if (!entity.isInLava()) continue;
                        double yaw = Math.toRadians(entity.getBodyYaw());
                        double wake = entity.getWidth() * .8;
                        client.world.addParticle(random.nextInt(5) == 0 ? ParticleTypes.LAVA : ParticleTypes.SMALL_FLAME,
                            entity.getX() + wake * Math.sin(yaw), entity.getBodyY(.58),
                            entity.getZ() - wake * Math.cos(yaw), -.18 * dx, .045, -.18 * dz);
                    }
                    case "skylus" -> {
                        if (!entity.isTouchingWater()) continue;
                        double yaw = Math.toRadians(entity.getBodyYaw());
                        double wake = entity.getWidth() * .72;
                        client.world.addParticle(random.nextInt(8) == 0 ? ParticleTypes.SQUID_INK : ParticleTypes.BUBBLE,
                            entity.getX() + wake * Math.sin(yaw), entity.getBodyY(.44),
                            entity.getZ() - wake * Math.cos(yaw), -.24 * dx, .015, -.24 * dz);
                    }
                    case "thresher" -> {
                        if (!entity.isTouchingWater()) continue;
                        double angle = (entity.age + entity.getId()) * .16;
                        double radius = entity.getWidth() * .43;
                        for (int side = -1; side <= 1; side += 2) {
                            double rx = side * Math.cos(angle);
                            double rz = side * Math.sin(angle);
                            client.world.addParticle(ParticleTypes.BUBBLE,
                                entity.getX() + radius * rx, entity.getBodyY(.15), entity.getZ() + radius * rz,
                                -.12 * rz - .2 * dx, .04, .12 * rx - .2 * dz);
                        }
                    }
                    case "ioray" -> {
                        if (entity.isTouchingWater()) client.world.addParticle(
                            random.nextInt(5) == 0 ? ParticleTypes.GLOW : ParticleTypes.BUBBLE,
                            x - dx, entity.getBodyY(.42), z - dz, -.24 * dx, .025, -.24 * dz);
                    }
                    case "ika" -> {
                        if (entity.isTouchingWater()) {
                            if ((entity.age + entity.getId()) % 18 >= 2) continue;
                            double yaw = Math.toRadians(entity.getBodyYaw());
                            for (int side : new int[]{-1, 1}) {
                                client.world.addParticle(ParticleTypes.BUBBLE,
                                    entity.getX() + side * .53 * Math.cos(yaw), entity.getBodyY(.24),
                                    entity.getZ() + side * .53 * Math.sin(yaw), -.24 * dx, .03, -.24 * dz);
                            }
                        } else if (entity.isOnGround() && random.nextInt(3) == 0) {
                            var floor = client.world.getBlockState(entity.getBlockPos().down());
                            if (!floor.isAir()) client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, floor),
                                x, entity.getY()+.04, z, -dx*.18, .015, -dz*.18);
                        }
                    }
                    case "abaia", "abtu", "roa" -> {
                        if (id.getPath().equals("abaia") && entity.isTouchingWater()
                                && (entity.age + entity.getId()) % 24 < 4) {
                            double yaw = Math.toRadians(entity.getBodyYaw());
                            double side = random.nextBoolean() ? .22 : -.22;
                            for (int step = 0; step < 5; step++) {
                                double along = step * .47 - .55;
                                client.world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                                    entity.getX() + along * Math.sin(yaw) + side * Math.cos(yaw),
                                    entity.getBodyY(.44 + random.nextDouble() * .18),
                                    entity.getZ() - along * Math.cos(yaw) + side * Math.sin(yaw),
                                    .04 * Math.cos(yaw), .025, .04 * Math.sin(yaw));
                            }
                        }
                        if (entity.isTouchingWater() && entity.squaredDistanceTo(client.player) < 576)
                            client.world.addParticle(ParticleTypes.BUBBLE, x - dx, y, z - dz, -dx*.24, .025, -dz*.24);
                    }
                    case "necrovore" -> {
                        if (entity.isOnGround() && random.nextInt(3) != 0) {
                            client.world.addParticle(ParticleTypes.CRIMSON_SPORE, x, entity.getY()+.08, z,
                                -dx*.18+(random.nextDouble()-.5)*.02, .012, -dz*.18+(random.nextDouble()-.5)*.02);
                            if (random.nextInt(4)==0) client.world.addParticle(ParticleTypes.ASH, x, y, z,
                                -dx*.12, .018, -dz*.12);
                        }
                    }
                    case "trite" -> {
                        if (entity.isOnGround() && random.nextInt(3) == 0 && entity.squaredDistanceTo(client.player) < 576)
                            client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, client.world.getBlockState(entity.getBlockPos().down())),
                                x, entity.getY() + .04, z, -dx * .25, .02, -dz * .25);
                    }
                    case "darkling" -> {
                        if (entity.isOnGround() && random.nextInt(3) == 0 && entity.squaredDistanceTo(client.player) < 576)
                            client.world.addParticle(ParticleTypes.SMOKE, x - dx, entity.getY() + .04, z - dz,
                                -dx * .12, .008, -dz * .12);
                    }
                    case "vapula" -> client.world.addParticle(ParticleTypes.GLOW,
                        x - dx, y + .55, z - dz, -dx * .16, .025, -dz * .16);
                    case "geonach" -> client.world.addParticle(
                        new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.TUFF.getDefaultState()),
                        x, y, z, -dx * .3, -.04, -dz * .3);
                    case "spriggan" -> client.world.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z,
                        (random.nextDouble()-.5)*.035, .025+random.nextDouble()*.035, (random.nextDouble()-.5)*.035);
                    case "grue" -> {
                        if (random.nextInt(3)==0) client.world.addParticle(ParticleTypes.SMOKE, x, y, z,
                            (random.nextDouble()-.5)*.015, .015, (random.nextDouble()-.5)*.015);
                    }
                    case "silex" -> {
                        client.world.addParticle(ParticleTypes.BUBBLE, x, y, z, -dx*.35, .012, -dz*.35);
                        if (random.nextInt(3)==0) client.world.addParticle(ParticleTypes.END_ROD, x, y, z, 0, .018, 0);
                    }
                    case "maka", "makaalpha" -> {
                        if (entity.isOnGround() && random.nextBoolean())
                            client.world.addParticle(ParticleTypes.WHITE_ASH, x, entity.getY()+.04, z,
                                (random.nextDouble()-.5)*.045, .008, (random.nextDouble()-.5)*.045);
                    }
                    case "uvaraptor", "ventoraptor" -> {
                        if (entity.isTouchingWater()) continue;
                        if (!entity.isOnGround() && vertical > .08 && random.nextBoolean()) {
                            var feather = new net.minecraft.particle.ItemStackParticleEffect(ParticleTypes.ITEM,
                                new net.minecraft.item.ItemStack(net.minecraft.item.Items.FEATHER));
                            client.world.addParticle(feather, x, entity.getBodyY(.58), z, -dx*.24, -.04, -dz*.24);
                        } else if (dx*dx + dz*dz > .01 && random.nextInt(3) == 0) {
                            client.world.addParticle(ParticleTypes.CLOUD, x - dx, entity.getBodyY(.12), z - dz,
                                -.12 * dx, .01, -.12 * dz);
                        }
                    }
                    case "remobra" -> {
                        if (random.nextInt(4) == 0) client.world.addParticle(ParticleTypes.WITCH,
                            x - dx, entity.getBodyY(.55), z - dz, -.12 * dx, .015, -.12 * dz);
                    }
                    case "roc", "raiko" -> {
                        boolean rising = id.getPath().equals("raiko") ? !entity.isOnGround() && vertical > .08 : takeoff;
                        if (rising && random.nextInt(3) == 0) {
                            var feather = new net.minecraft.particle.ItemStackParticleEffect(ParticleTypes.ITEM,
                                new net.minecraft.item.ItemStack(net.minecraft.item.Items.FEATHER));
                            client.world.addParticle(feather, x, y, z, -dx*.22, -.035-random.nextDouble()*.04, -dz*.22);
                        }
                        client.world.addParticle(ParticleTypes.CLOUD, x, y, z, -dx*.08, .01, -dz*.08);
                    }
                    case "nether_spriggan", "magma_silex" -> client.world.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0, .02, 0);
                    case "void_morock", "void_aegis" -> client.world.addParticle(ParticleTypes.PORTAL, x, y, z, -dx, .04, -dz);
                    default -> {
                        if (species == null || random.nextInt(3) != 0) continue;
                        if (entity.isTouchingWater()) {
                            client.world.addParticle(ParticleTypes.BUBBLE, x, y, z, -dx*.2, .02, -dz*.2);
                        } else if (entity.isOnGround()) {
                            var floor = client.world.getBlockState(entity.getBlockPos().down());
                            if (!floor.isAir()) client.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, floor),
                                x, entity.getY()+.04, z, -dx*.18, .015, -dz*.18);
                        } else if ("air".equals(species.motion())) {
                            client.world.addParticle(ParticleTypes.CLOUD, x, y, z, -dx*.08, .01, -dz*.08);
                        }
                    }
                    case "morock" -> {
                        if (random.nextInt(3)==0) client.world.addParticle(ParticleTypes.PORTAL, x, y, z,
                            -dx*.15, .02, -dz*.15);
                        client.world.addParticle(ParticleTypes.DRAGON_BREATH, x, y, z, 0, .01, 0);
                    }
                }
            }
        });
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()
                && Boolean.getBoolean("lycanites.verifyCreatures")) {
            var started = new java.util.concurrent.atomic.AtomicBoolean();
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (client.getOverlay() == null && client.currentScreen != null && started.compareAndSet(false, true)) {
                    CreatureSmoke.run(client);
                }
            });
        }
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()
                && Boolean.getBoolean("lycanites.verifyKraken")) KrakenSmoke.register();
        register(LycanitesFabric.SPRIGGAN, "spriggan", "hover", 40, 0.4f);
        register(LycanitesFabric.GRUE, "grue", "lurk", 35, 0.5f);
        register(LycanitesFabric.SILEX, "silex", "swim", 15, 0.3f);
        register(KrakenEncounter.KRAKEN, "kraken_reborn", "kraken_reborn", "swim", 20, 0, false);
        register(KrakenEncounter.HEART, "kraken_heart_reborn", "kraken_heart_reborn", "swim", 25, 1, false);
        CreatureCatalog.TYPES.forEach((type, spec) -> {
            String texture = spec.custom() ? spec.model() : spec.name();
            int height = switch (spec.model()) {
                case "spriggan_royal_glow" -> 39;
                case "grue_royal" -> 42;
                case "silex_royal" -> 17;
                case "magma_silex" -> 15;
                case "nether_spriggan" -> 39;
                case "morock_reborn", "void_morock" -> 29;
                case "aegis_reborn", "void_aegis" -> 27;
                case "argus_reborn" -> 29;
                case "darkling_reborn", "void_darkling" -> 22;
                case "abtu_reborn" -> 26;
                case "abaia_reborn" -> 22;
                case "ika_reborn" -> 23;
                case "remobra_reborn" -> 26;
                case "sutiramu_reborn" -> 49;
                case "erepede_reborn" -> 32;
                case "calpod_reborn" -> 25;
                case "gorgomite_reborn" -> 15;
                case "eyewig_reborn" -> 20;
                case "lacedon_reborn" -> 36;
                case "krake_reborn" -> 46;
                case "salamander_reborn" -> 18;
                case "wendigo_reborn" -> 91;
                case "raiko_reborn", "maug_reborn" -> 37;
                case "dawon_reborn" -> 35;
                case "chupacabra_reborn" -> 31;
                case "warg_reborn" -> 36;
                case "feradon_reborn" -> 40;
                case "barghest_reborn" -> 26;
                case "shade_reborn" -> 64;
                case "wraamon_reborn" -> 20;
                case "frostweaver_reborn" -> 25;
                case "lycosa_reborn" -> 22;
                case "serpix_reborn" -> 23;
                case "crusk_reborn" -> 30;
                case "triffid_reborn" -> 68;
                case "uvaraptor_reborn" -> 43;
                case "ventoraptor_reborn" -> 41;
                case "zoataur_reborn" -> 68;
                case "jouste_reborn", "joustealpha_reborn" -> 53;
                case "yale_reborn" -> 50;
                case "aspid_reborn" -> 58;
                case "arisaur_reborn" -> 70;
                case "cephignis_reborn" -> 20;
                case "skylus_reborn" -> 39;
                case "ent_reborn", "treant_reborn" -> 37;
                case "bobeko_reborn" -> 21;
                case "arix_reborn" -> 24;
                case "kobold_reborn" -> 24;
                case "troll_reborn" -> 35;
                case "ghoul_reborn" -> 24;
                case "wildkin_reborn" -> 38;
                case "geken_reborn" -> 34;
                case "herma_reborn" -> 21;
                case "ningen_reborn" -> 32;
                case "jabberwock_reborn" -> 44;
                case "cockatrice_reborn" -> 35;
                case "amalgalich_reborn" -> 54;
                case "rahovart_reborn" -> 58;
                case "astaroth_reborn" -> 38;
                case "asmodeus_reborn" -> 34;
                case "apollyon_reborn" -> 43;
                case "apollyon_royal_reborn" -> 48;
                case "ostimien_reborn" -> 20;
                case "ignibus_reborn" -> 40;
                case "clink_reborn" -> 26;
                case "vorach_reborn" -> 39;
                case "umibas_reborn" -> 15;
                case "raidra_reborn" -> 33;
                case "concapede_reborn" -> 18;
                case "tpumpkyn_reborn" -> 25;
                case "behemophet_reborn" -> 46;
                case "belphegor_reborn" -> 28;
                case "cherufe_reborn", "volcan_reborn" -> 36;
                case "quetzodracl_reborn" -> 29;
                case "kathoga_reborn" -> 28;
                case "stryder_reborn" -> 44;
                case "khalk_reborn" -> 32;
                case "aglebemu_reborn" -> 22;
                case "shambler_reborn" -> 39;
                case "cryptkeeper_reborn" -> 35;
                case "ettin_reborn" -> 38;
                case "conba_reborn" -> 22;
                case "gnekk_reborn" -> 25;
                case "brucha_reborn" -> 22;
                case "naxiris_reborn" -> 52;
                case "thresher_reborn" -> 113;
                case "ioray_reborn" -> 27;
                case "roa_reborn" -> 22;
                case "vespid_reborn" -> 28;
                case "afrit_reborn" -> 47;
                case "balayang_reborn" -> 28;
                case "grell_reborn" -> 49;
                case "vespidqueen_reborn" -> 31;
                case "banshee_reborn" -> 34;
                case "geist_reborn" -> 30;
                case "necrovore_reborn", "trite_reborn" -> 23;
                default -> 32;
            };
            String movement = switch (spec.model()) {
                case "serpix_reborn", "crusk_reborn" -> "crawl";
                case "sutiramu_reborn", "erepede_reborn", "calpod_reborn", "gorgomite_reborn", "eyewig_reborn", "lacedon_reborn", "krake_reborn", "salamander_reborn", "wendigo_reborn", "raiko_reborn", "maug_reborn", "dawon_reborn", "chupacabra_reborn", "warg_reborn", "feradon_reborn", "barghest_reborn", "shade_reborn", "wraamon_reborn", "frostweaver_reborn", "lycosa_reborn", "triffid_reborn", "uvaraptor_reborn", "ventoraptor_reborn", "zoataur_reborn", "jouste_reborn", "joustealpha_reborn" -> "walk";
                case "yale_reborn", "aspid_reborn", "arisaur_reborn", "maka", "makaalpha", "darkling_reborn", "void_darkling", "trite_reborn", "necrovore_reborn" -> "walk";
                case "raidra_reborn", "naxiris_reborn", "grigori_reborn", "grell_reborn", "balayang_reborn", "afrit_reborn", "epion_reborn", "nymph_reborn", "pixen_reborn", "roc", "vespid_reborn", "vespidqueen_reborn", "reaper_reborn", "banshee_reborn", "eechetik_reborn", "sylph_reborn", "wraith_reborn", "tremor_reborn", "spectre_reborn" -> "fly";
                case "amalgalich_reborn", "rahovart_reborn", "astaroth_reborn", "asmodeus_reborn", "apollyon_reborn", "apollyon_royal_reborn", "ostimien_reborn", "ignibus_reborn", "clink_reborn", "vorach_reborn", "umibas_reborn", "concapede_reborn", "tpumpkyn_reborn", "behemophet_reborn", "belphegor_reborn", "cherufe_reborn", "volcan_reborn", "cockatrice_reborn", "quetzodracl_reborn" -> "walk";
                case "jabberwock_reborn", "kathoga_reborn", "ningen_reborn", "stryder_reborn", "herma_reborn", "khalk_reborn", "geken_reborn", "aglebemu_reborn", "wildkin_reborn", "shambler_reborn", "ghoul_reborn", "cryptkeeper_reborn", "troll_reborn", "ettin_reborn", "kobold_reborn", "conba_reborn", "arix_reborn", "gnekk_reborn", "bobeko_reborn", "brucha_reborn", "ent_reborn", "treant_reborn", "malwrath_reborn" -> "walk";
                case "spriggan_royal_glow" -> "hover";
                case "grue_royal" -> "lurk";
                case "silex_royal", "skylus_reborn", "thresher_reborn", "ioray_reborn", "ika_reborn", "abaia_reborn", "abtu_reborn", "roa_reborn" -> "swim";
                default -> spec.motion();
            };
            register(type, texture, spec.model(), movement, height, Math.min(2, spec.width()*.5f), !spec.custom());
        });
    }

    private static <T extends MobEntity> void register(EntityType<T> type, String name,
                                                       String movement, int height, float shadow) {
        register(type, name+"_wild", name+"_wild", movement, height, shadow, false);
    }

    private static <T extends MobEntity> void register(EntityType<T> type, String image, String model,
            String movement, int height, float shadow, boolean legacy) {
        Identifier texture = Identifier.of(LycanitesFabric.MOD_ID, "textures/entity/" + image + ".png");
        EntityRendererRegistry.register(type, context ->
            new MobEntityRenderer<T, WildModel<T>>(context, new WildModel<>(model, movement, height, legacy), shadow) {
                @Override
                public Identifier getTexture(T entity) {
                    return texture;
                }
            });
    }

    private static void krakenSuctionParticles(net.minecraft.client.MinecraftClient client, KrakenEntity kraken) {
        var random=kraken.getRandom();
        var forward=kraken.getRotationVec(1).normalize();
        var right=new net.minecraft.util.math.Vec3d(-forward.z,0,forward.x).normalize();
        var mouth=kraken.getPos().add(forward.multiply(KrakenMaw.OFFSET)).add(0,KrakenMaw.SUBMERGED,0);
        int count=kraken.age<KrakenMaw.EMERGE_TICKS?3:5;
        for(int i=0;i<count;i++) {
            double distance=10+random.nextDouble()*42;
            var start=mouth.add(forward.multiply(distance))
                .add(right.multiply((random.nextDouble()-.5)*16))
                .add(0,(random.nextDouble()-.5)*10,0);
            var flow=mouth.subtract(start).normalize().multiply(.22+random.nextDouble()*.16);
            client.world.addParticle(ParticleTypes.CLOUD,start.x,start.y,start.z,
                flow.x+(random.nextDouble()-.5)*.045,flow.y+(random.nextDouble()-.5)*.045,
                flow.z+(random.nextDouble()-.5)*.045);
            if(i%3==0) client.world.addParticle(ParticleTypes.SPLASH,mouth.x+(random.nextDouble()-.5)*3,
                mouth.y,mouth.z+(random.nextDouble()-.5)*3,flow.x*.4,.04,flow.z*.4);
        }
    }
}
