package pl.swaphand;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

public class SwapHandClient implements ClientModInitializer {
    /** Numer drugiej reki w akcji SWAP. */
    private static final int OFFHAND_BUTTON = 40;

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.swaphand.swap", InputConstants.KEY_B, "key.categories.misc"));

        // Bez otwartego GUI
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                LocalPlayer player = client.player;
                if (player != null && !player.isSpectator()) {
                    swapWithPacket(player);
                }
            }
        });

        // Z otwartym ekwipunkiem, skrzynia, piecem itd.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) {
                return;
            }
            ScreenKeyboardEvents.allowKeyPress(screen).register((current, keyCode, scanCode, modifiers) -> {
                if (!key.matches(keyCode, scanCode)) {
                    return true;
                }
                // Nie przeszkadzaj w pisaniu (kowadlo, wyszukiwarka)
                if (current.getFocused() instanceof EditBox box && box.canConsumeInput()) {
                    return true;
                }
                swapInScreen(client, current instanceof CreativeModeInventoryScreen);
                return false;
            });
        });
    }

    private static void swapInScreen(Minecraft client, boolean creativeScreen) {
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null || player.isSpectator()) {
            return;
        }
        if (creativeScreen) {
            swapWithPacket(player);
            return;
        }
        Inventory inventory = player.getInventory();
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container == inventory && slot.getContainerSlot() == inventory.selected) {
                client.gameMode.handleInventoryMouseClick(player.containerMenu.containerId,
                        slot.index, OFFHAND_BUTTON, ClickType.SWAP, player);
                return;
            }
        }
        // To GUI nie pokazuje paska przedmiotow
        swapWithPacket(player);
    }

    private static void swapWithPacket(LocalPlayer player) {
        player.connection.send(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
    }
}
