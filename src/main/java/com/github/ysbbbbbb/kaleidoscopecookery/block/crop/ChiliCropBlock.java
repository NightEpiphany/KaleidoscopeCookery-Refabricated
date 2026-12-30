package com.github.ysbbbbbb.kaleidoscopecookery.block.crop;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public class ChiliCropBlock extends BaseCropBlock {
    public ChiliCropBlock(Properties p) {
        super(p, () -> ModItems.RED_CHILI, () -> ModItems.CHILI_SEED);
    }

    @Override
    protected ItemStack getHarvestDrop(ServerLevel level) {
        // 20% 几率掉落青椒
        if (level.getRandom().nextInt(5) == 0) {
            return ModItems.GREEN_CHILI.getDefaultInstance();
        }
        return super.getHarvestDrop(level);
    }
}
