package com.macebreaker;

import net.minecraft.client.MinecraftClient;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.AxeItem;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class WeaponUtil {

    /**
     * Знаходить слот у хотбарі (0-8).
     * type:    "axe" | "mace" | "sword"
     * enchant: "density" | "breach" | null (будь-яка)
     * Повертає -1 якщо не знайдено.
     */
    public static int findSlot(MinecraftClient client, String type, String enchant) {
        for (int i = 0; i < 9; i++) {
            var stack = client.player.getInventory().getStack(i);
            var item  = stack.getItem();

            boolean typeMatch = switch (type) {
                case "axe"   -> item instanceof AxeItem;
                case "mace"  -> item instanceof MaceItem;
                case "sword" -> item instanceof SwordItem;
                default -> false;
            };
            if (!typeMatch) continue;
            if (enchant == null) return i;

            // Перевіряємо чарівність
            if (client.world == null) return i;
            var registry = client.world.getRegistryManager()
                .getOptional(RegistryKeys.ENCHANTMENT).orElse(null);
            if (registry == null) return i;

            var enchKey   = RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla(enchant));
            var enchEntry = registry.getOptional(enchKey).orElse(null);
            if (enchEntry == null) return i;

            if (EnchantmentHelper.getLevel(enchEntry, stack) > 0) return i;
        }
        return -1;
    }
}
