package com.example.aethonvisuals.mixin;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void aethon$itemPhysics(ItemEntityRenderState state, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay, CallbackInfo ci) {
        if (!ModConfig.get().itemPhysicsEnabled) return;

        // Наклон предметов при «полёте» и медленный крен вместо строго вертикального кручения
        float time = (System.currentTimeMillis() % 1000000L) / 1000.0f;
        float pitch = (float) Math.sin(time * 1.4) * 18.0f;
        float roll = (float) Math.sin(time * 0.9) * 12.0f;
        matrices.multiply(new Quaternionf().rotationXYZ(
                (float) Math.toRadians(pitch), 0.0f, (float) Math.toRadians(roll)));
    }
}
