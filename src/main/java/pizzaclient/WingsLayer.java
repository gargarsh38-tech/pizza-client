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

/** Smooth, detailed wings on your own player's back. */
public class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("pizzaclient", "textures/white.png");
    // silver, gold: {bright top, deeper bottom, bone, outline}
    private static final int[][] COLORS = {
        {0xEEF3FF, 0x8E9BC4, 0xFFFFFF, 0x4A5378},
        {0xFFE680, 0xE08A12, 0xFFF6C8, 0x7A4A05}
    };

    // {how far out, how high up}. The top is one smooth arch from the shoulder to the tip.
    private static final float[][] TOP = {
        {0.08f, 1.32f}, {0.30f, 1.62f}, {0.55f, 1.86f}, {0.85f, 2.02f}, {1.12f, 2.02f},
        {1.38f, 1.86f}, {1.55f, 1.62f}, {1.66f, 1.34f}
    };
    // feather points along the bottom, from the tip back to the body
    private static final float[][] POINTS = {
        {1.66f, 1.34f}, {1.40f, 0.98f}, {1.08f, 0.76f}, {0.74f, 0.66f}, {0.40f, 0.70f}, {0.08f, 1.00f}
    };

    public WingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft client = Minecraft.getInstance();
        int wing = PizzaClient.wing;
        if (wing < 0 || state.isInvisible || client.player == null || state.id != client.player.getId()) return;

        float flap = (float) Math.toRadians(24 + Math.sin(state.ageInTicks * 0.13) * 18);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE),
                (matrix, buffer) -> build(matrix, buffer, COLORS[wing], flap));
        pose.popPose();
    }

    private static void build(PoseStack.Pose matrix, VertexConsumer buffer, int[] color, float flap) {
        // bottom edge: curved scallops between the feather points
        float[][] bottom = new float[(POINTS.length - 1) * 10 + 1][];
        for (int s = 0; s < POINTS.length - 1; s++) {
            float[] a = POINTS[s], b = POINTS[s + 1];
            for (int i = 0; i <= 10; i++) {
                float t = i / 10f, lift = (float) Math.sin(t * Math.PI) * 0.17f;
                bottom[s * 10 + i] = new float[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t + lift};
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            // skin: thin strips between the top arch and the scalloped edge
            float previousX = 0.08f, previousTop = 1.32f, previousBottom = 1.00f;
            for (int i = 1; i <= 64; i++) {
                float x = 0.08f + (1.66f - 0.08f) * i / 64;
                float top = height(TOP, x), low = Math.min(top, height(bottom, x));
                quad(matrix, buffer, side, flap, 0,
                        new float[][] {{previousX, previousTop}, {x, top}, {x, low}, {previousX, previousBottom}},
                        new int[] {color[0], color[0], color[1], color[1]});
                previousX = x;
                previousTop = top;
                previousBottom = low;
            }
            // outline, then the bones, drawn on both faces of the skin
            for (float depth : new float[] {-0.008f, 0.008f}) {
                for (int i = 0; i + 1 < bottom.length; i++) {
                    stroke(matrix, buffer, side, flap, depth, bottom[i], bottom[i + 1], 0.035f, 0.035f, color[3]);
                }
                for (int i = 0; i + 1 < TOP.length; i++) {
                    stroke(matrix, buffer, side, flap, depth, TOP[i], TOP[i + 1], 0.13f, 0.11f, color[3]);
                    stroke(matrix, buffer, side, flap, depth * 1.6f, TOP[i], TOP[i + 1], 0.07f, 0.06f, color[2]);
                }
                float[] joint = TOP[3];
                for (int p = 1; p <= 4; p++) {
                    stroke(matrix, buffer, side, flap, depth, joint, POINTS[p], 0.07f, 0.02f, color[3]);
                    stroke(matrix, buffer, side, flap, depth * 1.6f, joint, POINTS[p], 0.035f, 0.008f, color[2]);
                }
            }
        }
    }

    /** How high a line of points is at distance x. */
    private static float height(float[][] line, float x) {
        for (int i = 0; i + 1 < line.length; i++) {
            float[] a = line[i], b = line[i + 1];
            if ((x - a[0]) * (x - b[0]) <= 0 && a[0] != b[0]) return a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0]);
        }
        return line[line.length - 1][1];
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
                    .setColor(0xFF000000 | colors[i])
                    .setUv(0, 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0)
                    .setNormal(matrix, 0, -1, 0);
        }
    }
}
