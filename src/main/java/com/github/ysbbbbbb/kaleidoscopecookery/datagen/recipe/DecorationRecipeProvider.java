package com.github.ysbbbbbb.kaleidoscopecookery.datagen.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;


public class DecorationRecipeProvider extends ModRecipeProvider {
    public DecorationRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public void buildRecipes(RecipeOutput consumer) {
        addCookStool(ModItems.COOK_STOOL_OAK, Blocks.OAK_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_SPRUCE, Blocks.SPRUCE_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_ACACIA, Blocks.ACACIA_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_BAMBOO, Blocks.BAMBOO_BLOCK).save(consumer);
        addCookStool(ModItems.COOK_STOOL_BIRCH, Blocks.BIRCH_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_CHERRY, Blocks.CHERRY_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_CRIMSON, Blocks.CRIMSON_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_DARK_OAK, Blocks.DARK_OAK_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_JUNGLE, Blocks.JUNGLE_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_MANGROVE, Blocks.MANGROVE_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_WARPED, Blocks.WARPED_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_PALE_OAK, Blocks.PALE_OAK_PLANKS).save(consumer);
        addCookStool(ModItems.COOK_STOOL_POPLAR, Blocks.POPLAR_PLANKS).save(consumer);

        addChair(ModItems.CHAIR_OAK, Blocks.OAK_FENCE, Blocks.OAK_SLAB).save(consumer);
        addChair(ModItems.CHAIR_SPRUCE, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB).save(consumer);
        addChair(ModItems.CHAIR_ACACIA, Blocks.ACACIA_FENCE, Blocks.ACACIA_SLAB).save(consumer);
        addChair(ModItems.CHAIR_BAMBOO, Blocks.BAMBOO_BLOCK, Blocks.BAMBOO_SLAB).save(consumer);
        addChair(ModItems.CHAIR_BIRCH, Blocks.BIRCH_FENCE, Blocks.BIRCH_SLAB).save(consumer);
        addChair(ModItems.CHAIR_CHERRY, Blocks.CHERRY_FENCE, Blocks.CHERRY_SLAB).save(consumer);
        addChair(ModItems.CHAIR_CRIMSON, Blocks.CRIMSON_FENCE, Blocks.CRIMSON_SLAB).save(consumer);
        addChair(ModItems.CHAIR_DARK_OAK, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_SLAB).save(consumer);
        addChair(ModItems.CHAIR_JUNGLE, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_SLAB).save(consumer);
        addChair(ModItems.CHAIR_MANGROVE, Blocks.MANGROVE_FENCE, Blocks.MANGROVE_SLAB).save(consumer);
        addChair(ModItems.CHAIR_WARPED, Blocks.WARPED_FENCE, Blocks.WARPED_SLAB).save(consumer);
        addTable(ModItems.CHAIR_PALE_OAK, Blocks.PALE_OAK_FENCE, Blocks.PALE_OAK_SLAB).save(consumer);
        addTable(ModItems.CHAIR_POPLAR, Blocks.POPLAR_FENCE, Blocks.POPLAR_SLAB).save(consumer);

        addTable(ModItems.TABLE_OAK, Blocks.OAK_FENCE, Blocks.OAK_SLAB).save(consumer);
        addTable(ModItems.TABLE_SPRUCE, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB).save(consumer);
        addTable(ModItems.TABLE_ACACIA, Blocks.ACACIA_FENCE, Blocks.ACACIA_SLAB).save(consumer);
        addTable(ModItems.TABLE_BAMBOO, Blocks.BAMBOO_BLOCK, Blocks.BAMBOO_SLAB).save(consumer);
        addTable(ModItems.TABLE_BIRCH, Blocks.BIRCH_FENCE, Blocks.BIRCH_SLAB).save(consumer);
        addTable(ModItems.TABLE_CHERRY, Blocks.CHERRY_FENCE, Blocks.CHERRY_SLAB).save(consumer);
        addTable(ModItems.TABLE_CRIMSON, Blocks.CRIMSON_FENCE, Blocks.CRIMSON_SLAB).save(consumer);
        addTable(ModItems.TABLE_DARK_OAK, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_SLAB).save(consumer);
        addTable(ModItems.TABLE_JUNGLE, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_SLAB).save(consumer);
        addTable(ModItems.TABLE_MANGROVE, Blocks.MANGROVE_FENCE, Blocks.MANGROVE_SLAB).save(consumer);
        addTable(ModItems.TABLE_WARPED, Blocks.WARPED_FENCE, Blocks.WARPED_SLAB).save(consumer);
        addTable(ModItems.TABLE_PALE_OAK, Blocks.PALE_OAK_FENCE, Blocks.PALE_OAK_SLAB).save(consumer);
        addTable(ModItems.TABLE_POPLAR, Blocks.POPLAR_FENCE, Blocks.POPLAR_SLAB).save(consumer);

        iceFurniture(ModItems.COOK_STOOL_ICE)
                .pattern("SSS")
                .pattern("S S")
                .save(consumer);
        iceFurniture(ModItems.CHAIR_ICE)
                .pattern("C  ")
                .pattern("SSS")
                .pattern("W W")
                .define('C', Blocks.CHISELED_PACKED_ICE)
                .define('W', Blocks.PACKED_ICE_BRICK_WALL)
                .save(consumer);
        iceFurniture(ModItems.TABLE_ICE)
                .pattern("SSS")
                .pattern("W W")
                .define('W', Blocks.PACKED_ICE_BRICK_WALL)
                .save(consumer);

        this.shaped(RecipeCategory.DECORATIONS, ModItems.KITCHEN_SHELF)
                .pattern(" B ")
                .pattern("BCB")
                .pattern(" B ")
                .define('B', Blocks.BARREL)
                .define('C', Items.DISPENSER)
                .unlockedBy("has_barrel", has(Blocks.BARREL))
                .save(consumer);

        this.shaped(RecipeCategory.DECORATIONS, ModItems.RED_LANTERN_STRING)
                .pattern("L")
                .pattern("R")
                .define('L', Items.LEAD)
                .define('R', ModItems.RED_LANTERN)
                .unlockedBy("has_red_lantern", has(ModItems.RED_LANTERN))
                .save(consumer);
    }

    private ShapedRecipeBuilder iceFurniture(Item result) {
        return this.shaped(RecipeCategory.DECORATIONS, result)
                .define('S', Blocks.PACKED_ICE_BRICK_SLAB)
                .unlockedBy("has_packed_ice_brick_slab", has(Blocks.PACKED_ICE_BRICK_SLAB));
    }

    private ShapedRecipeBuilder addCookStool(Item result, Block wood) {
        return this.shaped(RecipeCategory.DECORATIONS, result)
                .pattern("   ")
                .pattern("###")
                .pattern("# #")
                .define('#', wood)
                .unlockedBy("has_wood", has(wood));
    }

    private ShapedRecipeBuilder addChair(Item result, Block fence, Block slab) {
        return this.shaped(RecipeCategory.DECORATIONS, result)
                .pattern("F  ")
                .pattern("SSS")
                .pattern("F F")
                .define('F', fence)
                .define('S', slab)
                .unlockedBy("has_fence", has(fence));
    }

    private ShapedRecipeBuilder addTable(Item result, Block fence, Block slab) {
        return this.shaped(RecipeCategory.DECORATIONS, result)
                .pattern("SSS")
                .pattern("F F")
                .define('F', fence)
                .define('S', slab)
                .unlockedBy("has_fence", has(fence));
    }
}
