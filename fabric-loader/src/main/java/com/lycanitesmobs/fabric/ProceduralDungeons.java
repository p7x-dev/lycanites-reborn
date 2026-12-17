package com.lycanitesmobs.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.PersistentState;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import java.util.HashSet;
import java.util.Set;

/** Seeded small encounter layouts placed while players explore each dimension. */
final class ProceduralDungeons extends PersistentState {
    private static final Type<ProceduralDungeons> TYPE = new Type<>(ProceduralDungeons::new, ProceduralDungeons::read, null);
    private final Set<Long> sites = new HashSet<>();
    private static ProceduralDungeons read(NbtCompound n, RegistryWrapper.WrapperLookup l) {
        var s = new ProceduralDungeons(); for (long p : n.getLongArray("Sites")) s.sites.add(p); return s;
    }
    @Override public NbtCompound writeNbt(NbtCompound n, RegistryWrapper.WrapperLookup l) {
        n.putLongArray("Sites", sites.stream().mapToLong(Long::longValue).toArray()); return n;
    }
    static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->{
            if(!(entity instanceof PathAwareEntity boss)||!boss.getCommandTags().contains("lc.random.boss")) return;
            if(!(boss.getWorld() instanceof ServerWorld world)) return;
            String table=world.getRegistryKey()==World.END?"bosses/procedural_end":world.getRegistryKey()==World.NETHER?"bosses/procedural_nether":"bosses/procedural_overworld";
            DungeonLoot.drop(world,boss,source,table);
        });
        ServerTickEvents.END_WORLD_TICK.register(w -> {
            if (!(w instanceof ServerWorld world) || world.getTime()%200!=0 || world.getDifficulty()==Difficulty.PEACEFUL) return;
            var state=world.getPersistentStateManager().getOrCreate(TYPE,"lycanites_random_dungeons");
            for(var p:world.getPlayers()) {
                if(p.isCreative()||p.isSpectator()||world.random.nextInt(8)!=0) continue;
                var d=world.getRegistryKey()==World.END?Blocks.END_STONE_BRICKS:world.getRegistryKey()==World.NETHER?Blocks.BLACKSTONE:Blocks.DEEPSLATE_BRICKS;
                var pos=p.getBlockPos().add(world.random.nextInt(65)+112,0,world.random.nextInt(65)+112);
                if(world.random.nextBoolean()) pos=p.getBlockPos().add(- (pos.getX()-p.getBlockX()),0,pos.getZ()-p.getBlockZ());
                if(!world.isChunkLoaded(pos)||!world.getWorldBorder().contains(pos)||overlapsStructure(world,pos)) continue;
                String biome = world.getBiome(pos).getKey().map(key -> key.getValue().getPath()).orElse("plains");
                var theme = palette(world.getRegistryKey(), biome);
                int y=world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING,pos.getX(),pos.getZ());
                pos=new BlockPos(pos.getX(),y,pos.getZ());
                long key=pos.withY(0).asLong(); if(state.sites.contains(key)) continue;
                build(world,pos,theme.wall,theme.floor,theme.mobs,theme.boss); state.sites.add(key); state.markDirty(); break;
            }
        });
    }
    private static boolean overlapsStructure(ServerWorld world, BlockPos center) {
        for (int dx : new int[]{-48,-24,0,24,48}) for (int dz : new int[]{-48,-24,0,24,48}) {
            var sample=center.add(dx,0,dz);
            if (!world.isChunkLoaded(sample) || world.getChunk(sample).getInhabitedTime() > 0) return true;
            var start=world.getStructureAccessor().getStructureContaining(sample, entry -> true);
            if (start.hasChildren()) return true;
        }
        return false;
    }
    private record Palette(Block wall, Block floor, String[] mobs, String boss) {}
    private static Palette palette(net.minecraft.registry.RegistryKey<World> dimension, String biome) {
        if (dimension == World.END) return new Palette(Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS,
            new String[]{"void_aegis","void_morock","grue"}, "apollyon");
        if (dimension == World.NETHER) return new Palette(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE,
            new String[]{"khalk","cinder","rahovart"}, "rahovart");
        if (biome.contains("desert") || biome.contains("badlands")) return new Palette(Blocks.CUT_SANDSTONE,
            Blocks.SMOOTH_SANDSTONE, new String[]{"aspid","maug","grue"}, "amalgalich");
        if (biome.contains("snow") || biome.contains("frozen")) return new Palette(Blocks.PACKED_ICE,
            Blocks.BLUE_ICE, new String[]{"wendigo","wraith","grue"}, "amalgalich");
        if (biome.contains("swamp") || biome.contains("mangrove")) return new Palette(Blocks.MOSSY_STONE_BRICKS,
            Blocks.MUD_BRICKS, new String[]{"aspid","chupacabra","spriggan"}, "amalgalich");
        if (biome.contains("ocean") || biome.contains("river")) return new Palette(Blocks.PRISMARINE_BRICKS,
            Blocks.DARK_PRISMARINE, new String[]{"abaia","silex","grue"}, "amalgalich");
        if (biome.contains("jungle") || biome.contains("forest")) return new Palette(Blocks.MOSSY_STONE_BRICKS,
            Blocks.MOSS_BLOCK, new String[]{"spriggan","chupacabra","maug"}, "amalgalich");
        return new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE,
            new String[]{"grue","maug","cinder"}, "amalgalich");
    }
    private static void build(ServerWorld w,BlockPos o,Block wall,Block floor,String[] mobs,String boss) {
        int floors=3+w.random.nextInt(3), radius=6;
        // A bright, partly ruined tower invites exploration. The rooms grow darker
        // on ascent and each floor has one mini-boss before the final boss.
        for(int level=0;level<floors;level++) {
            int y=level*7;
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) for(int h=0;h<=5;h++) {
                boolean edge=Math.abs(x)==radius||Math.abs(z)==radius||h==5;
                boolean shaft=x==0&&z==0;
                Block block=edge?wall:(h==0&&!shaft?floor:Blocks.AIR);
                if(level==0&&h==0&&!edge&&w.random.nextInt(10)==0) block=Blocks.CRACKED_STONE_BRICKS;
                w.setBlockState(o.add(x,y+h,z),block.getDefaultState(),Block.NOTIFY_LISTENERS);
            }
            // Stacked scaffold shaft connects all floors without a blind fall.
            for(int h=0;h<5;h++) w.setBlockState(o.add(0,y+h,0),Blocks.SCAFFOLDING.getDefaultState(),Block.NOTIFY_LISTENERS);
            // A welcoming, well-lit facade marks the entrance; later floors grow darker.
            if(level==0) {
                int doorwayZ=-radius;
                for(int lane=-1;lane<=1;lane++) for(int h=1;h<=3;h++)
                    w.setBlockState(o.add(lane,y+h,doorwayZ),Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
                for(int lane:new int[]{-2,2}) {
                    w.setBlockState(o.add(lane,y+1,doorwayZ),wall.getDefaultState(),Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.add(lane,y+2,doorwayZ),wall.getDefaultState(),Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.add(lane,y+3,doorwayZ),Blocks.LANTERN.getDefaultState(),Block.NOTIFY_LISTENERS);
                }
                for(int lane=-3;lane<=3;lane++) w.setBlockState(o.add(lane,y+4,doorwayZ),wall.getDefaultState(),Block.NOTIFY_LISTENERS);
            }
            for(int h=1;h<4;h++) w.setBlockState(o.add(0,y+h,-radius),Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
            var lamp=o.add(-radius+1,3,-radius+1);
            w.setBlockState(lamp,level==0?Blocks.LANTERN.getDefaultState():Blocks.SOUL_LANTERN.getDefaultState(),Block.NOTIFY_LISTENERS);
            spawn(w,o.add(-2,y+1,1),mobs[w.random.nextInt(mobs.length)]);
            if(level==floors-1) {
                spawn(w,o.add(2,y+1,1),boss,"lc.random.boss");
            }
            var chest=o.add(radius-2,y+1,radius-2);
            w.setBlockState(chest,Blocks.CHEST.getDefaultState(),Block.NOTIFY_LISTENERS);
            String dim=w.getRegistryKey()==World.END?"the_end":w.getRegistryKey()==World.NETHER?"the_nether":"overworld";
            if(w.getBlockEntity(chest) instanceof net.minecraft.block.entity.ChestBlockEntity c)
                c.setLootTable(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE,
                    Identifier.of("lycanitesmobs","chests/procedural/"+dim+"/floor_"+(level+1))),w.random.nextLong());
        }
        // A short approach stair and a broken crown make the silhouette readable at a distance.
        for(int step=1;step<=4;step++) for(int lane=-1;lane<=1;lane++)
            w.setBlockState(o.add(lane,0,-radius-step),floor.getDefaultState(),Block.NOTIFY_LISTENERS);
        for(int x:new int[]{-radius,radius}) for(int h=0;h<4;h++)
            if((x+h)%3!=0) w.setBlockState(o.add(x,floors*7+h,0),wall.getDefaultState(),Block.NOTIFY_LISTENERS);
        for(int h=0;h<floors*7;h++) w.setBlockState(o.add(0,h,0),Blocks.SCAFFOLDING.getDefaultState(),Block.NOTIFY_LISTENERS);
    }
    private static void spawn(ServerWorld world, BlockPos pos, String mob) {
        spawn(world,pos,mob,null);
    }
    private static void spawn(ServerWorld world, BlockPos pos, String mob,String tag) {
        var type=Registries.ENTITY_TYPE.get(Identifier.of("lycanitesmobs",mob));
        if(type.create(world) instanceof PathAwareEntity entity) {
            entity.refreshPositionAndAngles(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            entity.setPersistent(); if(tag!=null)entity.addCommandTag(tag); world.spawnEntity(entity);
        }
    }
}
