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
public class SprintMixin {

    @Shadow public float movementForward;

    @Inject(method = "tick", at = @At("TAIL"))
    private void autoSprint(CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!PvpUtilsMod.isInGame(client)) return;
        if (this.movementForward > 0.0f
                && PvpUtilsMod.wtapEndMs <= 0
                && !client.player.isSprinting()) {
            client.player.setSprinting(true);
        }
    }
}
