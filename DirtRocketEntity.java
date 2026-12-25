package com.example.raketa.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

public class DirtRocketEntity extends Entity {
    private static final double TARGET_HEIGHT = 30.0;
    private static final double ASCENT_SPEED = 0.35;

    private double startY;
    private Map<BlockPos, BlockState> blocks = new HashMap<>();

    public DirtRocketEntity(EntityType<? extends DirtRocketEntity> type, World world) {
        super(type, world);
        this.noClip = true; // Проходит сквозь любые блоки над собой, не ломая их
        this.setNoGravity(true);
    }

    public void setStartY(double startY) {
        this.startY = startY;
    }

    public void setBlocks(Map<BlockPos, BlockState> blocks) {
        this.blocks = new HashMap<>(blocks);
    }

    public Map<BlockPos, BlockState> getBlocks() {
        return blocks;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        this.noClip = true;

        Vec3d pos = new Vec3d(this.getX(), this.getY(), this.getZ());
        double nextY = pos.y + ASCENT_SPEED;
        this.setPosition(pos.x, nextY, pos.z);

        if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.SMOKE, pos.x, pos.y - 0.2, pos.z, 2, 0.2, 0.1, 0.2, 0.01);

            if (nextY - this.startY >= TARGET_HEIGHT) {
                // Финальный эффект и звук взрыва ТНТ без урона и разрушений
                serverWorld.playSound(
                        null,
                        pos.x,
                        nextY,
                        pos.z,
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                        SoundCategory.BLOCKS,
                        1.5f,
                        1.0f
                );
                serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, nextY, pos.z, 2, 0.5, 0.5, 0.5, 0);
                serverWorld.spawnParticles(ParticleTypes.CLOUD, pos.x, nextY, pos.z, 20, 0.8, 0.8, 0.8, 0.05);
                this.discard();
            }
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) {
        this.startY = view.getDouble("StartY", this.getY());
        this.blocks.clear();

        ReadView.ListReadView listView = view.getListReadView("Blocks");
        if (listView != null) {
            for (ReadView entry : listView) {
                int x = entry.getInt("x", 0);
                int y = entry.getInt("y", 0);
                int z = entry.getInt("z", 0);
                BlockPos rel = new BlockPos(x, y, z);

                entry.read("state", BlockState.CODEC).ifPresent(state ->
                        this.blocks.put(rel, state)
                );
            }
        }
    }

    @Override
    protected void writeCustomData(WriteView view) {
        view.putDouble("StartY", this.startY);

        WriteView.ListView listView = view.getList("Blocks");
        for (Map.Entry<BlockPos, BlockState> entry : this.blocks.entrySet()) {
            WriteView item = listView.add();
            BlockPos pos = entry.getKey();
            item.putInt("x", pos.getX());
            item.putInt("y", pos.getY());
            item.putInt("z", pos.getZ());
            item.put("state", BlockState.CODEC, entry.getValue());
        }
    }
}
