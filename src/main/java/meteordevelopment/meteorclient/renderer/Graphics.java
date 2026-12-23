package meteordevelopment.meteorclient.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import meteordevelopment.meteorclient.mc.Vanilla;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/**
 * Graphics abstraction facade.
 * Centralizes Minecraft graphics/render calls so call sites depend on one project-owned API.
 */
public final class Graphics {
    private Graphics() {}

    public static void renderTexture(Object renderer2D, McTexture texture) {
        Vanilla.renderTexture((meteordevelopment.meteorclient.renderer.Renderer2D) renderer2D, texture);
    }

    public static McTexture createTexture(Supplier<String> name, NativeImage image) {
        return Vanilla.createTexture(name, image);
    }

    public static void registerTexture(Identifier id, McTexture texture) {
        Vanilla.registerTexture(id, texture);
    }
}
