package anti.ban.mixin;

import anti.ban.compat.ClientCompat;
import com.mojang.serialization.DataResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.zip.Deflater;

import static anti.ban.Saver.dropsEnabled;
import static anti.ban.Saver.signEnabled;

@Mixin(BookEditScreen.class)
public class BookEditScreenMixin extends Screen {

    // Lets you fill the book, drop it and sign it

    @Shadow
    @Final
    private ItemStack book;

    protected BookEditScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void MaxButtonCooked(CallbackInfo ci) {

        Random rand = new Random();
        int randomNum = rand.nextInt(Integer.MAX_VALUE);

        int xPos = (int) (this.width * 0.01);
        int yPos = (int) (this.height * 0.50);

        Callable<Character> charProvider2 = () -> (char) (rand.nextInt(0xD7FF - 0x20) + 0x20); // Generates a random charater

        Callable<String> pageGenerator = () -> {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 256; i++) { // 256 characters, bypasses grimAC
                builder.append(charProvider2.call());
            }
            return builder.toString();
        };

        Callable<String> pageGenerator2 = () -> {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 512; i++) { // 512, Max for paper when using random chinese chars
                builder.append(charProvider2.call());
            }
            return builder.toString();
        };

        Callable<String> pageGenerator3 = () -> {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 1024; i++) {
                builder.append(charProvider2.call());
            }
            return builder.toString();
        };

        List<String> generatedPages = new ArrayList<>();
        for (int i = 0; i < 100; i++) { // 100 Pages
            try {
                generatedPages.add(pageGenerator.call());
            } catch (Exception e) {
                generatedPages.add("");
            }
        }

        List<String> generatedPages2 = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            try {
                generatedPages2.add(pageGenerator2.call());
            } catch (Exception e) {
                generatedPages2.add("");
            }
        }

        List<String> generatedPages3 = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            try {
                generatedPages3.add(pageGenerator3.call());
            } catch (Exception e) {
                generatedPages3.add("");
            }
        }

        Button SignButton = Button.builder(Component.nullToEmpty(signEnabled ? "Sign: ON" : "Sign: OFF"), btn -> {
                            signEnabled = !signEnabled;
                            btn.setMessage(Component.nullToEmpty("Sign: " + (signEnabled ? "ON" : "OFF")));
                        }).pos(xPos, yPos + 25).size(110, 20).build(); // IF you don't know what this is, then I don't know either
        this.addRenderableWidget(SignButton); // Adds the button

        Button DropButton = Button.builder(Component.nullToEmpty(dropsEnabled ? "Drop: ON" : "Drop: OFF"), btn -> {
                            dropsEnabled = !dropsEnabled;
                            btn.setMessage(Component.nullToEmpty("Drop: " + (dropsEnabled ? "ON" : "OFF")));
                        }).pos(xPos, yPos).size(110, 20).build();
        this.addRenderableWidget(DropButton);

        Button sizeButton = Button.builder(Component.nullToEmpty("Check Size"), button -> {

            ItemStack stack = this.book;

            if (stack.isEmpty() || this.minecraft.player == null) {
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

        // Chunkban book creation

        Button sButton = Button.builder(Component.nullToEmpty("75KB"), button -> { // Fills the book with the generated data
                            ServerboundEditBookPacket MaxPacket;

                            if (this.minecraft.player == null || this.minecraft.getConnection() == null) return;
                            
                            if (signEnabled) {
                                MaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages, Optional.of("Book #" + randomNum)); // Generate the packet
                            } else {
                                MaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages, Optional.empty()); // Generate the packet (no sign)
                            }

                            this.minecraft.getConnection().send(MaxPacket); // Sends the packet
                            ClientCompat.closeScreen(this.minecraft); // closes the book

                            if (dropsEnabled) { // Drops the book if drop enabled
                                ClientCompat.dropSelectedItem();
                            }

                        }).pos(xPos, yPos - 100).size(70, 20).build();


        this.addRenderableWidget(sButton); // Add the button


        // 150KB PaperMC book creation


        Button PaperMaxButton2 = Button.builder(
                        Component.nullToEmpty("150KB"),
                        button -> {
                            ServerboundEditBookPacket PaperMaxPacket;

                            if (this.minecraft.player == null || this.minecraft.getConnection() == null) return;

                            if (signEnabled) {
                                PaperMaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages2, Optional.of("512 book #" + randomNum));
                            } else {
                                PaperMaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages2, Optional.empty());
                            }

                            this.minecraft.getConnection().send(PaperMaxPacket);
                            ClientCompat.closeScreen(this.minecraft);

                            if (dropsEnabled) {
                                ClientCompat.dropSelectedItem();
                            }

                        }
                ).pos(xPos, yPos - 75)
                .size(70, 20)
                .build();

        this.addRenderableWidget(PaperMaxButton2);


        // 200KB PaperMC book creation

        PrimitiveIterator.OfInt oneByte = rand.ints(0x21, 0x80).iterator();
        PrimitiveIterator.OfInt twoBytes = rand.ints(0x0080, 0x0800).iterator();
        PrimitiveIterator.OfInt threeBytes = rand.ints(0x0800, 0xD800).iterator();

        List<String> generatedPages4 = new ArrayList<>(); // Carefully loaded pages to reach the absolute maximum size
        StringBuilder page = new StringBuilder();

        for (int pageIndex = 0; pageIndex < 100; pageIndex++) {
            if (pageIndex < 50) {
                page.appendCodePoint(threeBytes.nextInt());
                for (int i = 1; i < 1024; i++) {
                    page.appendCodePoint(oneByte.nextInt());
                }
            } else if (pageIndex == 50) {
                for (int i = 0; i < 110; i++) {
                    page.appendCodePoint(threeBytes.nextInt());
                }
                page.appendCodePoint(twoBytes.nextInt());
                for (int i = 0; i < 913; i++) {
                    page.appendCodePoint(oneByte.nextInt());
                }
            } else {
                for (int i = 0; i < 1024; i++) {
                    page.appendCodePoint(threeBytes.nextInt());
                }
            }

            generatedPages4.add(page.toString());
            page.setLength(0);
        }

        Button PaperMaxButton = Button.builder(
                        Component.nullToEmpty("200KB"),
                        button -> {
                            ServerboundEditBookPacket PaperMaxPacket;

                            if (this.minecraft.player == null || this.minecraft.getConnection() == null) return;

                            if (signEnabled) {
                                PaperMaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages4, Optional.of("Max book #" + randomNum));
                            } else {
                                PaperMaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages4, Optional.empty());
                            }

                            this.minecraft.getConnection().send(PaperMaxPacket);
                            ClientCompat.closeScreen(this.minecraft);

                            if (dropsEnabled) {
                                ClientCompat.dropSelectedItem();
                            }

                        }
                ).pos(xPos, yPos - 50)
                .size(70, 20)
                .build();

        this.addRenderableWidget(PaperMaxButton);


        Button maxButton = Button.builder(
                        Component.nullToEmpty("300KB"),
                        button -> {
                            ServerboundEditBookPacket MaxPacket;

                            if (this.minecraft.player == null || this.minecraft.getConnection() == null) return;

                            if (signEnabled) {
                                MaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages3, Optional.of("Max Book #" + randomNum));
                            } else {
                                MaxPacket = new ServerboundEditBookPacket(ClientCompat.getSelectedSlot(this.minecraft.player), generatedPages3, Optional.empty());
                            }

                            this.minecraft.getConnection().send(MaxPacket);
                            ClientCompat.closeScreen(this.minecraft);

                            if (dropsEnabled) {
                                ClientCompat.dropSelectedItem();
                            }

                        }
                ).pos(xPos, yPos - 25)
                .size(70, 20)
                .build();

        this.addRenderableWidget(maxButton);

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
