package pizzaclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class PizzaClient implements ClientModInitializer {
    public static final String[] TABS = {"Visuals", "Overlays", "World", "Tools", "Anti Leak", "Wings"};
    public static final String[] COLOR_NAMES = {"Purple", "Red", "Blue", "Green", "Rainbow"};
    private static final int[] COLORS = {0xA855F7, 0xEF4444, 0x3B82F6, 0x22C55E};
    public static int color = 0;
    public static final String[] VISUALS = {"Particle trail", "Halo", "Jump ring", "Hit sparks"};
    public static final String[] WINGS = {"Purple", "Red", "Blue", "Green", "Gold", "Pink", "Silver", "Rainbow"};
    private static final int[] WING_COLORS = {0xA855F7, 0xEF4444, 0x3B82F6, 0x22C55E, 0xFACC15, 0xEC4899, 0xB8C0D4};
    public static int wing = 0; // -1 means no wings
    public static final boolean[] ON = {true, true, true, true};
    private boolean wasOnGround = true;

    public static int rgb() {
        if (color < COLORS.length) return COLORS[color];
        float hue = (System.currentTimeMillis() % 3000) / 3000f;
        return java.awt.Color.HSBtoRGB(hue, 0.8f, 1f) & 0xFFFFFF;
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("pizzaclient", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.pizzaclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.screen == null) client.setScreen(new PizzaScreen());
            }
            if (client.player != null && client.level != null && !client.isPaused()) effects(client);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && ON[3]) {
                for (int i = 0; i < 20; i++) {
                    level.addParticle(new DustParticleOptions(rgb(), 1.2f),
                            entity.getX() + Math.random() - 0.5,
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() + Math.random() - 0.5, 0, 0, 0);
                }
            }
            return InteractionResult.PASS;
        });
    }

    private void effects(Minecraft client) {
        LocalPlayer p = client.player;
        DustParticleOptions dust = new DustParticleOptions(rgb(), 1.0f);

        if (ON[0] && p.getDeltaMovement().horizontalDistanceSqr() > 0.003) {
            client.level.addParticle(dust, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
            client.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.2, p.getZ(), 0, 0, 0);
        }
        // Halo shows in third person (press F5)
        if (ON[1] && !client.options.getCameraType().isFirstPerson()) {
            for (int i = 0; i < 3; i++) {
                double a = p.tickCount * 0.25 + i * Math.PI * 2 / 3;
                client.level.addParticle(dust, p.getX() + Math.cos(a) * 0.45,
                        p.getY() + p.getBbHeight() + 0.3, p.getZ() + Math.sin(a) * 0.45, 0, 0, 0);
            }
        }
        if (ON[2] && wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0) {
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI * 2 / 32;
                client.level.addParticle(dust, p.getX() + Math.cos(a), p.getY() + 0.05,
                        p.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        wasOnGround = p.onGround();

        // Wings show in third person (press F5)
        if (wing >= 0 && !client.options.getCameraType().isFirstPerson() && p.tickCount % 3 == 0) {
            wings(client, p);
        }
    }

    /** Adds evenly spaced dots from one point to another. */
    private void line(java.util.List<double[]> dots, double[] from, double[] to, double gap) {
        int steps = (int) Math.ceil(Math.hypot(to[0] - from[0], to[1] - from[1]) / gap);
        for (int i = 0; i < steps; i++) {
            double t = i / (double) steps;
            dots.add(new double[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t});
        }
    }

    private void wings(Minecraft client, LocalPlayer p) {
        // {how far out, how high up}. Bony top edge, then a ragged bottom edge.
        double[][] outline = {
            {0.15, 1.30}, {0.40, 1.65}, {0.70, 1.90}, {1.00, 2.00}, {1.30, 1.85}, {1.50, 1.55},
            {1.35, 1.20}, {1.20, 1.50}, {1.05, 1.05}, {0.90, 1.40}, {0.72, 0.90}, {0.58, 1.25},
            {0.42, 0.85}, {0.30, 1.15}, {0.15, 1.00}
        };
        // bones running from the top of the wing down to the points
        double[][][] bones = {
            {{1.00, 2.00}, {1.35, 1.20}}, {{1.00, 2.00}, {1.05, 1.05}},
            {{1.00, 2.00}, {0.72, 0.90}}, {{0.70, 1.90}, {0.42, 0.85}}
        };
        java.util.List<double[]> shape = new java.util.ArrayList<>();
        for (int i = 0; i + 1 < outline.length; i++) line(shape, outline[i], outline[i + 1], 0.11);
        for (double[][] bone : bones) line(shape, bone[0], bone[1], 0.2);

        double yaw = Math.toRadians(p.yBodyRot);
        double backX = Math.sin(yaw) * 0.3, backZ = -Math.cos(yaw) * 0.3;
        double flap = Math.toRadians(25 + Math.sin(p.tickCount * 0.2) * 20);
        for (int n = 0; n < shape.size(); n++) {
            double[] point = shape.get(n);
            // the rainbow wings get a different shade at each point
            int shade = wing < WING_COLORS.length ? WING_COLORS[wing]
                    : java.awt.Color.HSBtoRGB(n / (float) shape.size(), 0.8f, 1f) & 0xFFFFFF;
            DustParticleOptions dust = new DustParticleOptions(shade, 0.6f);
            for (int side = -1; side <= 1; side += 2) {
                double out = point[0] * Math.cos(flap) * side;
                double back = point[0] * Math.sin(flap);
                double x = p.getX() + backX + Math.cos(yaw) * out + Math.sin(yaw) * back;
                double z = p.getZ() + backZ + Math.sin(yaw) * out - Math.cos(yaw) * back;
                client.level.addParticle(dust, x, p.getY() + point[1], z, 0, 0, 0);
            }
        }
    }
}
