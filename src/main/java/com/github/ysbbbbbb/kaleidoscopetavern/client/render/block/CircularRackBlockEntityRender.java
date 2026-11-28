package com.github.ysbbbbbb.kaleidoscopetavern.client.render.block;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.deco.CircularRackBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import com.github.ysbbbbbb.kaleidoscopetavern.client.render.block.state.StorageRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

public class CircularRackBlockEntityRender extends StorageBlockEntityRender<CircularRackBlockEntity> {
    public CircularRackBlockEntityRender(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void submit(StorageRenderState renderState, PoseStack poseStack, SubmitNodeCollector buffer, CameraRenderState camera) {
        Direction direction = renderState.direction;
        var items = renderState.items;

        poseStack.pushPose();
        this.applyFacingRotation(direction, poseStack);

        for (int i = 0; i < items.length; i++) {
            BlockModelRenderState stack = items[i];
            if (stack.isEmpty()) {
                continue;
            }

            double x = 0;
            double z = 0;
            double yRot = 0;

            switch (i) {
                case 0 -> {
                    x = 0.5;
                    z = 0.125;
                    yRot = 0;
                }
                case 1 -> {
                    x = 0.875;
                    z = 0.3125;
                    yRot = 22.5;
                }
                case 2 -> {
                    x = 0.875;
                    z = 0.6875;
                    yRot = -22.5;
                }
                case 3 -> {
                    x = 0.5;
                    z = 0.875;
                    yRot = 180;
                }
                case 4 -> {
                    x = 0.125;
                    z = 0.6875;
                    yRot = 157.5;
                }
                case 5 -> {
                    x = 0.125;
                    z = 0.3125;
                    yRot = -157.5;
                }
            }

            this.renderStack(stack, poseStack, buffer, renderState.lightCoords, OverlayTexture.NO_OVERLAY,
                    x, 0.125, z, 0.82F, yRot, 0);
        }
        poseStack.popPose();
    }
}

