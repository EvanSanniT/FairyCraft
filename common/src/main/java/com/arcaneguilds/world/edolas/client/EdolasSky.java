package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.edolas.Edolas;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * The Edolas sky, drawn over the vanilla sky by a {@code LevelRenderer.renderSky} hook on each loader.
 * A painted anime-film sky (original art from tools/art/edolas/make_sky.py):
 * <ul>
 *   <li>a gradient dome: deep jade overhead fading to a pale lime horizon by day; a teal sky over an orange
 *       horizon at sunset; violet and pink in the blue hour; a dark sky with a green afterglow at night;</li>
 *   <li>sun glare: a soft halo and slow-turning rays (the lens streak and ghosts are drawn on screen);</li>
 *   <li>towering cumulus banks round the horizon with crisp sunlit caps and bright rims on the sun side,
 *       and thin cirrus overhead, all slowly drifting;</li>
 *   <li>at night a star field with a green and violet galactic band, and shooting stars;</li>
 *   <li>the great pale moon, three small coloured moons and a ringed planet, each with a soft glow, on
 *       their own tilted arcs so some are up at any time of day.</li>
 * </ul>
 * The terrain fog takes the horizon colour (see {@link #fogColour}), so distant land melts into the sky, and
 * looking toward the sun draws a lens flare over the screen ({@link LensFlare}).
 * Client only; the server never loads this class.
 */
public final class EdolasSky {
    public static final ResourceLocation TEXTURE = ArcaneGuilds.id("textures/environment/edolas_sky.png"),
            GLOW = ArcaneGuilds.id("textures/environment/edolas_sky_glow.png"),
            CLOUDS = ArcaneGuilds.id("textures/environment/edolas_sky_clouds.png"),
            STARS = ArcaneGuilds.id("textures/environment/edolas_sky_stars.png");

    /** Order matches the tiles in tools/art/edolas/make_sky.py. */
    public enum Body {
        //            half-size, phase°, tilt°, day alpha, night alpha, planet layer, glow colour
        GREAT_MOON(30, 210, 8, .80f, 1f, false, 0xCFFFEA),
        LAVENDER_MOON(12, 40, 25, .85f, 1f, false, 0xE2C8FF),
        AMBER_MOON(9, -45, -20, .85f, 1f, false, 0xFFD27A),
        BLUE_MOON(11, 150, 12, .85f, 1f, false, 0xB8E8FF),
        RINGED_PLANET(24, -20, 55, .50f, .70f, true, 0xFFE6C8);

        final float size, phase, tilt, dayAlpha, nightAlpha;
        final boolean planet;
        final int glow;

        Body(float size, float phase, float tilt, float dayAlpha, float nightAlpha, boolean planet, int glow) {
            this.size = size; this.phase = phase; this.tilt = tilt;
            this.dayAlpha = dayAlpha; this.nightAlpha = nightAlpha; this.planet = planet; this.glow = glow;
        }
    }

    // --- palette: keyed by the sun's height (sine of its elevation) --------------------------------------
    static final float[] KEYS = {-1f, -.35f, -.12f, 0f, .12f, .35f, 1f};
    public static final int[] ZENITH = {0x030C14, 0x05141E, 0x16264E, 0x24426E, 0x2A7C8A, 0x1E957F, 0x1C9A84};
    static final int[] MID = {0x062022, 0x08262A, 0x34507A, 0x3FA38C, 0x5FC39E, 0x4FCB9E, 0x52CFA0};
    static final int[] HORIZON = {0x0F3A33, 0x113D36, 0xC06A8A, 0xFF9A55, 0xFFDA94, 0xD2F2A6, 0xD8F4AC};
    static final int[] SUN_GLOW = {0x000000, 0x000000, 0xB4506E, 0xFFA050, 0xFFE09A, 0xFFF4C8, 0xFFFADC};
    static final float[] SUN_GLOW_K = {0, 0, .6f, 1f, .85f, .45f, .3f};
    static final int[] CLOUD_SHADOW = {0x0A1C24, 0x0C2028, 0x2E2C5C, 0x5A4C8A, 0x97A8B4, 0xAFD3C8, 0xB6D8CE};
    static final int[] CLOUD_LIGHT = {0x2C5862, 0x305E68, 0x9A6AA8, 0xFFB070, 0xFFF0C8, 0xFFFFF8, 0xFFFFFA};
    static final int[] CLOUD_RIM = {0x5E98A0, 0x6AA4AC, 0xF09AB0, 0xFFE3A0, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF};
    static final float[] CLOUD_RIM_K = {.25f, .3f, .8f, 1f, .9f, .55f, .45f};
    static final int[] SUN_COLOUR = {0xFF8040, 0xFF8040, 0xFF8A50, 0xFFB060, 0xFFE0A0, 0xFFF6DC, 0xFFFBEA};

    // --- clouds: azimuth°, base elevation°, half width, tile --------------------------------------------
    static final float[][] BANKS = {
            {10, -6, 48, 0}, {58, -5, 32, 1}, {100, -6, 40, 2}, {148, -5, 30, 3},
            {196, -7, 54, 0}, {244, -5, 38, 2}, {292, -6, 43, 1}, {338, -5, 30, 3}};
    /** Cirrus: azimuth°, elevation°, half width, tile. */
    static final float[][] CIRRUS = {{30, 38, 62, 0}, {160, 56, 72, 1}, {262, 30, 56, 0}, {336, 68, 60, 1}};
    public static final float CLOUD_W = 1024, CLOUD_H = 704, BANK_TW = 256, BANK_TH = 192;

    private static final float R = 100;
    private static final float[] RINGS = {-90, -30, -10, -3, 0, 3, 7, 12, 20, 30, 45, 62, 78, 90};
    private static final int SEGMENTS = 24;
    /** Dome directions (fixed) and colours (redone only when the time of day or rain moves). */
    private static final float[][][] DOME = new float[RINGS.length][SEGMENTS + 1][];
    private static final float[][][] DOME_COLOUR = new float[RINGS.length][SEGMENTS + 1][];
    private static float domeTime = Float.NaN, domeRain = Float.NaN;

    static {
        for (int r = 0; r < RINGS.length; r++)
            for (int s = 0; s <= SEGMENTS; s++) DOME[r][s] = dir(360f * s / SEGMENTS, RINGS[r]);
    }
    private static final int TILES = Body.values().length;
    private static long frames, nanos;

    private EdolasSky() {}

    /** In Edolas the painted cloud banks replace vanilla's block clouds (both loaders' sky mixins ask this). */
    public static boolean hidesVanillaClouds() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Edolas.LEVEL;
    }

    /** Reduced motion or Fast graphics drops the planet layer (PLAN.md E1.2). */
    public static boolean planetLayer(boolean reducedMotion, boolean fastGraphics) {
        return !reducedMotion && !fastGraphics;
    }

    /** Height of a body above the horizon, -1..1, at a vanilla time of day (0 = noon). */
    public static float altitude(Body body, float timeOfDay) {
        double a = Math.toRadians(timeOfDay * 360 + body.phase);
        return (float) (Math.cos(a) * Math.cos(Math.toRadians(body.tilt)));
    }

    /** The sun's direction at a vanilla time of day (rises in the east, +x; sets in the west). */
    public static float[] sun(float timeOfDay) {
        double a = timeOfDay * Math.PI * 2;
        return new float[] {(float) -Math.sin(a), (float) Math.cos(a), 0};
    }

    // --- colour helpers (pure, unit-tested) -------------------------------------------------------------

    static float[] rgb(int c) {
        return new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f};
    }

    /** A palette colour at a sun height, blended between the two nearest keys. */
    public static float[] key(int[] cols, float sunHeight) {
        int i = index(sunHeight);
        float t = fraction(sunHeight, i);
        float[] a = rgb(cols[i]), b = rgb(cols[i + 1]);
        return new float[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    static float key(float[] vals, float sunHeight) {
        int i = index(sunHeight);
        return vals[i] + (vals[i + 1] - vals[i]) * fraction(sunHeight, i);
    }

    private static int index(float h) {
        int i = 0;
        while (i < KEYS.length - 2 && h > KEYS[i + 1]) i++;
        return i;
    }

    private static float fraction(float h, int i) {
        float t = (h - KEYS[i]) / (KEYS[i + 1] - KEYS[i]);
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** The colours of one frame's sky, worked out once and used for every vertex. */
    record Palette(float[] zenith, float[] mid, float[] horizon, float[] glow, float glowK, float[] sun, float rain) {
        static Palette at(float timeOfDay, float rain) {
            float[] s = EdolasSky.sun(timeOfDay);
            float h = s[1];
            return new Palette(key(ZENITH, h), key(MID, h), key(HORIZON, h), key(SUN_GLOW, h), key(SUN_GLOW_K, h), s, rain);
        }

        /** The sky colour in a direction (unit vector). */
        float[] colour(float dx, float dy, float dz) {
            float[] out = new float[3];
            if (dy >= 0) {
                if (dy < .12f) {  // a thin pale band at the horizon, then saturated colour quickly
                    float t = dy / .12f;
                    mix(horizon, mid, t * (2 - t), out);
                } else {
                    mix(mid, zenith, (float) Math.pow((dy - .12f) / .88f, .7), out);
                }
            } else {
                float t = Math.min(1, -dy * 5);
                for (int i = 0; i < 3; i++) out[i] = horizon[i] * (1 - .45f * t);
            }
            float s = Math.max(0, dx * sun[0] + dy * sun[1] + dz * sun[2]);
            float s2 = s * s, s8 = s2 * s2 * s2 * s2;
            float g = glowK * (s8 * .55f + s2 * .35f * (1 - Math.min(1, Math.abs(dy) * 2.5f)));
            for (int i = 0; i < 3; i++) out[i] = Math.min(1, out[i] + glow[i] * g);
            if (rain > 0) {  // overcast: a grey-green wash of the same brightness
                float lum = .3f * out[0] + .59f * out[1] + .11f * out[2];
                float[] grey = {lum * .92f, lum, lum * .96f};
                for (int i = 0; i < 3; i++) out[i] += (grey[i] - out[i]) * rain * .8f;
            }
            return out;
        }
    }

    private static void mix(float[] a, float[] b, float t, float[] out) {
        for (int i = 0; i < 3; i++) out[i] = a[i] + (b[i] - a[i]) * t;
    }

    /** The sky's colour just above the horizon in the direction the camera looks: the terrain fog colour. */
    public static float[] fogColour(float timeOfDay, float rain, float lookX, float lookZ) {
        float len = (float) Math.sqrt(lookX * lookX + lookZ * lookZ);
        if (len < 1e-4f) { lookX = 1; lookZ = 0; len = 1; }
        float y = .04f, k = (float) Math.sqrt(1 - y * y) / len;
        return Palette.at(timeOfDay, rain).colour(lookX * k, y, lookZ * k);
    }

    private static float[] dir(float azDeg, float elDeg) {
        double az = Math.toRadians(azDeg), el = Math.toRadians(elDeg);
        return new float[] {(float) (Math.sin(az) * Math.cos(el)), (float) Math.sin(el), (float) (Math.cos(az) * Math.cos(el))};
    }

    // --- drawing --------------------------------------------------------------------------------------

    public static void render(Matrix4f frustum, Matrix4f projection, float partialTick) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level.dimension() != Edolas.LEVEL) return;
        long start = System.nanoTime();
        float rain = level.getRainLevel(partialTick);
        float clear = 1 - rain;
        float timeOfDay = level.getTimeOfDay(partialTick);
        float ticks = level.getGameTime() + partialTick;
        float night = Math.min(1, level.getStarBrightness(partialTick) * 2);
        boolean reduced = com.arcaneguilds.magic.client.LedgerEffects.low();
        boolean planets = planetLayer(reduced, mc.options.graphicsMode().get() == GraphicsStatus.FAST);
        Palette p = Palette.at(timeOfDay, rain);
        float h = p.sun[1];

        PoseStack pose = new PoseStack();
        pose.mulPose(frustum);
        Matrix4f m = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        drawDome(m, p, timeOfDay);
        LensFlare.capture(m, projection, p.sun, Math.max(0, Math.min(1, (h + .05f) / .15f)) * clear, pack(key(SUN_COLOUR, h)));

        float stars = clear * Math.max(0, Math.min(1, (-h - .02f) / .25f));
        if (stars > 0) drawStars(pose, timeOfDay, stars);
        if (clear > 0 && h > -.15f) drawSun(m, p, h, clear, ticks);
        if (clear > 0) drawBodies(pose, timeOfDay, night, clear, planets);
        if (stars > .3f && !reduced) drawMeteors(m, ticks, stars);
        drawClouds(m, p, h, ticks, night);

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        nanos += System.nanoTime() - start;
        frames++;
    }

    /**
     * Additive layers keep their light premultiplied in RGB with full alpha (vanilla's textured shader drops
     * pixels under 10% alpha), so they blend ONE, ONE and fade by darkening the vertex colour.
     */
    private static void additive() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
    }

    /** A colour faded toward black by an alpha 0..255, for additive layers. */
    static int fade(int rgb, int a) {
        a = Math.max(0, Math.min(255, a));
        return ((rgb >> 16 & 255) * a / 255) << 16 | ((rgb >> 8 & 255) * a / 255) << 8 | (rgb & 255) * a / 255;
    }

    private static void draw(BufferBuilder buf) {
        MeshData mesh = buf.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    private static BufferBuilder textured(ResourceLocation tex) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static void drawDome(Matrix4f m, Palette p, float timeOfDay) {
        int rings = RINGS.length;
        float[][][] pos = DOME, col = DOME_COLOUR;
        if (!(Math.abs(timeOfDay - domeTime) < 2e-4f) || p.rain != domeRain) {
            domeTime = timeOfDay;
            domeRain = p.rain;
            for (int r = 0; r < rings; r++)
                for (int s = 0; s <= SEGMENTS; s++) col[r][s] = p.colour(pos[r][s][0], pos[r][s][1], pos[r][s][2]);
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int r = 0; r < rings - 1; r++)
            for (int s = 0; s < SEGMENTS; s++) {
                vertex(buf, m, pos[r][s], col[r][s]);
                vertex(buf, m, pos[r][s + 1], col[r][s + 1]);
                vertex(buf, m, pos[r + 1][s + 1], col[r + 1][s + 1]);
                vertex(buf, m, pos[r + 1][s], col[r + 1][s]);
            }
        draw(buf);
    }

    private static void vertex(BufferBuilder buf, Matrix4f m, float[] d, float[] c) {
        buf.addVertex(m, d[0] * R, d[1] * R, d[2] * R).setColor(c[0], c[1], c[2], 1f);
    }

    /** Cube faces: centre, right, down (as in make_sky.py). */
    private static final float[][][] FACES = {
            {{1, 0, 0}, {0, 0, -1}, {0, -1, 0}}, {{-1, 0, 0}, {0, 0, 1}, {0, -1, 0}},
            {{0, 1, 0}, {1, 0, 0}, {0, 0, 1}}, {{0, -1, 0}, {1, 0, 0}, {0, 0, -1}},
            {{0, 0, 1}, {1, 0, 0}, {0, -1, 0}}, {{0, 0, -1}, {-1, 0, 0}, {0, -1, 0}}};

    private static void drawStars(PoseStack pose, float timeOfDay, float alpha) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360));
        Matrix4f m = pose.last().pose();
        additive();
        BufferBuilder buf = textured(STARS);
        int a = (int) (255 * alpha);
        float inset = .5f / 512;
        int lit = fade(0xFFFFFF, a);
        for (int f = 0; f < 6; f++) {
            float[] c = FACES[f][0], rt = FACES[f][1], dn = FACES[f][2];
            float u0 = f / 6f + inset / 6, u1 = (f + 1) / 6f - inset / 6;
            float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (float[] k : corners) {
                float x = (c[0] + k[0] * rt[0] + k[1] * dn[0]) * R;
                float y = (c[1] + k[0] * rt[1] + k[1] * dn[1]) * R;
                float z = (c[2] + k[0] * rt[2] + k[1] * dn[2]) * R;
                float u = k[0] < 0 ? u0 : u1, v = k[1] < 0 ? inset : 1 - inset;
                buf.addVertex(m, x, y, z).setUv(u, v).setColor(lit >> 16 & 255, lit >> 8 & 255, lit & 255, 255);
            }
        }
        draw(buf);
        pose.popPose();
    }

    /** Right and up vectors for a sprite facing the camera from direction d. */
    private static float[][] basis(float[] d) {
        float[] up0 = Math.abs(d[1]) > .99f ? new float[] {0, 0, 1} : new float[] {0, 1, 0};
        float[] r = norm(cross(d, up0));
        return new float[][] {r, cross(r, d)};
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static float[] norm(float[] a) {
        float l = (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return new float[] {a[0] / l, a[1] / l, a[2] / l};
    }

    /** A quad centred on p with half-extents along r and u; v0 is the top of the tile. */
    private static void quad(BufferBuilder buf, Matrix4f m, float[] p, float[] r, float hw, float[] u, float hh,
                             float u0, float v0, float u1, float v1, int rgb, int a) {
        int cr = rgb >> 16 & 255, cg = rgb >> 8 & 255, cb = rgb & 255;
        float[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (float[] c : k) {
            float x = p[0] + r[0] * hw * c[0] + u[0] * hh * c[1];
            float y = p[1] + r[1] * hw * c[0] + u[1] * hh * c[1];
            float z = p[2] + r[2] * hw * c[0] + u[2] * hh * c[1];
            buf.addVertex(m, x, y, z).setUv(c[0] < 0 ? u0 : u1, c[1] < 0 ? v1 : v0).setColor(cr, cg, cb, a);
        }
    }

    private static void sprite(BufferBuilder buf, Matrix4f m, float[] d, float hw, float hh, float rotDeg, int tile,
                               int tiles, int rgb, int a) {
        float[][] b = basis(d);
        float[] r = b[0], u = b[1];
        if (rotDeg != 0) {
            float c = (float) Math.cos(Math.toRadians(rotDeg)), s = (float) Math.sin(Math.toRadians(rotDeg));
            float[] r2 = {r[0] * c + u[0] * s, r[1] * c + u[1] * s, r[2] * c + u[2] * s};
            float[] u2 = {u[0] * c - r[0] * s, u[1] * c - r[1] * s, u[2] * c - r[2] * s};
            r = r2; u = u2;
        }
        float[] p = {d[0] * R, d[1] * R, d[2] * R};
        quad(buf, m, p, r, hw, u, hh, tile / (float) tiles, 0, (tile + 1) / (float) tiles, 1, rgb, a);
    }

    private static int pack(float[] c) {
        return (int) (Math.min(1, c[0]) * 255) << 16 | (int) (Math.min(1, c[1]) * 255) << 8 | (int) (Math.min(1, c[2]) * 255);
    }

    private static void drawSun(Matrix4f m, Palette p, float h, float clear, float ticks) {
        float up = Math.max(0, Math.min(1, (h + .15f) / .2f)) * clear;
        float low = 1 - Math.min(1, Math.abs(h) / .35f);  // stronger glare near the horizon
        int col = pack(key(SUN_COLOUR, h));
        additive();
        BufferBuilder buf = textured(GLOW);
        sprite(buf, m, p.sun, 70 + 30 * low, 70 + 30 * low, 0, 0, 5, fade(col, (int) (255 * up * (.55f + .3f * low))), 255);
        sprite(buf, m, p.sun, 58, 58, ticks * .03f, 1, 5, fade(col, (int) (255 * up * .32f)), 255);
        sprite(buf, m, p.sun, 11, 11, 0, 2, 5, fade(0xFFFFFF, (int) (255 * up)), 255);
        // The level lens streak is drawn on the screen by LensFlare.
        draw(buf);
    }

    private static void drawBodies(PoseStack pose, float timeOfDay, float night, float clear, boolean planets) {
        additive();
        BufferBuilder glow = textured(GLOW);
        for (Body body : Body.values()) {
            if (body.planet && !planets) continue;
            pose.pushPose();
            orbit(pose, body, timeOfDay);
            float s = body.size * 2.6f;
            int a = (int) (255 * clear * (.12f + .38f * night));
            flat(glow, pose.last().pose(), s, 0, 1 / 5f, fade(body.glow, a), 255);
            pose.popPose();
        }
        draw(glow);
        RenderSystem.defaultBlendFunc();
        BufferBuilder buf = textured(TEXTURE);
        for (Body body : Body.values()) {
            if (body.planet && !planets) continue;
            int alpha = (int) (255 * clear * (body.dayAlpha + (body.nightAlpha - body.dayAlpha) * night));
            pose.pushPose();
            orbit(pose, body, timeOfDay);
            flat(buf, pose.last().pose(), body.size, body.ordinal() / (float) TILES, (body.ordinal() + 1) / (float) TILES, 0xFFFFFF, alpha);
            pose.popPose();
        }
        draw(buf);
    }

    private static void orbit(PoseStack pose, Body body, float timeOfDay) {
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(body.tilt));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360 + body.phase));
    }

    private static void flat(BufferBuilder buf, Matrix4f m, float s, float u0, float u1, int rgb, int a) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        buf.addVertex(m, -s, R, -s).setUv(u0, 0).setColor(r, g, b, a);
        buf.addVertex(m, s, R, -s).setUv(u1, 0).setColor(r, g, b, a);
        buf.addVertex(m, s, R, s).setUv(u1, 1).setColor(r, g, b, a);
        buf.addVertex(m, -s, R, s).setUv(u0, 1).setColor(r, g, b, a);
    }

    /** Shooting stars: each 4.5-second slot may hold one, worked out from the slot number (no state kept). */
    static final int METEOR_SLOT = 90, METEOR_LIFE = 16;

    private static void drawMeteors(Matrix4f m, float ticks, float stars) {
        additive();
        BufferBuilder buf = textured(GLOW);
        long slot = (long) (ticks / METEOR_SLOT);
        for (long k = slot - 1; k <= slot; k++) {
            var rnd = new java.util.Random(k * 0x9E3779B97F4A7C15L + 7);
            if (rnd.nextFloat() > .55f) continue;
            float begin = k * METEOR_SLOT + rnd.nextFloat() * (METEOR_SLOT - METEOR_LIFE);
            float t = (ticks - begin) / METEOR_LIFE;
            if (t < 0 || t > 1) continue;
            float[] from = dir(rnd.nextFloat() * 360, 25 + rnd.nextFloat() * 45);
            float[][] b = basis(from);
            double ang = rnd.nextFloat() * Math.PI * 2;
            float[] along = norm(new float[] {
                    (float) (b[0][0] * Math.cos(ang) + b[1][0] * Math.sin(ang)),
                    (float) (b[0][1] * Math.cos(ang) + b[1][1] * Math.sin(ang) - .6f),
                    (float) (b[0][2] * Math.cos(ang) + b[1][2] * Math.sin(ang))});
            float travel = 26 * t, len = 18;
            float[] head = {from[0] * R + along[0] * travel, from[1] * R + along[1] * travel, from[2] * R + along[2] * travel};
            float[] mid = {head[0] - along[0] * len / 2, head[1] - along[1] * len / 2, head[2] - along[2] * len / 2};
            float[] side = norm(cross(along, from));
            int a = (int) (255 * stars * Math.sin(Math.PI * t));
            quad(buf, m, mid, along, len / 2, side, .9f, 4 / 5f, 0, 1, 1, fade(0xE8FFF4, a), 255);
        }
        draw(buf);
    }

    private static void drawClouds(Matrix4f m, Palette p, float h, float ticks, float night) {
        int shadow = pack(key(CLOUD_SHADOW, h)), light = pack(key(CLOUD_LIGHT, h)), rimCol = pack(key(CLOUD_RIM, h));
        if (p.rain > 0) {  // greyer and flatter in the rain
            float[] g = p.colour(0, .3f, 1);
            shadow = pack(new float[] {g[0] * .8f, g[1] * .8f, g[2] * .8f});
        }
        float rimK = key(CLOUD_RIM_K, h) * (1 - p.rain);
        float[] sunFlat = norm(new float[] {p.sun[0], 0.0001f, p.sun[2]});
        float drift = ticks * .0012f;

        RenderSystem.defaultBlendFunc();
        BufferBuilder buf = textured(CLOUDS);
        for (float[] c : BANKS) {
            float[] base = dir(c[0] + drift, c[1]);
            float[][] b = basis(base);
            float hw = c[2], hh = hw * BANK_TH / BANK_TW;
            float[] pos = {base[0] * R + b[1][0] * hh, base[1] * R + b[1][1] * hh, base[2] * R + b[1][2] * hh};
            int t = (int) c[3];
            float u0 = t * BANK_TW / CLOUD_W, u1 = (t + 1) * BANK_TW / CLOUD_W;
            quad(buf, m, pos, b[0], hw, b[1], hh, u0, 0, u1, BANK_TH / CLOUD_H, shadow, 255);
            quad(buf, m, pos, b[0], hw, b[1], hh, u0, BANK_TH / CLOUD_H, u1, 2 * BANK_TH / CLOUD_H, light,
                    (int) (255 * (1 - .6f * night) * (1 - p.rain * .8f)));
        }
        draw(buf);
        additive();
        BufferBuilder rim = textured(CLOUDS);
        for (float[] c : CIRRUS) {
            float[] d = dir(c[0] + drift * 2.5f, c[1]);
            float[][] b = basis(d);
            float[] pos = {d[0] * R, d[1] * R, d[2] * R};
            int t = (int) c[3];
            quad(rim, m, pos, b[0], c[2], b[1], c[2] / 4, t * 512 / CLOUD_W, 3 * BANK_TH / CLOUD_H, (t + 1) * 512 / CLOUD_W, 1,
                    fade(light, (int) (255 * (.32f - .17f * night) * (1 - p.rain * .7f))), 255);
        }
        for (float[] c : BANKS) {
            float[] base = dir(c[0] + drift, c[1]);
            float[][] b = basis(base);
            float hw = c[2], hh = hw * BANK_TH / BANK_TW;
            float[] pos = {base[0] * R + b[1][0] * hh, base[1] * R + b[1][1] * hh, base[2] * R + b[1][2] * hh};
            float facing = Math.max(0, base[0] * sunFlat[0] + base[2] * sunFlat[2]);
            int t = (int) c[3];
            quad(rim, m, pos, b[0], hw, b[1], hh, t * BANK_TW / CLOUD_W, 2 * BANK_TH / CLOUD_H, (t + 1) * BANK_TW / CLOUD_W,
                    3 * BANK_TH / CLOUD_H, fade(rimCol, (int) (255 * Math.min(1, rimK * (.35f + .65f * facing)))), 255);
        }
        draw(rim);
    }

    /** Average CPU cost of the sky per frame, in milliseconds, since the last reset. */
    public static double averageMillis() {
        return frames == 0 ? 0 : nanos / 1e6 / frames;
    }

    public static long frames() {
        return frames;
    }

    public static void resetCost() {
        frames = 0;
        nanos = 0;
    }
}
