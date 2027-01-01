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

/** Swirling colored energy drawn far away around you. */
public class GalaxySky {
    public static final String[] NAMES = {"Blue", "Red", "Green"};
    private static final int[] TINTS = {0x3C82FF, 0xFF2D46, 0x28E682};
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

        long time = System.currentTimeMillis();

        // two layers of swirling energy that slowly drift in opposite directions
        VertexConsumer energy = buffer(context, "energy");
        dome(energy, pose, far, (time % 240000) / 240000f, tint, 235, 0);
        dome(energy, pose, far * 0.99f, -(time % 400000) / 400000f + 0.37f, tint, 140, 25);

        // little glowing embers
        VertexConsumer stars = buffer(context, "star");
        Random random = new Random(42); // same seed, so they stay put
        for (int i = 0; i < 180; i++) {
            float around = random.nextFloat() * 360, up = 10 + random.nextFloat() * 70;
            float size = 0.3f + random.nextFloat() * 0.7f;
            int alpha = 170 + (int) (80 * Math.sin(time / 500.0 + i)); // twinkle
            sprite(stars, pose, far * 0.97f, around, up, size, size, i % 3 == 0 ? 0xFFFFFF : tint, alpha);
        }
    }

    /** Wraps the energy picture all around the sky, fading out near the ground. */
    private static void dome(VertexConsumer buffer, PoseStack.Pose pose, float far, float scroll, int color,
                             int strength, float turn) {
        float[] ups = {3, 14, 28, 45, 65, 88};
        float[] fade = {0, 0.75f, 1, 1, 0.7f, 0};
        int pieces = 36;
        for (int ring = 0; ring + 1 < ups.length; ring++) {
            for (int i = 0; i < pieces; i++) {
                int[][] corners = {{i, ring}, {i + 1, ring}, {i + 1, ring + 1}, {i, ring + 1}};
                for (int side = 0; side < 2; side++) {
                    for (int n = 0; n < 4; n++) {
                        int[] c = corners[side == 0 ? n : 3 - n];
                        double yaw = Math.toRadians(c[0] * 360.0 / pieces + turn);
                        double pitch = Math.toRadians(ups[c[1]]);
                        buffer.addVertex(pose, (float) (Math.cos(pitch) * Math.sin(yaw) * far),
                                        (float) (Math.sin(pitch) * far),
                                        (float) (Math.cos(pitch) * Math.cos(yaw) * far))
                                .setColor((int) (strength * fade[c[1]]) << 24 | color)
                                .setUv(c[0] * 3f / pieces + scroll, 1 - ups[c[1]] / 90f)
                                .setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(0xF000F0)
                                .setNormal(pose, 0, 1, 0);
                    }
                }
            }
        }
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
