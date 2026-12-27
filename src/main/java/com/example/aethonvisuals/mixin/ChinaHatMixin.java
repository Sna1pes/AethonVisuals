package com.example.aethonvisuals.mixin;

import com.example.aethonvisuals.render.ChinaHatRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.class_898")
public class ChinaHatMixin {

    @Inject(method = "method_3954", at = @At("TAIL"), require = 0)
    private void aethon$chinaHat(Entity entity, double x, double y, double z, float yaw, float tickDelta,
                                 MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                 CallbackInfo ci) {
        ChinaHatRenderer.render(entity, matrices, vertexConsumers);
    }
}
