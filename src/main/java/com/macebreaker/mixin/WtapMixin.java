package com.macebreaker.mixin;

import com.macebreaker.PvpUtilsMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Input.class)
public class WtapMixin {

    @Shadow public float movementForward;

    // Input.tick() в 1.21.4 не має параметрів
    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!PvpUtilsMod.isInGame(client)) return;
        if (!PvpUtilsMod.wtapEnabled) return;

        if (PvpUtilsMod.wtapEndMs > 0) {
            if (System.currentTimeMillis() < PvpUtilsMod.wtapEndMs) {
                this.movementForward = 0.0f;
            } else {
                PvpUtilsMod.wtapEndMs = -1;
            }
        }
    }
}
