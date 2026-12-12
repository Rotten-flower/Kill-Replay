package dev.flower.killreplay.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import dev.flower.killreplay.KillReplay;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix4f;
import org.slf4j.Logger;

final class ReplayGrade {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation EFFECT = ResourceLocation.tryBuild(KillReplay.ID, "shaders/post/replay.json");
    private PostChain chain;
    private ResourceManager resources;
    private boolean failed;
    private int width;
    private int height;

    void render(Minecraft client, float partial) {
        if (resources != client.getResourceManager()) reset(client.getResourceManager());
        if (failed) return;
        var target = client.getMainRenderTarget();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        try {
            if (chain == null) chain = new PostChain(client.getTextureManager(), resources, target, EFFECT);
            if (width != target.width || height != target.height) {
                width = target.width;
                height = target.height;
                chain.resize(width, height);
            }
            chain.process(partial);
        } catch (IOException | RuntimeException exception) {
            reset(resources);
            failed = true;
            LOGGER.warn("Could not apply replay color grading", exception);
        } finally {
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
    }

    void reset(ResourceManager manager) {
        if (chain != null) chain.close();
        resources = manager;
        chain = null;
        width = height = 0;
        failed = false;
    }
}
