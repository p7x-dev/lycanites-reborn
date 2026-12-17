package com.lycanitesmobs.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureKeys;
import java.util.HashMap;
import java.util.Map;

/** Adds a side-wing dungeon to an existing Ancient City without replacing its rooms. */
final class AncientCityDungeon extends PersistentState {
    private static final Type<AncientCityDungeon> TYPE = new Type<>(AncientCityDungeon::new, AncientCityDungeon::read, null);
    private final Map<Long,BlockPos> wings = new HashMap<>();
    private static AncientCityDungeon read(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        var state = new AncientCityDungeon(); var saved=tag.getCompound("Wings");
        for(String key:saved.getKeys()) state.wings.put(Long.parseLong(key),BlockPos.fromLong(saved.getLong(key)));
        return state;
    }
    @Override public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        var saved=new NbtCompound(); wings.forEach((key,pos)->saved.putLong(Long.toString(key),pos.asLong())); tag.put("Wings",saved); return tag;
    }
    static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (!(world instanceof ServerWorld w) || w.getRegistryKey()!=World.OVERWORLD || w.getTime()%40!=0
                    || w.getDifficulty()==Difficulty.PEACEFUL) return;
            var state=w.getPersistentStateManager().getOrCreate(TYPE,"lycanites_ancient_city_dungeons");
            for(var player:w.getPlayers()) {
                if(player.isSpectator()||!player.isAlive()) continue;
                StructureStart city=w.getStructureAccessor().getStructureContaining(player.getBlockPos(), key -> key.matchesKey(StructureKeys.ANCIENT_CITY));
                if(!city.hasChildren()||!city.getBoundingBox().contains(player.getBlockPos())) continue;
                long id=city.getPos().toLong(); BlockPos wing=state.wings.get(id);
                if(wing==null) { wing=buildWing(w,city.getBoundingBox(),id); if(wing!=null) { state.wings.put(id,wing);state.markDirty(); } }
                if(wing!=null) advanceClearedFloor(w,player,wing,id);
                break;
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->{
            if(!(entity instanceof PathAwareEntity dead)||!(entity.getWorld() instanceof ServerWorld w)) return;
            String tag=dead.getCommandTags().stream().filter(t->t.startsWith("lc.city.boss.")).findFirst().orElse(null);
            if(tag==null) return;
            DungeonLoot.drop(w,dead,source,"bosses/ancient_city");
            for(var p:w.getPlayers()) if(p.squaredDistanceTo(dead)<96*96) grant(p,"ancient_city");
        });
    }
    private static BlockPos buildWing(ServerWorld w, net.minecraft.util.math.BlockBox city,long cityId) {
        int y=Math.max(w.getBottomY()+8,city.getMinY()+2);
        var center=city.getCenter();
        int[][] sides={{0,-1},{1,0},{0,1},{-1,0}};
        int start=w.random.nextInt(sides.length);
        for(int i=0;i<sides.length;i++) {
            int[] d=sides[(start+i)%sides.length];
            for(int offset=-24;offset<=24;offset+=8) {
            int cx=(d[0]<0?city.getMinX()-18:d[0]>0?city.getMaxX()+18:center.getX())-d[1]*offset;
            int cz=(d[1]<0?city.getMinZ()-18:d[1]>0?city.getMaxZ()+18:center.getZ())+d[0]*offset;
            BlockPos origin=new BlockPos(cx,y,cz);
            if(!safe(w,origin,city)||!openToCity(w,origin,d,city)) continue;
            // A covered three-wide passage visibly connects the city edge to the new wing.
            for(int step=1;step<=18;step++) for(int lane=-1;lane<=1;lane++) for(int h=0;h<=3;h++) {
                BlockPos p=origin.add(lane*d[1]-step*d[0],h,lane*d[0]-step*d[1]);
                w.setBlockState(p,(h==0||h==3?Blocks.POLISHED_DEEPSLATE:Blocks.AIR).getDefaultState(),Block.NOTIFY_LISTENERS);
            }
            buildFloors(w,origin,d[0],d[1],cityId); return origin;
            }
        }
        return null;
    }
    private static boolean openToCity(ServerWorld world,BlockPos origin,int[] direction,net.minecraft.util.math.BlockBox city) {
        for(int step=0;step<=5;step++) for(int lane=-1;lane<=1;lane++) for(int h=1;h<=3;h++) {
            int x=origin.getX()-18*direction[0]-step*direction[0]+lane*direction[1];
            int z=origin.getZ()-18*direction[1]-step*direction[1]-lane*direction[0];
            BlockPos pos=new BlockPos(x,origin.getY()+h,z);
            if(!city.contains(pos)||!world.isAir(pos)) return false;
        }
        return true;
    }
    private static boolean safe(ServerWorld w,BlockPos o,net.minecraft.util.math.BlockBox city) {
        for(int dx=-8;dx<=8;dx+=4) for(int dz=-8;dz<=8;dz+=4) for(int dy=0;dy<29;dy+=4) {
            BlockPos p=o.add(dx,dy,dz);
            if(!w.isChunkLoaded(p)||!w.getWorldBorder().contains(p)) return false;
            StructureStart structure=w.getStructureAccessor().getStructureContaining(p,key -> true);
            if(structure.hasChildren() && !structure.getBoundingBox().equals(city)) return false;
        }
        for(int x=-7;x<=7;x++) for(int z=-7;z<=7;z++) for(int y=0;y<29;y++) {
            Block b=w.getBlockState(o.add(x,y,z)).getBlock();
            if(b!=Blocks.AIR&&b!=Blocks.DEEPSLATE&&b!=Blocks.COBBLED_DEEPSLATE&&b!=Blocks.TUFF
                &&b!=Blocks.SCULK&&b!=Blocks.SCULK_VEIN&&b!=Blocks.GRAVEL&&b!=Blocks.REINFORCED_DEEPSLATE) return false;
        }
        return true;
    }
    private static void buildFloors(ServerWorld w,BlockPos o,int outwardX,int outwardZ,long cityId) {
        String[] minions={"grue","void_aegis","cinder","void_morock"};
        int radius=7;
        for(int floor=0;floor<4;floor++) {
            int y=floor*7;
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) for(int h=0;h<=5;h++) {
                boolean edge=Math.abs(x)==radius||Math.abs(z)==radius||h==5;
                Block b=edge?(floor==3?Blocks.REINFORCED_DEEPSLATE:Blocks.DEEPSLATE_BRICKS)
                    :(h==0&&!(x==0&&z==0)?Blocks.POLISHED_DEEPSLATE:Blocks.AIR);
                w.setBlockState(o.add(x,y+h,z),b.getDefaultState(),Block.NOTIFY_LISTENERS);
            }
            for(int h=0;h<5;h++) w.setBlockState(o.add(0,y+h,0),Blocks.SCAFFOLDING.getDefaultState(),Block.NOTIFY_LISTENERS);
            for(int lane=-1;lane<=1;lane++) for(int h=1;h<=3;h++)
                w.setBlockState(o.add(lane*outwardZ-outwardX*radius,y+h,lane*outwardX-outwardZ*radius),Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
            var lantern=o.add(-5,y+3,-5);
            w.setBlockState(lantern,floor==0?Blocks.SOUL_LANTERN.getDefaultState():Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
            String city=Long.toString(cityId,36), floorTag="lc.city."+city+"."+floor;
            spawn(w,o.add(2,y+1,2),minions[floor],floorTag);
            if(floor==3) spawn(w,o.add(-2,y+1,2),"amalgalich","lc.city.boss."+city);
            BlockPos chest=o.add(5,y+1,5); w.setBlockState(chest,Blocks.CHEST.getDefaultState(),Block.NOTIFY_LISTENERS);
            if(w.getBlockEntity(chest) instanceof net.minecraft.block.entity.ChestBlockEntity c)
                c.setLootTable(RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE,
                    Identifier.of("lycanitesmobs","chests/ancient_city/floor_"+(floor+1))),w.random.nextLong());
        }
    }
    private static void spawn(ServerWorld w,BlockPos p,String name,String tag) {
        var type=Registries.ENTITY_TYPE.get(Identifier.of("lycanitesmobs",name));
        if(type.create(w) instanceof PathAwareEntity e) { e.refreshPositionAndAngles(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);e.setPersistent();e.addCommandTag(tag);w.spawnEntity(e); }
    }
    private static void advanceClearedFloor(ServerWorld w,ServerPlayerEntity player,BlockPos origin,long cityId) {
        double dx=player.getX()-origin.getX(),dz=player.getZ()-origin.getZ();
        int floor=(int)Math.floor((player.getY()-origin.getY())/7.0);
        if(Math.abs(dx)>7||Math.abs(dz)>7||floor<0||floor>3)return;
        String tag="lc.city."+Long.toString(cityId,36)+"."+floor;
        var area=new Box(origin.getX()-7,origin.getY()+floor*7,origin.getZ()-7,origin.getX()+8,origin.getY()+floor*7+6,origin.getZ()+8);
        if(w.getEntitiesByClass(PathAwareEntity.class,area,e->e.isAlive()&&e.getCommandTags().contains(tag)).isEmpty())
            grant(player,"ancient_city_floor_"+(floor+1));
    }
    private static void grant(ServerPlayerEntity player,String advancement) {
        var entry=player.getServerWorld().getServer().getAdvancementLoader().get(Identifier.of("lycanitesmobs","dungeon/"+advancement));
        if(entry!=null)player.getAdvancementTracker().grantCriterion(entry,"earned");
    }
}
