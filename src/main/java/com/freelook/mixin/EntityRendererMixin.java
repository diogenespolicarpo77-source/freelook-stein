package com.freelook.mixin;

import com.freelook.FreelookMod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Shadow private Minecraft mc;

    @Unique private float freelook$savedYaw;
    @Unique private float freelook$savedPrevYaw;
    @Unique private float freelook$savedPitch;
    @Unique private float freelook$savedPrevPitch;
    @Unique private boolean freelook$overridden;

    @Inject(method = "orientCamera", at = @At("HEAD"))
    private void freelook$beforeOrientCamera(float partialTicks, CallbackInfo ci) {
        freelook$overridden = false;
        if (!FreelookMod.isOrbitAroundHead()) {
            return;
        }
        Entity entity = mc.getRenderViewEntity();
        if (entity == null) {
            return;
        }
        freelook$savedYaw = entity.rotationYaw;
        freelook$savedPrevYaw = entity.prevRotationYaw;
        freelook$savedPitch = entity.rotationPitch;
        freelook$savedPrevPitch = entity.prevRotationPitch;

        float yaw = FreelookMod.getCameraYaw();
        float pitch = FreelookMod.getCameraPitch();
        entity.rotationYaw = yaw;
        entity.prevRotationYaw = yaw;
        entity.rotationPitch = pitch;
        entity.prevRotationPitch = pitch;
        freelook$overridden = true;
    }

    @Inject(method = "orientCamera", at = @At("RETURN"))
    private void freelook$afterOrientCamera(float partialTicks, CallbackInfo ci) {
        if (!freelook$overridden) {
            return;
        }
        Entity entity = mc.getRenderViewEntity();
        if (entity != null) {
            entity.rotationYaw = freelook$savedYaw;
            entity.prevRotationYaw = freelook$savedPrevYaw;
            entity.rotationPitch = freelook$savedPitch;
            entity.prevRotationPitch = freelook$savedPrevPitch;
        }
        freelook$overridden = false;
    }
}
