package com.example.raketa.client;

import com.example.raketa.RaketaMod;
import com.example.raketa.client.render.DirtRocketEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class RaketaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(RaketaMod.DIRT_ROCKET, DirtRocketEntityRenderer::new);
    }
}
