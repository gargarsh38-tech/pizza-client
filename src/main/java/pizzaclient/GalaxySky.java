package pizzaclient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Swirling colored energy drawn far away around you. */
public class GalaxySky {
    public static final String[] NAMES = {"Blue", "Red", "Green"};
    private static final int[] TINTS = {0x3C82FF, 0xFF2D46, 0x28E682};
    public static int galaxy = -1; // -1 means off

    private static final float[] UPS = {3, 14, 28, 45, 65, 88};
    private static final float[] FADE = {0, 0.75f, 1, 1, 0.7f, 0};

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

        // first paint the whole sky black (it reaches a bit below eye level too)
        VertexConsumer black = buffer(context.consumers(), "white");
        dome(black, pose, far, 0, 0x000000, new float[] {-15, 0, 25, 50, 70, 90},
                new float[] {1, 1, 1, 1, 1, 1}, 255, 0);

        // two layers of swirling energy that slowly drift in opposite directions
        VertexConsumer energy = buffer(context.consumers(), "energy");
        dome(energy, pose, far * 0.99f, (time % 240000) / 240000f, tint, UPS, FADE, 235, 0);
        dome(energy, pose, far * 0.98f, -(time % 400000) / 400000f + 0.37f, tint, UPS, FADE, 140, 25);

        // little glowing embers
        VertexConsumer stars = buffer(context.consumers(), "star");
        Random random = new Random(42); // same seed, so they stay put
        for (int i = 0; i < 180; i++) {
            float around = random.nextFloat() * 360, up = 10 + random.nextFloat() * 70;
            float size = 0.3f + random.nextFloat() * 0.7f;
            int alpha = 170 + (int) (80 * Math.sin(time / 500.0 + i)); // twinkle
            sprite(stars, pose, far * 0.96f, around, up, size, size, i % 3 == 0 ? 0xFFFFFF : tint, alpha);
        }

