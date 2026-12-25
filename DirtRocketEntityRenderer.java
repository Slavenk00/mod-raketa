package com.example.raketa.client.render;

import com.example.raketa.entity.DirtRocketEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;

import java.util.Map;

public class DirtRocketEntityRenderer extends EntityRenderer<DirtRocketEntity, DirtRocketEntityRenderer.RocketRenderState> {
    private final BlockRenderManager blockRenderManager;

    public DirtRocketEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.blockRenderManager = ctx.getBlockRenderManager();
    }

    @Override
    public RocketRenderState createRenderState() {
        return new RocketRenderState();
    }

    @Override
    public void updateRenderState(DirtRocketEntity entity, RocketRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.blocks = entity.getBlocks();
    }

    @Override
    public void render(RocketRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        if (state.blocks == null || state.blocks.isEmpty()) {
            // Запасная отрисовка блока земли, если данные ещё не синхронизированы
            matrices.translate(-0.5, 0.0, -0.5);
            blockRenderManager.renderBlockAsEntity(Blocks.DIRT.getDefaultState(), matrices, vertexConsumers, light, OverlayTexture.DEFAULT_UV);
        } else {
            for (Map.Entry<BlockPos, BlockState> entry : state.blocks.entrySet()) {
                BlockPos rel = entry.getKey();
                matrices.push();
                matrices.translate(rel.getX() - 0.5, rel.getY(), rel.getZ() - 0.5);
                blockRenderManager.renderBlockAsEntity(entry.getValue(), matrices, vertexConsumers, light, OverlayTexture.DEFAULT_UV);
                matrices.pop();
            }
        }
        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    public static class RocketRenderState extends EntityRenderState {
        public Map<BlockPos, BlockState> blocks;
    }
}
