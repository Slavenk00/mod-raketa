package com.example.raketa;

import com.example.raketa.entity.DirtRocketEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class RaketaMod implements ModInitializer {
    public static final String MOD_ID = "raketa";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final RegistryKey<EntityType<?>> DIRT_ROCKET_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(MOD_ID, "dirt_rocket")
    );

    public static final EntityType<DirtRocketEntity> DIRT_ROCKET = Registry.register(
            Registries.ENTITY_TYPE,
            DIRT_ROCKET_KEY,
            EntityType.Builder.<DirtRocketEntity>create(DirtRocketEntity::new, SpawnGroup.MISC)
                    .dimensions(1.0f, 1.0f)
                    .maxTrackingRange(128)
                    .trackingTickInterval(1)
                    .build(DIRT_ROCKET_KEY)
    );

    @Override
    public void onInitialize() {
        LOGGER.info("Raketa mod initialized for Fabric 1.21.11");

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient()) {
                return ActionResult.PASS;
            }

            if (!player.getStackInHand(hand).isOf(Items.FLINT_AND_STEEL)) {
                return ActionResult.PASS;
            }

            BlockPos clickedPos = hitResult.getBlockPos();
            if (!isDirtBlock(world.getBlockState(clickedPos))) {
                return ActionResult.PASS;
            }

            Set<BlockPos> structure = findConnectedDirtStructure(world, clickedPos, 64);
            if (!isValidRocketShape(structure)) {
                return ActionResult.PASS;
            }

            launchStructure((ServerWorld) world, structure);
            return ActionResult.SUCCESS;
        });
    }

    private static boolean isDirtBlock(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.DIRT || b == Blocks.COARSE_DIRT || b == Blocks.ROOTED_DIRT || b == Blocks.GRASS_BLOCK;
    }

    private static Set<BlockPos> findConnectedDirtStructure(World world, BlockPos start, int maxBlocks) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && visited.size() < maxBlocks) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = current.offset(dir);
                if (!visited.contains(next) && isDirtBlock(world.getBlockState(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private static boolean isValidRocketShape(Set<BlockPos> blocks) {
        if (blocks.size() < 4) {
            return false;
        }
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (BlockPos pos : blocks) {
            minY = Math.min(minY, pos.getY());
            maxY = Math.max(maxY, pos.getY());
        }
        int height = maxY - minY + 1;
        if (height < 2) {
            return false;
        }

        // Проверяем наличие основания (минимум 2 блока на нижнем уровне) и вертикального ствола
        long baseCount = blocks.stream().filter(p -> p.getY() == minY).count();
        if (baseCount < 2) {
            return false;
        }

        // Ищем хотя бы один столбик с 2+ блоками по оси X или Z на уровне minY (основание) и вертикальной частью
        for (BlockPos pos : blocks) {
            if (pos.getY() == minY) {
                boolean hasVertical = blocks.contains(pos.up(1));
                boolean hasSideX = blocks.contains(pos.east()) || blocks.contains(pos.west());
                boolean hasSideZ = blocks.contains(pos.north()) || blocks.contains(pos.south());
                if (hasVertical && (hasSideX || hasSideZ)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void launchStructure(ServerWorld world, Set<BlockPos> blocks) {
        // Определяем опорную точку (центр основания)
        int minY = blocks.stream().mapToInt(BlockPos::getY).min().orElse(0);
        int sumX = 0, sumZ = 0, count = 0;
        for (BlockPos pos : blocks) {
            if (pos.getY() == minY) {
                sumX += pos.getX();
                sumZ += pos.getZ();
                count++;
            }
        }
        BlockPos origin = new BlockPos(sumX / Math.max(1, count), minY, sumZ / Math.max(1, count));

        Map<BlockPos, BlockState> relativeBlocks = new HashMap<>();
        for (BlockPos pos : blocks) {
            BlockPos rel = pos.subtract(origin);
            relativeBlocks.put(rel, world.getBlockState(pos));
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }

        // Звук и визуальный эффект взрыва ТНТ при старте (без урона и разрушений)
        double x = origin.getX() + 0.5;
        double y = origin.getY() + 0.5;
        double z = origin.getZ() + 0.5;

        world.playSound(null, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS, 1.5f, 1.0f);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 15, 0.5, 0.2, 0.5, 0.05);

        DirtRocketEntity rocket = new DirtRocketEntity(DIRT_ROCKET, world);
        rocket.setPosition(x, origin.getY(), z);
        rocket.setStartY(origin.getY());
        rocket.setBlocks(relativeBlocks);
        world.spawnEntity(rocket);
    }
}
