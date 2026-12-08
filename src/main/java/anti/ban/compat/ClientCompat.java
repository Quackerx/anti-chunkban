package anti.ban.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

/**
 * Small version-specific bridge for client APIs that were renamed between
 * Minecraft versions. Each version sub-project supplies its own copy of this
 * class; the shared mixins only call these helpers.
 */
public final class ClientCompat {
    private ClientCompat() {
    }

    public static void sendMessage(Component message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }

    public static int getSelectedSlot(LocalPlayer player) {
        return player.getInventory().getSelectedSlot();
    }

    public static void closeScreen(Minecraft minecraft) {
        minecraft.setScreenAndShow(null);
    }

    public static void dropSelectedItem() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gameMode == null) {
            return;
        }

        LocalPlayer player = minecraft.player;
        int inventorySlot = getSelectedSlot(player) + 36;
        minecraft.gameMode.handleContainerInput(player.containerMenu.containerId, inventorySlot, 1, ContainerInput.THROW, player);
    }
}
