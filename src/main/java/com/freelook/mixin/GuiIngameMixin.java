package com.freelook.mixin;

import com.freelook.FreelookMod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiIngame.class)
public abstract class GuiIngameMixin {

    @Shadow @Final private Minecraft mc;

    @Inject(method = "showCrosshair", at = @At("HEAD"), cancellable = true)
    private void freelook$crosshair(CallbackInfoReturnable<Boolean> cir) {
        if (FreelookMod.shouldHideCrosshair()) {
            cir.setReturnValue(false);
        } else if (FreelookMod.shouldKeepCrosshairOnHead()
                && mc.currentScreen == null
                && !mc.gameSettings.hideGUI) {
            cir.setReturnValue(true);
        }
    }
}
