package com.macebreaker;

import com.macebreaker.mixin.KeyBindingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

public class PvpUtilsMod implements ClientModInitializer {

    public static final String MOD_ID = "pvputils";
    public static final Random RANDOM = new Random();

    // W-tap
    public static long    wtapEndMs       = -1;
    public static boolean wtapEnabled     = true;

    // ShiftTap
    public static long    shiftTapEndMs   = -1;
    public static boolean shiftTapEnabled = false;

    // AxeHit (тільки при щиті)
    public static int     axeHitState     = 0;
    public static int     savedSlot       = 0;
    public static boolean axeHitEnabled   = false;

    // TripleSwap (тільки в повітрі)
    public static boolean tripleSwapEnabled = false;
    public static int     tripleSwapState   = 0;
    public static int[]   tripleSwapSlots   = new int[]{-1,-1,-1};
    public static Entity  tripleSwapTarget  = null;

    // MaceSwap (N)
    public static boolean maceSwapEnabled      = false;
    public static int     maceSwapState        = 0;
    public static int     maceSlotDensity      = -1;
    public static int     maceSlotBreach       = -1;
    public static boolean maceSwapShieldBroken = false; // чи потрібно бити сокирою першою
    // Якщо топор перемістили з інвентаря
    public static boolean maceSwapMovedAxe       = false;
    public static int     maceSwapAxeHotbarSlot  = -1;
    public static int     maceSwapAxeInvIndex    = -1;  // відносний індекс (0-26)

    // HUD message
    private static int    messageTimer = 0;
    private static String messageText  = "";
    private static int    messageColor = 0x55FF55;

    private static KeyBinding wtapKey;
    private static KeyBinding shiftTapKey;
    private static KeyBinding axeHitKey;
    private static KeyBinding tripleSwapKey;
    private static KeyBinding maceSwapKey;

    public static boolean isInGame(MinecraftClient c) {
        return c.player != null
            && c.world != null
            && c.currentScreen == null
            && c.getNetworkHandler() != null
            && c.player.isAlive();
    }

    public static InputUtil.Key getBoundKey(KeyBinding kb) {
        return ((KeyBindingAccessor) kb).getBoundKey();
    }

    private static void msg(String text, int color) {
        messageText = text; messageColor = color; messageTimer = 40;
    }

