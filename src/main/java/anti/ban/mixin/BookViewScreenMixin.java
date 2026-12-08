package anti.ban.mixin;

import anti.ban.compat.ClientCompat;
import com.mojang.serialization.DataResult;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;


@Mixin(BookViewScreen.class)
public abstract class BookViewScreenMixin extends Screen {

    protected BookViewScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addCopyButton(CallbackInfo ci) {
        int xPos = (int) (this.width * 0.01);
        int yPos = (int) (this.height * 0.50);

        Button sizeButton = Button.builder(Component.nullToEmpty("Check Size"), button -> {

            if (this.minecraft.player == null) return;

            ItemStack stack = this.minecraft.player.getMainHandItem();

            if (stack.isEmpty()) {
                return;
            }

            long totalBytes = 0;

            try {
                DataResult<Tag> result = ItemStack.CODEC.encodeStart(this.minecraft.player.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack);

                if (result instanceof DataResult.Success<Tag> success) {
                    Tag nbt = success.value();

                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    DataOutputStream dataOutput = new DataOutputStream(output);

                    nbt.write(dataOutput);
                    dataOutput.flush();

                    byte[] data = output.toByteArray();

                    totalBytes = data.length;
                }
            } catch (Exception ignored) {
            }

            ClientCompat.sendMessage(Component.literal("§e[ACB] §aSize: " + formatBytes(totalBytes)));

        }).pos(xPos, yPos + 50).size(110, 20).build();
        this.addRenderableWidget(sizeButton);
    }

    @Unique
    private static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"B", "KB", "MB", "GB", "TB", "PB"};
        int unitIndex = 0;
        while (value >= 1024 && unitIndex < units.length - 1) {
            value /= 1024.0;
            unitIndex++;
        }
        return String.format("%.2f %s", value, units[unitIndex]);
    }
}
