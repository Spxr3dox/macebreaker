package com.macebreaker.mixin;

import com.macebreaker.PvpUtilsMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class AttackMixin {

    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!PvpUtilsMod.isInGame(client)) return;

        // W-tap
        if (PvpUtilsMod.wtapEnabled)
            PvpUtilsMod.wtapEndMs = System.currentTimeMillis() + 2;

        // ShiftTap
        if (PvpUtilsMod.shiftTapEnabled)
            PvpUtilsMod.shiftTapEndMs = System.currentTimeMillis() + 20;

        // AxeHit: тільки коли ціль тримає щит
        if (PvpUtilsMod.axeHitEnabled
                && PvpUtilsMod.tripleSwapState == 0
                && PvpUtilsMod.maceSwapState == 0) {
            if (target instanceof LivingEntity living && living.isBlocking()) {
                int axeSlot = findHotbarSlot(client, "axe", null);
                if (axeSlot != -1) {
                    PvpUtilsMod.savedSlot = client.player.getInventory().selectedSlot;
                    client.player.getInventory().selectedSlot = axeSlot;
                    PvpUtilsMod.axeHitState = 1;
                }
            }
        }

        // TripleSwap: тільки в повітрі
        if (PvpUtilsMod.tripleSwapEnabled
                && PvpUtilsMod.tripleSwapState == 0
                && PvpUtilsMod.maceSwapState == 0
                && !client.player.isOnGround()) {
            int maceSlot  = findHotbarSlot(client, "mace", null);
            int axeSlot   = findHotbarSlot(client, "axe", null);
            int swordSlot = findHotbarSlot(client, "sword", null);
            int[] slots   = {maceSlot, axeSlot, swordSlot};
            int count = 0;
            for (int s : slots) if (s != -1) count++;
            if (count > 0) {
                PvpUtilsMod.tripleSwapSlots  = slots;
                PvpUtilsMod.tripleSwapTarget = target;
                PvpUtilsMod.savedSlot        = client.player.getInventory().selectedSlot;
                for (int s : slots) {
                    if (s != -1) { client.player.getInventory().selectedSlot = s; break; }
                }
                PvpUtilsMod.tripleSwapState = 1;
            }
        }

        // MaceSwap
        if (PvpUtilsMod.maceSwapEnabled
                && PvpUtilsMod.tripleSwapState == 0
                && PvpUtilsMod.maceSwapState == 0) {

            // Завжди зберігаємо слот меча для повернення
            int swordSlot = findHotbarSlot(client, "sword", null);
            PvpUtilsMod.savedSlot = swordSlot != -1
                ? swordSlot
                : client.player.getInventory().selectedSlot;

            // Якщо ціль тримає щит — спочатку ламаємо щит сокирою
            if (target instanceof LivingEntity living && living.isBlocking()) {
                int hotbarAxe = findHotbarSlot(client, "axe", null);

                if (hotbarAxe == -1) {
                    // Топора немає в хотбарі — беремо з інвентаря
                    int invAxe = findInvSlot(client, "axe", null);
                    if (invAxe != -1) {
                        int replaceSlot = swordSlot != -1 ? swordSlot : 0;
                        int syncId = client.player.playerScreenHandler.syncId;
                        // SWAP: інвентар ↔ хотбар (без GUI)
                        client.interactionManager.clickSlot(
                            syncId,
                            invAxe + 9,    // slot у screen handler (інвентар = 9..35)
                            replaceSlot,   // номер хотбар-слоту (кнопка 1-9 = 0-8)
                            SlotActionType.SWAP,
                            client.player
                        );
                        hotbarAxe = replaceSlot;
                        // Запам'ятовуємо щоб повернути потім
                        PvpUtilsMod.maceSwapMovedAxe = true;
                        PvpUtilsMod.maceSwapAxeHotbarSlot = replaceSlot;
                        PvpUtilsMod.maceSwapAxeInvIndex   = invAxe; // відносний (0-26)
                    }
                }

                if (hotbarAxe != -1) {
                    // Свапаємо на сокиру — ЦЕЙ удар (HEAD inject) ламає щит
                    client.player.getInventory().selectedSlot = hotbarAxe;
                    // Наступні тіки — булави
                    PvpUtilsMod.maceSwapState = 1;
                    PvpUtilsMod.maceSwapShieldBroken = true;
                    PvpUtilsMod.maceSlotDensity = findHotbarSlot(client, "mace", "density");
                    PvpUtilsMod.maceSlotBreach  = findHotbarSlot(client, "mace", "breach");
                    return; // виходимо — удар з сокирою вже призначено
                }
            }

            // Ціль не тримає щит або топора не знайшли — звичайний MaceSwap
            int densitySlot = findHotbarSlot(client, "mace", "density");
            int breachSlot  = findHotbarSlot(client, "mace", "breach");
            if (densitySlot != -1 || breachSlot != -1) {
                PvpUtilsMod.maceSlotDensity     = densitySlot;
                PvpUtilsMod.maceSlotBreach      = breachSlot;
                PvpUtilsMod.maceSwapShieldBroken = false;
                int first = densitySlot != -1 ? densitySlot : breachSlot;
                client.player.getInventory().selectedSlot = first;
                PvpUtilsMod.maceSwapState = 1;
            }
        }
    }

    // --- helpers ---

    private static int findHotbarSlot(MinecraftClient c, String type, String enchant) {
        for (int i = 0; i < 9; i++) {
            if (match(c, c.player.getInventory().getStack(i), type, enchant)) return i;
        }
        return -1;
    }

    /** Повертає індекс відносно PlayerInventory (0-26 = рядки 1-3) */
    private static int findInvSlot(MinecraftClient c, String type, String enchant) {
        for (int i = 9; i < 36; i++) {
            if (match(c, c.player.getInventory().getStack(i), type, enchant)) return i - 9;
        }
        return -1;
    }

    private static boolean match(MinecraftClient c, net.minecraft.item.ItemStack stack, String type, String enchant) {
        var item = stack.getItem();
        boolean t = switch (type) {
            case "axe"   -> item instanceof AxeItem;
            case "mace"  -> item instanceof MaceItem;
            case "sword" -> item instanceof SwordItem;
            default -> false;
        };
        if (!t) return false;
        if (enchant == null) return true;
        return hasEnchant(c, stack, enchant);
    }

    private static boolean hasEnchant(MinecraftClient c, net.minecraft.item.ItemStack stack, String enchant) {
        if (c.world == null) return false;
        var reg = c.world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT).orElse(null);
        if (reg == null) return false;
        var key = net.minecraft.registry.RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla(enchant));
        var entry = reg.getOptional(key).orElse(null);
        if (entry == null) return false;
        return EnchantmentHelper.getLevel(entry, stack) > 0;
    }
}
