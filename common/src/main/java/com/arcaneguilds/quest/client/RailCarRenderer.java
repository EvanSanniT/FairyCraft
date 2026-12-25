package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestSite;
import com.arcaneguilds.quest.RailCar;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Draws the trains of the Fiore Railway: blocks at half their size (tools/art/quest_world/make_train.py) on turning wheels. */
public final class RailCarRenderer extends EntityRenderer<RailCar> {
    /** The engine's driving wheels and small wheels, and a carriage's: how far along, how big. */
    private static final float[][] ENGINE = {{-2.6f, .95f}, {-.6f, .95f}, {1.4f, .95f}, {3.1f, .5f}, {4.2f, .5f}, {-4.4f, .5f}},
            CARRIAGE = {{-4, .55f}, {-2.7f, .55f}, {2.7f, .55f}, {4, .55f}};
    private static final int BRIGHT = LightTexture.FULL_BRIGHT;

    /** A side of a block: four corners of x, y, z, u, v, where it looks, and whether it shines. */
    private record Face(float[] v, Direction side, boolean shines) {}

    private Face[] engine, carriage;

    public RailCarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(RailCar car) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(RailCar car, float yaw, float t, PoseStack pose, MultiBufferSource buffers, int light) {
        if (car.hidden()) return;
        if (engine == null) {
            engine = load("engine");
            carriage = load("carriage");
        }
        boolean first = car.car() == 0;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(t, car.yRotO, car.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(t, car.xRotO, car.getXRot())));
        var out = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        var at = pose.last();
        for (var f : first ? engine : carriage) {
            var n = f.side;
            for (int i = 0; i < 20; i += 5)
                out.addVertex(at, f.v[i], f.v[i + 1], f.v[i + 2]).setColor(-1).setUv(f.v[i + 3], f.v[i + 4]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(f.shines ? BRIGHT : light).setNormal(at, n.getStepX(), n.getStepY(), n.getStepZ());
        }
        float rolled = (float) Mth.lerp(t, car.rolledBefore, car.rolled);
        var rim = sprite("red_concrete");
        var steel = sprite("iron_block");
        for (float[] w : first ? ENGINE : CARRIAGE) for (int side = -1; side <= 1; side += 2) wheel(pose, out, light, side, w[0], w[1], rolled / w[1], first ? rim : sprite("gray_concrete"), steel);
        if (first) for (int side = -1; side <= 1; side += 2) {                 // the rod that joins the driving wheels
            double a = rolled / .95 + (side > 0 ? Math.PI / 2 : 0);
            float y = .95f - (float) Math.cos(a) * .42f, z = (float) Math.sin(a) * .42f;
            box(at, out, light, steel, side * 2.14f - .06f, y - .09f, -2.8f + z, side * 2.14f + .06f, y + .09f, 1.6f + z);
            box(at, out, light, steel, side * 2.02f - .3f, .7f, 2.1f, side * 2.02f + .16f, 1.25f, 3.5f);
            box(at, out, light, steel, side * 2.14f - .05f, y - .05f, 1.4f + z, side * 2.14f + .05f, y + .05f, 2.4f);
        }
        pose.popPose();
        super.render(car, yaw, t, pose, buffers, light);
    }

