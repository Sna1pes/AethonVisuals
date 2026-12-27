package com.example.aethonvisuals.mixin;

import com.example.aethonvisuals.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenBackgroundMixin {

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("HEAD"), require = 0, cancellable = true)
    private void aethon$transparentBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (ModConfig.get().interfaceEnabled) {
            ci.cancel();
        }
    }
}
