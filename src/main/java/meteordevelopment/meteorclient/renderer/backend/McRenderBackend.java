package meteordevelopment.meteorclient.renderer.backend;

public final class McRenderBackend implements RenderBackend {
    public static final McRenderBackend INSTANCE = new McRenderBackend();

    private McRenderBackend() {}

    @Override
    public String name() {
        return "minecraft";
    }
}
