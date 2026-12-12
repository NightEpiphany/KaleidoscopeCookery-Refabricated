package com.github.ysbbbbbb.kaleidoscopecookery.block.food.special;

import com.github.ysbbbbbb.kaleidoscopecookery.block.food.FoodBiteThreeByThreeBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.NinePart;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteAnimateTicks;
import com.github.ysbbbbbb.kaleidoscopecookery.util.VoxelShapeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.EnumMap;
import java.util.List;

public class HerculesHamBatBlock extends FoodBiteThreeByThreeBlock {
    private static final List<EnumMap<Direction, EnumMap<NinePart, VoxelShape>>> BODY_SHAPES = List.of(
            distributedShapes(Block.box(-10, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(-6, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(-2, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(2, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(6, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(10, 2, -4, 17, 26, 20)),
            distributedShapes(Block.box(0, 2, -4, 24, 6, 20)),
            distributedShapes(rotatedBox(-3, 2, 1, 11, 8, 15, 22.5, 4, 8)),
            distributedShapes(rotatedBox(-5.25, 2.25, 11, 5.75, 6.25, 15, -22.5, 3.5, 13))
    );

    public HerculesHamBatBlock(BlockBehaviour.Properties properties, FoodProperties foodProperties,
                               Consumable consumable,
                               int maxBites, @Nullable FoodBiteAnimateTicks.AnimateTick animateTick) {
        super(properties, foodProperties, consumable, maxBites, animateTick);
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(BlockState state, @NonNull BlockGetter level, @NonNull BlockPos pos, @NonNull CollisionContext context) {
        NinePart part = state.getValue(PART);
        BlockState centerState = state;
        if (!part.isCenter()) {
            BlockPos centerPos = pos.subtract(new Vec3i(part.getPosX(), 0, part.getPosY()));
            centerState = level.getBlockState(centerPos);
            if (!centerState.is(this)) {
                return super.getCollisionShape(state, level, pos, context);
            }
        }

        VoxelShape baseShape = super.getCollisionShape(state, level, pos, context);
        VoxelShape bodyShape = BODY_SHAPES
                .get(centerState.getValue(getBites()))
                .get(centerState.getValue(FACING))
                .get(part);
        return Shapes.or(baseShape, bodyShape);
    }

    @Override
    public boolean hasDynamicShape() {
        return true;
    }

    private static EnumMap<Direction, EnumMap<NinePart, VoxelShape>> distributedShapes(VoxelShape northShape) {
        EnumMap<Direction, EnumMap<NinePart, VoxelShape>> result = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VoxelShape rotatedShape = VoxelShapeUtils.rotateShape(northShape, direction);
            EnumMap<NinePart, VoxelShape> parts = new EnumMap<>(NinePart.class);
            for (NinePart part : NinePart.values()) {
                parts.put(part, clipToPart(rotatedShape, part));
            }
            result.put(direction, parts);
        }
        return result;
    }

    private static VoxelShape clipToPart(VoxelShape shape, NinePart part) {
        double partX = part.getPosX();
        double partZ = part.getPosY();
        VoxelShape[] clippedShape = {Shapes.empty()};

        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
            double minX = Math.max(x1, partX);
            double minZ = Math.max(z1, partZ);
            double maxX = Math.min(x2, partX + 1);
            double maxZ = Math.min(z2, partZ + 1);
            if (minX < maxX && minZ < maxZ && y1 < y2) {
                VoxelShape localBox = Shapes.box(
                        minX - partX, y1, minZ - partZ,
                        maxX - partX, y2, maxZ - partZ
                );
                clippedShape[0] = Shapes.or(clippedShape[0], localBox);
            }
        });

        return clippedShape[0];
    }

    private static VoxelShape rotatedBox(
            double fromX, double fromY, double fromZ,
            double toX, double toY, double toZ,
            double angle, double originX, double originZ
    ) {
        double radians = Math.toRadians(angle);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        double minX = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;

        for (double x : new double[]{fromX, toX}) {
            for (double z : new double[]{fromZ, toZ}) {
                double rotatedX = originX + (x - originX) * cos - (z - originZ) * sin;
                double rotatedZ = originZ + (x - originX) * sin + (z - originZ) * cos;
                minX = Math.min(minX, rotatedX);
                minZ = Math.min(minZ, rotatedZ);
                maxX = Math.max(maxX, rotatedX);
                maxZ = Math.max(maxZ, rotatedZ);
            }
        }

        return Shapes.box(minX / 16, fromY / 16, minZ / 16, maxX / 16, toY / 16, maxZ / 16);
    }
}
