package com.lycanitesreborn.core.item.base;


import com.lycanitesreborn.LycanitesReborn;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class ItemBlockBase extends BlockItem {
    public ResourceLocation registryName;

    public ItemBlockBase(Block block, String name, Item.Properties properties) {
        super(block, properties);
        this.setRegistryName(LycanitesReborn.MODID, name);
    }

    public ResourceLocation getRegistryName() {
        return registryName;
    }

    public ResourceLocation setRegistryName(String modID, String blockName) {
        return registryName = new ResourceLocation(modID, blockName);
    }

    @Override
    public MutableComponent getName(ItemStack stack) {
        return this.getBlock().getName();
    }
}