    @Override
    public void onInitializeClient() {

        wtapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pvputils.wtap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, "PvP Utils"));
        shiftTapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pvputils.shifttap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "PvP Utils"));
        axeHitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pvputils.axehit", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "PvP Utils"));
        tripleSwapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pvputils.tripleswap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "PvP Utils"));
        maceSwapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pvputils.maceswap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "PvP Utils"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (wtapKey.wasPressed()) {
                wtapEnabled = !wtapEnabled;
                msg("W-tap " + (wtapEnabled ? "ON" : "OFF"), wtapEnabled ? 0x55FF55 : 0xFF5555);
                if (!wtapEnabled) wtapEndMs = -1;
            }
            while (shiftTapKey.wasPressed()) {
                shiftTapEnabled = !shiftTapEnabled;
                msg("ShiftTap " + (shiftTapEnabled ? "ON" : "OFF"), shiftTapEnabled ? 0x55FF55 : 0xFF5555);
                if (!shiftTapEnabled) shiftTapEndMs = -1;
            }
            while (axeHitKey.wasPressed()) {
                axeHitEnabled = !axeHitEnabled;
                msg("AxeHit " + (axeHitEnabled ? "ON" : "OFF"), axeHitEnabled ? 0x55FF55 : 0xFF5555);
            }
            while (tripleSwapKey.wasPressed()) {
                tripleSwapEnabled = !tripleSwapEnabled;
                msg("TripleSwap " + (tripleSwapEnabled ? "ON" : "OFF"), tripleSwapEnabled ? 0x55FF55 : 0xFF5555);
                if (!tripleSwapEnabled) tripleSwapState = 0;
            }
            while (maceSwapKey.wasPressed()) {
                maceSwapEnabled = !maceSwapEnabled;
                msg("MaceSwap " + (maceSwapEnabled ? "ON" : "OFF"), maceSwapEnabled ? 0x55FF55 : 0xFF5555);
                if (!maceSwapEnabled) maceSwapState = 0;
            }

            if (messageTimer > 0) messageTimer--;

            if (!isInGame(client)) {
                wtapEndMs = -1; shiftTapEndMs = -1;
                axeHitState = 0; tripleSwapState = 0; maceSwapState = 0;
                return;
            }

            long now = System.currentTimeMillis();

            // SHIFT TAP
            if (shiftTapEnabled && shiftTapEndMs > 0) {
                if (now < shiftTapEndMs) {
                    KeyBinding.setKeyPressed(getBoundKey(client.options.sneakKey), true);
                } else {
                    KeyBinding.setKeyPressed(getBoundKey(client.options.sneakKey), false);
                    shiftTapEndMs = -1;
                }
            }

            // AXE HIT: повертаємо слот через 1 тік
            if (axeHitState > 0) {
                axeHitState--;
                if (axeHitState == 0) {
                    client.player.getInventory().selectedSlot = savedSlot;
                }
            }

            // TRIPLE SWAP: удари 2 і 3 в наступних тіках
            if (tripleSwapState > 0 && tripleSwapTarget != null) {
                if (tripleSwapState <= 3) {
                    int idx = tripleSwapState - 1;
                    while (idx < 3 && tripleSwapSlots[idx] == -1) idx++;
                    if (idx < 3 && tripleSwapState > 1) {
                        client.player.getInventory().selectedSlot = tripleSwapSlots[idx];
                        client.interactionManager.attackEntity(client.player, tripleSwapTarget);
                    }
                    tripleSwapState++;
                } else {
                    client.player.getInventory().selectedSlot = savedSlot;
                    tripleSwapState = 0;
                    tripleSwapTarget = null;
                }
            }

            // MACE SWAP
            // Схема (без щита):  [HEAD: Density] → тік1: чекаємо → тік2: Breach → тік3: повернення
            // Схема (щит):       [HEAD: Axe→ломає щит] → тік1: Density → тік2: Breach → тік3: повернення
            if (maceSwapState > 0) {
                if (maceSwapState == 1) {
                    if (maceSwapShieldBroken) {
                        // Щит зламано — тепер б'ємо Density
                        if (maceSlotDensity != -1) {
                            client.player.getInventory().selectedSlot = maceSlotDensity;
                            client.interactionManager.attackEntity(client.player,
                                client.targetedEntity != null ? client.targetedEntity :
                                client.player);
                        }
                    }
                    // (без щита: чекаємо)
                    maceSwapState = 2;
                } else if (maceSwapState == 2) {
                    // Breach
                    if (maceSlotBreach != -1 && maceSlotBreach != maceSlotDensity) {
                        client.player.getInventory().selectedSlot = maceSlotBreach;
                    }
                    maceSwapState = 3;
                } else if (maceSwapState == 3) {
                    // Повертаємо на меч
                    client.player.getInventory().selectedSlot = savedSlot;
                    // Якщо топор перемістили — повертаємо назад в інвентар
                    if (maceSwapMovedAxe && maceSwapAxeHotbarSlot != -1) {
                        int syncId = client.player.playerScreenHandler.syncId;
                        client.interactionManager.clickSlot(
                            syncId,
                            maceSwapAxeInvIndex + 9,  // screen handler slot
                            maceSwapAxeHotbarSlot,
                            net.minecraft.screen.slot.SlotActionType.SWAP,
                            client.player
                        );
                        maceSwapMovedAxe      = false;
                        maceSwapAxeHotbarSlot = -1;
                        maceSwapAxeInvIndex   = -1;
                    }
                    maceSwapShieldBroken = false;
                    maceSwapState = 0;
                }
            }
        });

        // HUD
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.getDebugHud().shouldShowDebugHud()) return;

            int screenW = client.getWindow().getScaledWidth();
            int screenH = client.getWindow().getScaledHeight();

            // FPS / Ping — правий нижній кут
            int fps  = client.getCurrentFps();
            int ping = 0;
            PlayerListEntry entry = client.player.networkHandler
                .getPlayerListEntry(client.player.getUuid());
            if (entry != null) ping = entry.getLatency();

            int fpsColor  = fps  > 60 ? 0x55FF55 : (fps  > 30 ? 0xFFFF55 : 0xFF5555);
            int pingColor = ping < 50 ? 0x55FF55 : (ping < 150 ? 0xFFFF55 : 0xFF5555);

            int y = screenH - 22;
            int fw0 = client.textRenderer.getWidth("FPS: " + fps + "  Ping: " + ping + "ms");
            int xS  = screenW - fw0 - 6;
            drawContext.fill(xS - 3, y - 2, screenW - 3, y + 10, 0x88000000);
            drawContext.drawText(client.textRenderer,
                Text.literal("FPS: ").append(Text.literal(String.valueOf(fps)).withColor(fpsColor)),
                xS, y, 0xFFFFFF, true);
            int fw = client.textRenderer.getWidth("FPS: " + fps + "  ");
            drawContext.drawText(client.textRenderer,
                Text.literal("Ping: ").append(Text.literal(ping + "ms").withColor(pingColor)),
                xS + fw, y, 0xFFFFFF, true);

            // Модулі — правий верхній кут
            String[] labels = { "W-tap", "ShiftTap", "AxeHit", "TripleSwap", "MaceSwap" };
            boolean[] states = { wtapEnabled, shiftTapEnabled, axeHitEnabled, tripleSwapEnabled, maceSwapEnabled };
            for (int i = 0; i < labels.length; i++) {
                int col = states[i] ? 0x55FF55 : 0xFF5555;
                int lw  = client.textRenderer.getWidth(labels[i]);
                int xL  = screenW - lw - 6;
                int yL  = 4 + i * 14;
                drawContext.fill(xL - 3, yL - 1, screenW - 3, yL + 10, 0x88000000);
                drawContext.drawText(client.textRenderer,
                    Text.literal(labels[i]).withColor(col), xL, yL + 1, col, true);
            }

            // Toggle повідомлення — по центру
            if (messageTimer > 0) {
                int alpha = messageTimer < 10 ? (int)(255 * (messageTimer / 10.0)) : 255;
                int color = (alpha << 24) | (messageColor & 0x00FFFFFF);
                int tw    = client.textRenderer.getWidth(messageText);
                int xMsg  = (screenW - tw) / 2;
                int yMsg  = screenH / 2 - 20;
                drawContext.fill(xMsg - 4, yMsg - 2, xMsg + tw + 4, yMsg + 11, (alpha / 2) << 24);
                drawContext.drawText(client.textRenderer,
                    Text.literal(messageText).withColor(color), xMsg, yMsg, color, true);
            }
        });
    }
}
