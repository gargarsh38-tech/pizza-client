package pizzaclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Glowing bat wings on your own player's back. */
public class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("pizzaclient", "textures/white.png");
    // red, blue, purple, green, silver, gold: {glowing edge, skin near the edge, skin in the middle}
    private static final int[][] COLORS = {
        {0xFF3048, 0xD0101E, 0x4A0208}, {0x3C90FF, 0x1050D0, 0x020F4A}, {0xB45CFF, 0x7018C8, 0x1E0440},
        {0x30F090, 0x08A858, 0x013A1E}, {0xDCE6FF, 0x96A4C8, 0x343C58}, {0xFFC830, 0xC88408, 0x482C02}
    };
    // {how far out, how high up}: bony top edge, then pointed tips, ending back at the body
    private static final float[][] TOP = {
        {0.08f, 1.32f}, {0.45f, 1.72f}, {0.85f, 2.00f}, {1.20f, 2.10f}, {1.55f, 2.00f}
    };
    private static final float[][] TIPS = {
        {1.55f, 2.00f}, {1.72f, 1.20f}, {1.30f, 0.92f}, {0.92f, 0.66f}, {0.48f, 0.72f}, {0.08f, 1.00f}
    };
    private static final float[] MIDDLE = {0.80f, 1.50f};

    public WingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft client = Minecraft.getInstance();
        int wing = PizzaClient.wing;
        if (wing < 0 || state.isInvisible || client.player == null || state.id != client.player.getId()) return;

        float flap = (float) Math.toRadians(22 + Math.sin(state.ageInTicks * 0.13) * 16);
        float pulse = 0.85f + (float) Math.sin(state.ageInTicks * 0.2) * 0.15f;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE),
                (matrix, buffer) -> solid(matrix, buffer, COLORS[wing], flap));
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE),
                (matrix, buffer) -> glow(matrix, buffer, COLORS[wing], flap, pulse));
        pose.popPose();
    }

    /** The outside shape of one wing, with curved dips between the tips. */
    private static float[][] outline() {
        float[][] points = new float[TOP.length + (TIPS.length - 1) * 10 + 1][];
        int n = 0;
        for (float[] p : TOP) points[n++] = p;
        for (int s = 0; s + 1 < TIPS.length; s++) {
            float[] a = TIPS[s], b = TIPS[s + 1];
            for (int i = 1; i <= 10; i++) {
                float t = i / 10f, dip = (float) Math.sin(t * Math.PI) * 0.2f;
                float x = a[0] + (b[0] - a[0]) * t, y = a[1] + (b[1] - a[1]) * t;
                points[n++] = new float[] {x + (MIDDLE[0] - x) * dip, y + (MIDDLE[1] - y) * dip};
            }
        }
        points[n] = TOP[0];
        return points;
    }

    private static void solid(PoseStack.Pose matrix, VertexConsumer buffer, int[] color, float flap) {
        float[][] edge = outline();
        int[] skin = {color[2], color[1], color[1], color[2]};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i + 1 < edge.length; i++) {
                quad(matrix, buffer, side, flap, 0, new float[][] {MIDDLE, edge[i], edge[i + 1], MIDDLE}, skin);
            }
            for (float depth : new float[] {-0.01f, 0.01f}) {
                for (int i = 0; i + 1 < TOP.length; i++) {
                    stroke(matrix, buffer, side, flap, depth, TOP[i], TOP[i + 1], 0.08f, 0.07f, color[1]);
                }
                for (int tip = 1; tip <= 4; tip++) {
                    stroke(matrix, buffer, side, flap, depth, TOP[3], TIPS[tip], 0.05f, 0.012f, color[0]);
                }
            }
        }
    }

    /** The bright edge, the soft light around it and the small dots along it. */
    private static void glow(PoseStack.Pose matrix, VertexConsumer buffer, int[] color, float flap, float pulse) {
        float[][] edge = outline();
        int soft = (int) (45 * pulse) << 24 | color[0];
        int strong = (int) (110 * pulse) << 24 | color[0];
        int core = 0xFF000000 | color[0];
        for (int side = -1; side <= 1; side += 2) {
            for (float depth : new float[] {-0.016f, 0.016f}) {
                for (int i = 0; i + 1 < edge.length; i++) {
                    stroke(matrix, buffer, side, flap, depth, edge[i], edge[i + 1], 0.18f, 0.18f, soft);
                    stroke(matrix, buffer, side, flap, depth * 1.2f, edge[i], edge[i + 1], 0.08f, 0.08f, strong);
                    stroke(matrix, buffer, side, flap, depth * 1.4f, edge[i], edge[i + 1], 0.028f, 0.028f, core);
                }
                for (int i = 2; i < edge.length; i += 4) {
                    float[] p = edge[i];
                    stroke(matrix, buffer, side, flap, depth * 1.6f, new float[] {p[0] - 0.022f, p[1]},
                            new float[] {p[0] + 0.022f, p[1]}, 0.044f, 0.044f, 0xFFFFFFFF);
                }
            }
        }
    }

    /** A thick line that gets thinner from one end to the other. */
    private static void stroke(PoseStack.Pose matrix, VertexConsumer buffer, int side, float flap, float depth,
                               float[] a, float[] b, float widthA, float widthB, int color) {
        float dx = b[0] - a[0], dy = b[1] - a[1], length = (float) Math.hypot(dx, dy);
        if (length == 0) return;
        float nx = -dy / length / 2, ny = dx / length / 2;
        quad(matrix, buffer, side, flap, depth, new float[][] {
            {a[0] + nx * widthA, a[1] + ny * widthA}, {b[0] + nx * widthB, b[1] + ny * widthB},
            {b[0] - nx * widthB, b[1] - ny * widthB}, {a[0] - nx * widthA, a[1] - ny * widthA}
        }, new int[] {color, color, color, color});
    }

    private static void quad(PoseStack.Pose matrix, VertexConsumer buffer, int side, float flap, float depth,
                             float[][] corners, int[] colors) {
        for (int i = 0; i < 4; i++) {
            float x = corners[i][0];
            float out = (float) (x * Math.cos(flap)) * side;
            // the wing also curves backwards a little toward the tip
            float back = 0.16f + (float) (x * Math.sin(flap)) + x * x * 0.05f + depth;
            buffer.addVertex(matrix, out, 1.45f - corners[i][1], back)
                    .setColor((colors[i] >>> 24 == 0 ? 0xFF000000 : 0) | colors[i])
                    .setUv(0, 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0)
                    .setNormal(matrix, 0, -1, 0);
        }
    }
}
