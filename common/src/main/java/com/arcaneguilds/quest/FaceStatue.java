package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;

import java.util.List;

/**
 * Step 4.15: the look of a Face, an original stone head about nine blocks tall made of block displays. It has a tapered
 * jaw, a heavy brow, sunken glowing eyes, a long nose, a shut mouth and a cracked crown. Displays aren't blocks: nothing
 * is placed in the world, and players walk through it. Front is +z.
 */
final class FaceStatue {
    private FaceStatue() {}

    /** A box: its low corner and size in blocks from the middle of the ground, its block, and whether it glows. */
    record Part(float x, float y, float z, float w, float h, float d, String block, boolean glows) {
        CompoundTag tag(BlockPos at) {
            var t = new CompoundTag();
            t.putString("id", "minecraft:block_display");
            var pos = new ListTag();
            for (double v : new double[]{at.getX() + .5, at.getY(), at.getZ() + .5}) pos.add(net.minecraft.nbt.DoubleTag.valueOf(v));
            t.put("Pos", pos);
            var state = new CompoundTag();
            state.putString("Name", "minecraft:" + block);
            t.put("block_state", state);
            var tr = new CompoundTag();
            tr.put("translation", floats(x, y, z));
            tr.put("scale", floats(w, h, d));
            tr.put("left_rotation", floats(0, 0, 0, 1));
            tr.put("right_rotation", floats(0, 0, 0, 1));
            t.put("transformation", tr);
            t.putFloat("view_range", 3f);
            if (glows) {
                var b = new CompoundTag();
                b.putInt("block", 15);
                b.putInt("sky", 15);
                t.put("brightness", b);
            }
            return t;
        }
    }

    private static ListTag floats(float... v) {
        var l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }

    private static Part stone(double x, double y, double z, double w, double h, double d, String block) {
        return new Part((float) x, (float) y, (float) z, (float) w, (float) h, (float) d, block, false);
    }

    static final List<Part> PARTS = List.of(
            // head: neck, tapered jaw, cheeks, forehead, crown
            stone(-1.6, -.5, -1.7, 3.2, 1.5, 2.8, "deepslate_tiles"),
            stone(-1.3, .6, -.9, 2.6, 1.1, 2.6, "tuff"),
            stone(-2.1, 1.5, -1.8, 4.2, 1.5, 3.4, "tuff"),
            stone(-2.6, 2.9, -2.1, 5.2, 2.6, 3.6, "stone"),
            stone(-2.4, 5.4, -2.0, 4.8, 1.9, 3.5, "stone"),
            stone(-1.9, 7.2, -1.7, 3.8, .9, 2.9, "tuff"),
            // brow, one side heavier, as if frowning
            stone(-2.45, 5.05, 1.2, 2.2, .65, .75, "deepslate_tiles"),
            stone(.25, 5.05, 1.2, 2.2, .65, .75, "deepslate_tiles"),
            stone(-.5, 4.75, 1.25, 1.0, .7, .7, "deepslate_tiles"),
            // eye sockets and the lit eyes in them
            stone(-2.05, 4.0, 1.42, 1.5, .95, .12, "black_concrete"),
            stone(.55, 4.0, 1.42, 1.5, .95, .12, "black_concrete"),
            new Part(-1.7f, 4.25f, 1.5f, .8f, .42f, .12f, "purpur_block", true),
            new Part(.9f, 4.25f, 1.5f, .8f, .42f, .12f, "purpur_block", true),
            // nose, lips, chin
            stone(-.42, 2.95, 1.4, .84, 2.0, .7, "stone"),
            stone(-.7, 2.85, 1.4, 1.4, .55, .95, "stone"),
            stone(-1.3, 2.15, 1.4, 2.6, .3, .45, "deepslate_tiles"),
            stone(-1.15, 1.97, 1.45, 2.3, .16, .2, "black_concrete"),
            stone(-1.1, 1.62, 1.4, 2.2, .32, .4, "deepslate_tiles"),
            // ears and the broken crown
            stone(-3.0, 3.3, -.8, .55, 2.0, 1.2, "tuff"),
            stone(2.45, 3.3, -.8, .55, 2.0, 1.2, "tuff"),
            stone(-1.7, 8.0, -.9, .8, 1.3, .8, "deepslate_tiles"),
            stone(-.4, 8.0, -.5, .8, 1.9, .8, "deepslate_tiles"),
            stone(.9, 8.0, -1.0, .8, .9, .8, "deepslate_tiles"),
            // seal lines that glow down each cheek and up the forehead
            new Part(-2.2f, 2.95f, 1.46f, .2f, 1.0f, .12f, "purple_concrete", true),
            new Part(2.0f, 2.95f, 1.46f, .2f, 1.0f, .12f, "purple_concrete", true),
            new Part(-.12f, 5.75f, 1.46f, .24f, 1.4f, .12f, "purple_concrete", true));
}
