package meteordevelopment.meteorclient.renderer.backend;

/**
 * Abstraction point for Minecraft rendering calls.
 * Implementations wrap concrete MC/GL rendering APIs.
 */
public interface RenderBackend {
    String name();
}
