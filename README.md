# MaceBreaker — Fabric 1.21.4

A lightweight client-side PvP utility mod for Minecraft 1.21.4 Fabric.  
No config screen — everything is toggled with keybinds in-game.

---

## Features

### ✅ AutoSprint — always on
Automatically sprints whenever you move forward. No keybind needed, always active.

---

### ⚔️ W-tap — toggle `I`
Cancels forward movement for **2ms** on every attack hit.  
Resets knockback angle to increase the distance dealt — a core PvP mechanic.  
Does **not** interfere with your actual W key state.  
- Default: **ON**

---

### 👟 ShiftTap — toggle `H`
Presses Shift for exactly **20ms** on every attack.  
Causes a brief crouch that slightly affects hitbox and movement — used in combo play.  
- Default: **OFF**

---

### 🪓 AxeHit — toggle `X`
When you attack a player who is **blocking with a shield**:
1. Swaps to an axe in your hotbar **before** the attack packet is sent
2. The hit lands with the axe — breaking the shield
3. Returns to your original slot after **1 tick**

If no axe is in the hotbar, nothing happens.  
- Default: **OFF**

---

### 🔱 TripleSwap — toggle `M`
**Only activates when you are in the air.**  
Hits with **Mace → Axe → Sword** in sequence over 3 ticks.  
Each weapon is swapped and attacked separately on the server.  
Skips any weapon not found in the hotbar.  
- Default: **OFF**

---

### 💥 MaceSwap — toggle `N`
Automatic mace combo on attack. Finds Density and Breach maces in your hotbar.

**Without shield:**
- Hit 1: Density mace
- Wait 2 ticks
- Hit 2: Breach mace
- Returns to **sword**

**With shield (enemy is blocking):**
1. If no axe in hotbar — silently moves axe from inventory to hotbar (no GUI open)
2. Hit 1: Axe — **breaks the shield**
3. Hit 2: Density mace
4. Hit 3: Breach mace
5. Returns to **sword**, axe returned to inventory

All without opening any inventory screen.  
- Default: **OFF**

---

## HUD

| Element | Location | Description |
|---|---|---|
| FPS / Ping | Bottom-right | Color-coded: 🟢 good / 🟡 okay / 🔴 bad |
| W-tap | Top-right | ON (green) / OFF (red) |
| ShiftTap | Top-right | ON (green) / OFF (red) |
| AxeHit | Top-right | ON (green) / OFF (red) |
| TripleSwap | Top-right | ON (green) / OFF (red) |
| MaceSwap | Top-right | ON (green) / OFF (red) |
| Toggle message | Center screen | Appears for 2s when toggling any feature |

---

## Keybinds

| Key | Action |
|---|---|
| `I` | Toggle W-tap |
| `H` | Toggle ShiftTap |
| `X` | Toggle AxeHit |
| `M` | Toggle TripleSwap |
| `N` | Toggle MaceSwap |

All keybinds can be rebound in **Options → Controls → PvP Utils**.

---

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.21.4 |
| Fabric Loader | 0.16.9+ |
| Fabric API | 0.119.2+ |
| Java | 21+ |

---

## Building

```
.\gradlew.bat build
```

Output: `build/libs/pvp-utils-1.0.0.jar`

---

## Notes

- AxeHit, TripleSwap and MaceSwap work by swapping the selected hotbar slot **before** the attack packet is sent — the server receives the hit with the correct weapon
- MaceSwap inventory axe move uses `SlotActionType.SWAP` — no GUI is opened, single packet
- All features are client-side only

---

*MaceBreaker — Made for Fabric 1.21.4 by Zhenya*