    private static void wheel(PoseStack pose, VertexConsumer out, int light, int side, float along, float r, float turn, TextureAtlasSprite rim, TextureAtlasSprite steel) {
        pose.pushPose();
        pose.translate(side * 1.94f, r, along);
        pose.mulPose(Axis.XP.rotation(turn));
        var at = pose.last();
        int n = r > .7 ? 16 : 10;
        float in = r * .8f, w = .09f, face = side * w;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n, ya = Mth.cos(a), za = Mth.sin(a), yb = Mth.cos(b), zb = Mth.sin(b);
            quad(at, out, light, steel, side, 0, 0, face, ya * r, za * r, face, yb * r, zb * r, face, yb * in, zb * in, face, ya * in, za * in);
            quad(at, out, light, steel, 0, ya, za, -w, ya * r, za * r, w, ya * r, za * r, w, yb * r, zb * r, -w, yb * r, zb * r);
            quad(at, out, light, rim, 0, -ya, -za, -w, ya * in, za * in, w, ya * in, za * in, w, yb * in, zb * in, -w, yb * in, zb * in);
        }
        for (int i = 0; i < (r > .7 ? 4 : 2); i++) {                            // spokes, right through
            float a = Mth.PI * i / (r > .7 ? 4 : 2), y = Mth.cos(a), z = Mth.sin(a), h = r * .09f;
            quad(at, out, light, rim, side, 0, 0, face * .6f, y * in + z * h, z * in - y * h, face * .6f, y * in - z * h, z * in + y * h, face * .6f, -y * in - z * h, -z * in + y * h, face * .6f, -y * in + z * h, -z * in - y * h);
        }
        float hub = r * .24f;
        box(at, out, light, steel, side > 0 ? 0 : -w * 1.3f, -hub, -hub, side > 0 ? w * 1.3f : 0, hub, hub);
        if (r > .7) quad(at, out, light, rim, side, 0, 0, face * .5f, -in, -in * .35f, face * .5f, -in * .5f, -in * .7f, face * .5f, -in * .5f, in * .7f, face * .5f, -in, in * .35f);       // the counterweight
        pose.popPose();
    }

    private static void box(PoseStack.Pose at, VertexConsumer out, int light, TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(at, out, light, s, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        quad(at, out, light, s, -1, 0, 0, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1);
        quad(at, out, light, s, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
        quad(at, out, light, s, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(at, out, light, s, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(at, out, light, s, 0, 0, -1, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
    }

    private static void quad(PoseStack.Pose at, VertexConsumer out, int light, TextureAtlasSprite s, float nx, float ny, float nz, float... v) {
        // both ways round: these are thin, and seen from either side
        for (int way = 0; way < 2; way++) for (int k = 0; k < 4; k++) {
            int i = way == 0 ? k : 3 - k;
            out.addVertex(at, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(-1).setUv(s.getU(k == 0 || k == 3 ? .1f : .9f), s.getV(k < 2 ? .1f : .9f))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, nx, ny, nz);
        }
    }

    private static TextureAtlasSprite sprite(String block) {
        return Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(ResourceLocation.withDefaultNamespace("block/" + block));
    }

    // ---- the blocks ----

    private static Face[] load(String name) {
        try (var in = Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath("arcaneguilds", "trains/" + name + ".nbt"))) {
            var raw = QuestSite.blocks(in);
            var palette = new ArrayList<BlockState>();
            for (String s : raw.palette()) palette.add(s.isEmpty() ? null : BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState());
            return faces(raw, palette).toArray(Face[]::new);
        } catch (IOException | CommandSyntaxException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("The train's {} can't be read", name, e);
            return new Face[0];
        }
    }

    /** Every side that can be seen, once. */
    private static List<Face> faces(QuestSite.Blocks raw, List<BlockState> palette) {
        int[] size = raw.size(), from = raw.origin();
        var out = new ArrayList<Face>();
        var models = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper();
        var random = RandomSource.create(7);
        for (int i = 0; i < raw.cells().length; i++) {
            var s = palette.get(raw.cells()[i] & 255);
            if (s == null || s.isAir()) continue;
            int x = i % size[0], z = i / size[0] % size[2], y = i / (size[0] * size[2]);
            for (var side : Direction.values()) {
                int nx = x + side.getStepX(), ny = y + side.getStepY(), nz = z + side.getStepZ();
                if (nx >= 0 && ny >= 0 && nz >= 0 && nx < size[0] && ny < size[1] && nz < size[2]) {
                    var next = palette.get(raw.cells()[(ny * size[2] + nz) * size[0] + nx] & 255);
                    if (next != null && (next == s || next.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) continue;
                }
                for (var q : models.getBlockModel(s).getQuads(s, side, random)) {
                    int[] d = q.getVertices();
                    int step = DefaultVertexFormat.BLOCK.getVertexSize() / 4;
                    var v = new float[20];
                    for (int k = 0; k < 4; k++) {
                        v[k * 5] = (Float.intBitsToFloat(d[k * step]) + x + from[0] - .5f) / 2;
                        v[k * 5 + 1] = (Float.intBitsToFloat(d[k * step + 1]) + y + from[1]) / 2;
                        v[k * 5 + 2] = (Float.intBitsToFloat(d[k * step + 2]) + z + from[2] - .5f) / 2;
                        v[k * 5 + 3] = Float.intBitsToFloat(d[k * step + 4]);
                        v[k * 5 + 4] = Float.intBitsToFloat(d[k * step + 5]);
                    }
                    out.add(new Face(v, side, s.getLightEmission() > 0));
                }
            }
        }
        return out;
    }
}
