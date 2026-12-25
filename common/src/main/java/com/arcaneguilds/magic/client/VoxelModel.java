package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Evan (Dec 24): spirits, Requip armours and Star Dress outfits built like Minecraft's own creatures, from boxes with
 * hand-made pixel skins, so they are recognisable at a glance. The boxes and skins are written by
 * {@code tools/art/voxel/build.py}; this class reads them ({@code voxel/<folder>/<name>.json}) and draws them.
 *
 * <p>Bones are posed by name before each draw. Bones named {@code atk_*} are only drawn while striking and those named
 * {@code wpn_*} are held weapons.
 */
final class VoxelModel {
    private static final Map<String, VoxelModel> LOADED = new HashMap<>();
    private static final VoxelModel MISSING = new VoxelModel(null, 1, 0);

    static final class Bone {
        final String name;
        final ModelPart part = new ModelPart(List.of(), Map.of());
        final float x, y, z, xRot, yRot, zRot;
        final boolean glow, attack, weapon, hot;
        /** A joint with a name of its own, not one the drawing kit made for a single turned box. */
        boolean own = true;
        final List<ModelPart.Cube> cubes = new ArrayList<>();
        final List<Bone> children = new ArrayList<>();
        boolean visible = true;

        Bone(String name, JsonArray at, JsonArray turn, boolean glow) {
            this.name = name;
            this.glow = glow;
            attack = name.startsWith("atk_");
            weapon = name.startsWith("wpn_");
            hot = name.endsWith("hot");
            x = at.get(0).getAsFloat();
            y = at.get(1).getAsFloat();
            z = at.get(2).getAsFloat();
            float deg = (float) (Math.PI / 180);
            xRot = turn == null ? 0 : turn.get(0).getAsFloat() * deg;
            yRot = turn == null ? 0 : turn.get(1).getAsFloat() * deg;
            zRot = turn == null ? 0 : turn.get(2).getAsFloat() * deg;
            part.setInitialPose(PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot));
        }

        void draw(PoseStack stack, VertexConsumer out, int light, int overlay, int argb, boolean striking) {
            if (!visible || attack && !striking) return;
            stack.pushPose();
            part.translateAndRotate(stack);
            if (hot) argb = paler(argb);
            int lit = glow ? LightTexture.FULL_BRIGHT : light;
            for (var cube : cubes) cube.compile(stack.last(), out, lit, overlay, argb);
            for (var child : children) child.draw(stack, out, light, overlay, argb, striking);
            stack.popPose();
        }
    }

    /** The hot heart of a tinted flame or bolt: two thirds of the way to white. */
    private static int paler(int argb) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        return argb & 0xFF000000 | r + (255 - r) * 2 / 3 << 16 | g + (255 - g) * 2 / 3 << 8 | b + (255 - b) * 2 / 3;
    }

    final ResourceLocation texture;
    final float scale, hover;
    /** What the model can do, for the code that poses it (see tools/art/voxel/take_over.py). */
    final java.util.Set<String> flags = new java.util.HashSet<>();
    final Map<String, Bone> bones = new LinkedHashMap<>();
    final List<Bone> roots = new ArrayList<>();

    private VoxelModel(ResourceLocation texture, float scale, float hover) {
        this.texture = texture;
        this.scale = scale;
        this.hover = hover;
    }

    /** The model at {@code voxel/<folder>/<name>.json}, or null if there is none. */
    static VoxelModel get(String folder, String name) {
        var model = LOADED.computeIfAbsent(folder + "/" + name, VoxelModel::load);
        return model == MISSING ? null : model;
    }

    private static VoxelModel load(String path) {
        var id = ResourceLocation.tryBuild(ArcaneGuilds.MODID, "voxel/" + path + ".json");
        var resource = id == null ? java.util.Optional.<net.minecraft.server.packs.resources.Resource>empty()
                : Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) return MISSING;
        try (var in = resource.get().openAsReader()) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
            var model = new VoxelModel(ArcaneGuilds.id("textures/entity/voxel/" + path + ".png"),
                    o.get("scale").getAsFloat(), o.get("hover").getAsFloat());
            if (o.has("flags")) for (var flag : o.getAsJsonArray("flags")) model.flags.add(flag.getAsString());
            float size = o.get("size").getAsFloat();
            for (var e : o.getAsJsonArray("bones")) {
                JsonObject b = e.getAsJsonObject();
                var bone = new Bone(b.get("n").getAsString(), b.getAsJsonArray("o"), b.getAsJsonArray("r"), b.has("g"));
                if (b.has("c")) for (var c : b.getAsJsonArray("c")) {
                    JsonArray v = c.getAsJsonArray();
                    float grow = v.get(8).getAsFloat();
                    bone.cubes.add(new ModelPart.Cube(v.get(6).getAsInt(), v.get(7).getAsInt(),
                            v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat(),
                            v.get(3).getAsFloat(), v.get(4).getAsFloat(), v.get(5).getAsFloat(),
                            grow, grow, grow, false, size, size, EnumSet.allOf(Direction.class)));
                }
                bone.own = !b.has("p") || !bone.name.startsWith(b.get("p").getAsString() + "_");
                model.bones.put(bone.name, bone);
                (b.has("p") ? model.bones.get(b.get("p").getAsString()).children : model.roots).add(bone);
            }
            return model;
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().warn("FairyCraft model {} skipped", path, ex);
            return MISSING;
        }
    }

    static void reload() {
        LOADED.clear();
    }

    /** Puts every bone back to its resting pose. */
    VoxelModel reset() {
        for (var b : bones.values()) {
            b.part.resetPose();
            b.part.xScale = b.part.yScale = b.part.zScale = 1;
            b.visible = true;
        }
        return this;
    }

    /** Adds a turn (radians) to a bone, if the model has it. */
    void turn(String bone, double x, double y, double z) {
        var b = bones.get(bone);
        if (b == null) return;
        b.part.xRot += (float) x;
        b.part.yRot += (float) y;
        b.part.zRot += (float) z;
    }

    void move(String bone, double x, double y, double z) {
        var b = bones.get(bone);
        if (b == null) return;
        b.part.x += (float) x;
        b.part.y += (float) y;
        b.part.z += (float) z;
    }

    RenderType type(float alpha) {
        return alpha < .99f ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    void draw(PoseStack stack, VertexConsumer out, int light, int argb, boolean striking) {
        draw(stack, out, light, OverlayTexture.NO_OVERLAY, argb, striking);
    }

    void draw(PoseStack stack, VertexConsumer out, int light, int overlay, int argb, boolean striking) {
        for (var b : roots) b.draw(stack, out, light, overlay, argb, striking);
    }
}
