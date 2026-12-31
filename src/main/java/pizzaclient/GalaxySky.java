package pizzaclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Stars, a galaxy and planets drawn far away around you. */
public class GalaxySky {
    public static final String[] NAMES = {"Blue", "Red", "Green"};
    private static final int[] TINTS = {0x5AA0FF, 0xFF5A64, 0x50E696};
    public static int galaxy = -1; // -1 means off

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(GalaxySky::draw);
    }

    private static void draw(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (galaxy < 0 || client.level == null) return;
        // just inside your render distance, so the game's fog does not hide it
        float far = client.options.getEffectiveRenderDistance() * 16 * 0.85f;
        PoseStack.Pose pose = context.matrices().last();
        int tint = TINTS[galaxy];

        VertexConsumer nebula = buffer(context, "nebula");
        sprite(nebula, pose, far, 20, 55, 75, 38, tint, 210);
        sprite(nebula, pose, far, 110, 48, 70, 35, tint, 180);
        sprite(nebula, pose, far, 215, 62, 80, 40, tint, 210);
        sprite(nebula, pose, far, 305, 40, 60, 30, tint, 150);

        VertexConsumer stars = buffer(context, "star");
        Random random = new Random(42); // same seed, so the stars stay put
        long time = System.currentTimeMillis();
        for (int i = 0; i < 260; i++) {
            float around = random.nextFloat() * 360, up = 12 + random.nextFloat() * 76;
            float size = 0.35f + random.nextFloat() * 0.9f;
            int alpha = 170 + (int) (80 * Math.sin(time / 500.0 + i)); // twinkle
            sprite(stars, pose, far, around, up, size, size, i % 5 == 0 ? tint : 0xFFFFFF, alpha);
        }

        sprite(buffer(context, "ringed"), pose, far * 0.99f, 40, 38, 26, 26, tint, 255);
        sprite(buffer(context, "planet"), pose, far * 0.99f, 165, 30, 14, 14, 0xFFD6AA, 255);
        sprite(buffer(context, "moonlet"), pose, far * 0.99f, 255, 55, 7, 7, 0xEBEBFF, 255);
        sprite(buffer(context, "planet"), pose, far * 0.99f, 318, 26, 9, 9, tint, 255);
    }

    private static VertexConsumer buffer(WorldRenderContext context, String name) {
        Identifier id = Identifier.fromNamespaceAndPath("pizzaclient", "textures/sky/" + name + ".png");
        return context.consumers().getBuffer(RenderTypes.entityTranslucentEmissive(id));
    }

    /**
     * A flat picture facing you. around/up are angles in degrees; width/height are how many
     * degrees of the sky it covers.
     */
    private static void sprite(VertexConsumer buffer, PoseStack.Pose pose, float far, float around, float up,
                               float width, float height, int color, int alpha) {
        double yaw = Math.toRadians(around), pitch = Math.toRadians(up);
        double fx = Math.cos(pitch) * Math.sin(yaw), fy = Math.sin(pitch), fz = Math.cos(pitch) * Math.cos(yaw);
        double rx = Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -Math.sin(pitch) * Math.sin(yaw), uy = Math.cos(pitch), uz = -Math.sin(pitch) * Math.cos(yaw);
        double w = Math.tan(Math.toRadians(width / 2)) * far, h = Math.tan(Math.toRadians(height / 2)) * far;
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        // drawn from both sides so it can never be hidden by facing the wrong way
        for (int side = 0; side < 2; side++) {
            for (int n = 0; n < 4; n++) {
                int[] c = corners[side == 0 ? n : 3 - n];
                buffer.addVertex(pose,
                                (float) (fx * far + rx * w * c[0] + ux * h * c[1]),
                                (float) (fy * far + uy * h * c[1]),
                                (float) (fz * far + rz * w * c[0] + uz * h * c[1]))
                        .setColor(alpha << 24 | color)
                        .setUv((c[0] + 1) / 2f, (1 - c[1]) / 2f)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(0xF000F0)
                        .setNormal(pose, 0, 1, 0);
            }
        }
    }
}
