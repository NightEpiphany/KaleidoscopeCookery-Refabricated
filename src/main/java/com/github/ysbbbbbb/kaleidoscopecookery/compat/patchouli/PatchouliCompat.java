package com.github.ysbbbbbb.kaleidoscopecookery.compat.patchouli;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import vazkii.patchouli.api.PatchouliAPI;

public final class PatchouliCompat {
    public static final String ID = "patchouli";
    private static final Identifier COOKERY_MANUAL = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "cookery_manual");

    private PatchouliCompat() {
    }

    public static void addBookToCreativeTab(CreativeModeTab.Output output) {
        ItemStack manual = PatchouliAPI.get().getBookStack(COOKERY_MANUAL);
        // Patchouli 未能生成手册时会返回空物品栈，不能直接加入创造栏。
        if (!manual.isEmpty()) {
            output.accept(manual);
        }
    }
}
