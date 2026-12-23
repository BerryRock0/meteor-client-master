package meteordevelopment.meteorclient.commands.commands;

import com.mojang.blaze3d.platform.NativeImage;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.screens.FileBrowserScreen;
import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.mixin.MapTextureManagerAccessor;
import net.minecraft.client.resources.MapTextureManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import meteordevelopment.meteorclient.mc.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.List;
import java.io.File;
import java.io.IOException;

public class SaveMapCommand extends Command {
    public SaveMapCommand() {
        super("save-map", "Saves a map to an image.", "sm");
    }
}
