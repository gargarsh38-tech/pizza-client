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

/** Solid, blocky wings drawn on your own player's back. */
public class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("pizzaclient", "textures/white.png");
    private static final int[] COLORS = {0xB8C0D4, 0xFACC15};
    private static final float PIXEL = 0.09f;

    // {how far out, how high up}: arched top edge, then a jagged bottom edge
    private static final float[][] OUTLINE = {
        {0.10f, 1.30f}, {0.40f, 1.65f}, {0.70f, 1.90f}, {1.00f, 2.00f}, {1.30f, 1.85f}, {1.50f, 1.55f},
        {1.35f, 1.20f}, {1.20f, 1.50f}, {1.05f, 1.05f}, {0.90f, 1.40f}, {0.72f, 0.90f}, {0.58f, 1.25f},
        {0.42f, 0.85f}, {0.30f, 1.15f}, {0.10f, 1.00f}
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

        float flap = (float) Math.toRadians(25 + Math.sin(state.ageInTicks * 0.15) * 20);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE), (matrix, buffer) -> {
            for (float x = 0.10f; x < 1.50f; x += PIXEL) {
                float middle = x + PIXEL / 2, top = -10, bottom = 10;
                // find where this column crosses the outline
                for (int i = 0; i < OUTLINE.length; i++) {
                    float[] a = OUTLINE[i], b = OUTLINE[(i + 1) % OUTLINE.length];
                    if ((a[0] <= middle && middle < b[0]) || (b[0] <= middle && middle < a[0])) {
                        float h = a[1] + (b[1] - a[1]) * (middle - a[0]) / (b[0] - a[0]);
                        top = Math.max(top, h);
                        bottom = Math.min(bottom, h);
                    }
                }
                if (top < bottom) continue;
                int column = Math.round(x / PIXEL);
                int color = COLORS[wing];
                int dark = shade(color, 0.6f);
                for (int side = -1; side <= 1; side += 2) {
                    // bone along the top, then the wing skin with a few darker ribs
                    quad(matrix, buffer, side, x, top, top - PIXEL, flap, light, dark);
                    quad(matrix, buffer, side, x, top - PIXEL, bottom, flap, light,
                            column % 4 == 0 ? shade(color, 0.75f) : color);
                }
            }
        });
        pose.popPose();
    }

    private static int shade(int color, float amount) {
        int r = (int) ((color >> 16 & 255) * amount);
        int g = (int) ((color >> 8 & 255) * amount);
        int b = (int) ((color & 255) * amount);
        return r << 16 | g << 8 | b;
    }

    private static void quad(PoseStack.Pose matrix, VertexConsumer buffer, int side, float x, float top,
                             float bottom, float flap, int light, int color) {
        float[][] corners = {{x, top}, {x + PIXEL, top}, {x + PIXEL, bottom}, {x, bottom}};
        for (float[] c : corners) {
            float out = (float) (c[0] * Math.cos(flap)) * side;
            float back = 0.16f + (float) (c[0] * Math.sin(flap));
            // in player model space, down is positive and behind is positive
            buffer.addVertex(matrix, out, 1.45f - c[1], back)
                    .setColor(0xFF000000 | color)
                    .setUv(0, 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(matrix, 0, 0, 1);
        }
    }
}