        saturn(buffer(context.consumers(), "white"), pose, far * 0.9f, time);
    }

    /** Wraps the energy picture all around the sky, fading out near the ground. */
    private static void dome(VertexConsumer buffer, PoseStack.Pose pose, float far, float scroll, int color,
                             float[] ups, float[] fade, int strength, float turn) {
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

    private static VertexConsumer buffer(MultiBufferSource consumers, String name) {
        String folder = name.equals("white") ? "textures/" : "textures/sky/";
        Identifier id = Identifier.fromNamespaceAndPath("pizzaclient", folder + name + ".png");
        return consumers.getBuffer(RenderTypes.entityTranslucentEmissive(id));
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

    /** A round, shaded Saturn with rings. The ring's back half is drawn first and the front half last. */
    private static void saturn(VertexConsumer buffer, PoseStack.Pose pose, float distance, long time) {
        double yaw = Math.toRadians(35), pitch = Math.toRadians(38);
        double[] to = {Math.cos(pitch) * Math.sin(yaw), Math.sin(pitch), Math.cos(pitch) * Math.cos(yaw)};
        double[] center = {to[0] * distance, to[1] * distance, to[2] * distance};
        double size = distance * 0.13;

        // Saturn's own directions, tipped so you can see the rings
        double[] right = unit(Math.cos(yaw), 0.35, -Math.sin(yaw));
        double[] tipped = unit(-to[0] * 0.45, 0.9, -to[2] * 0.45);
        double along = dot(tipped, right);
        double[] axis = unit(tipped[0] - right[0] * along, tipped[1] - right[1] * along, tipped[2] - right[2] * along);
        double[] side = cross(right, axis);
        double[] light = unit(-to[0] + right[0] * -0.7, -to[1] + 0.6, -to[2] + right[2] * -0.7);

        ring(buffer, pose, center, size, right, side, false);

        int rows = 24, columns = 36;
        double spin = (time % 60000) / 60000.0 * Math.PI * 2;
        int[] bands = {0xE8D3A0, 0xD9B77A, 0xF2E2B8, 0xC9A063, 0xE8D3A0, 0xB98E58};
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int[][] corners = {{row, column}, {row, column + 1}, {row + 1, column + 1}, {row + 1, column}};
                double[][] normals = new double[4][];
                double facing = 0;
                for (int n = 0; n < 4; n++) {
                    double lat = -Math.PI / 2 + Math.PI * corners[n][0] / rows;
                    double lon = spin + Math.PI * 2 * corners[n][1] / columns;
                    double a = Math.cos(lat) * Math.cos(lon), b = Math.sin(lat), c = Math.cos(lat) * Math.sin(lon);
                    normals[n] = new double[] {
                        right[0] * a + axis[0] * b + side[0] * c,
                        right[1] * a + axis[1] * b + side[1] * c,
                        right[2] * a + axis[2] * b + side[2] * c
                    };
                    facing += dot(normals[n], to);
                }
                if (facing > 0) continue; // the far side of the planet
                int band = bands[(row / 2) % bands.length];
                for (int order = 0; order < 2; order++) {
                    for (int n = 0; n < 4; n++) {
                        double[] normal = normals[order == 0 ? n : 3 - n];
                        double lit = 0.22 + 0.78 * Math.max(0, dot(normal, light));
                        point(buffer, pose, center[0] + normal[0] * size, center[1] + normal[1] * size,
                                center[2] + normal[2] * size, 0xFF000000 | shade(band, lit));
                    }
                }
            }
        }

        ring(buffer, pose, center, size, right, side, true);
    }

    private static void ring(VertexConsumer buffer, PoseStack.Pose pose, double[] center, double size,
                             double[] right, double[] side, boolean front) {
        // {inner edge, outer edge, color with see-through amount}; the gap between is the dark ring line
        double[] edges = {1.30, 1.55, 1.58, 1.95, 2.02, 2.25};
        int[] colors = {0x90A8875C, 0xF0EAD6A8, 0xC0CBB084};
        int pieces = 72;
        double distance = Math.sqrt(dot(center, center));
        for (int band = 0; band < colors.length; band++) {
            for (int i = 0; i < pieces; i++) {
                double a = Math.PI * 2 * i / pieces, b = Math.PI * 2 * (i + 1) / pieces;
                double[][] points = {
                    ringPoint(center, right, side, a, edges[band * 2] * size),
                    ringPoint(center, right, side, b, edges[band * 2] * size),
                    ringPoint(center, right, side, b, edges[band * 2 + 1] * size),
                    ringPoint(center, right, side, a, edges[band * 2 + 1] * size)
                };
                double[] middle = ringPoint(center, right, side, (a + b) / 2, edges[band * 2] * size);
                if ((Math.sqrt(dot(middle, middle)) < distance) != front) continue;
                for (int order = 0; order < 2; order++) {
                    for (int n = 0; n < 4; n++) {
                        double[] p = points[order == 0 ? n : 3 - n];
                        point(buffer, pose, p[0], p[1], p[2], colors[band]);
                    }
                }
            }
        }
    }

    private static double[] ringPoint(double[] center, double[] right, double[] side, double angle, double radius) {
        double c = Math.cos(angle) * radius, s = Math.sin(angle) * radius;
        return new double[] {
            center[0] + right[0] * c + side[0] * s,
            center[1] + right[1] * c + side[1] * s,
            center[2] + right[2] * c + side[2] * s
        };
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, double x, double y, double z, int argb) {
        buffer.addVertex(pose, (float) x, (float) y, (float) z)
                .setColor(argb)
                .setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, 0, 1, 0);
    }

    private static int shade(int color, double amount) {
        int r = (int) ((color >> 16 & 255) * amount);
        int g = (int) ((color >> 8 & 255) * amount);
        int b = (int) ((color & 255) * amount);
        return r << 16 | g << 8 | b;
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / length, y / length, z / length};
    }
}
