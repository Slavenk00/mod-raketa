package com.example.raketa.client.render;

import com.example.raketa.entity.DirtRocketEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;

public class DirtRocketEntityRenderer extends EntityRenderer<DirtRocketEntity, DirtRocketEntityRenderer.RocketRenderState> {
    public DirtRocketEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public RocketRenderState createRenderState() {
        return new RocketRenderState();
    }

    @Override
    public void updateRenderState(DirtRocketEntity entity, RocketRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.blocks = entity.getBlocks() == null ? Map.of() : new HashMap<>(entity.getBlocks());
    }

    @Override
    public void render(
            RocketRenderState state,
            MatrixStack matrices,
            OrderedRenderCommandQueue queue,
            CameraRenderState cameraState
    ) {
        super.render(state, matrices, queue, cameraState);

        matrices.push();
        if (state.blocks == null || state.blocks.isEmpty()) {
            // Запасная отрисовка блока земли, если данные ещё не синхронизированы
            matrices.translate(-0.5, 0.0, -0.5);
            queue.submitBlock(
                    matrices,
                    Blocks.DIRT.getDefaultState(),
                    state.light,
                    OverlayTexture.DEFAULT_UV,
                    0
            );
        } else {
            for (Map.Entry<BlockPos, BlockState> entry : state.blocks.entrySet()) {
                BlockPos rel = entry.getKey();
                matrices.push();
                matrices.translate(rel.getX() - 0.5, rel.getY(), rel.getZ() - 0.5);
                queue.submitBlock(
                        matrices,
                        entry.getValue(),
                        state.light,
                        OverlayTexture.DEFAULT_UV,
                        0
                );
                matrices.pop();
            }
        }
        matrices.pop();
    }

    public static class RocketRenderState extends EntityRenderState {
        public Map<BlockPos, BlockState> blocks = Map.of();
    }
}
