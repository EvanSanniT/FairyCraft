package com.arcaneguilds.magic.client.fx;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.LinkedHashMap;

/**
 * Game side of MeshFx: one buffer per pass, so bodies, ink and glow can be written in any order
 * and still draw as four batches in the right order when {@link #end()} runs. Render thread only;
 * the native buffers are allocated once and reused every frame.
 */
public final class FxCanvas implements FxTarget {
    private static FxCanvas instance;

    private final MultiBufferSource.BufferSource source;
    private final Adapter solid, translucent, ink, glow, seal, sealGlow, plainSeal, plainSealGlow, particle, particleGlow, decal;
    private PoseStack.Pose pose;
    private int light = MeshFx.FULL_BRIGHT;
    private SpellPaint paint;
    private int unpainted, painted;

    private FxCanvas() {
        var fixed = new LinkedHashMap<RenderType, ByteBufferBuilder>();
        for (RenderType type : FxRenderTypes.passes()) fixed.put(type, new ByteBufferBuilder(1 << 18));
        source = MultiBufferSource.immediateWithBuffers(fixed, new ByteBufferBuilder(1536));
        solid = new Adapter(FxRenderTypes.CEL);
        translucent = new Adapter(FxRenderTypes.TRANSLUCENT_WORLD);
        ink = new Adapter(FxRenderTypes.INK);
        glow = new Adapter(FxRenderTypes.ADDITIVE_GLOW);
        seal = new Adapter(FxRenderTypes.SEAL);
        sealGlow = new Adapter(FxRenderTypes.SEAL_GLOW);
        plainSeal = new Adapter(FxRenderTypes.PLAIN_SEAL);
        plainSealGlow = new Adapter(FxRenderTypes.PLAIN_SEAL_GLOW);
        particle = new Adapter(FxRenderTypes.PARTICLE);
        particleGlow = new Adapter(FxRenderTypes.PARTICLE_GLOW);
        decal = new Adapter(FxRenderTypes.DECAL);
    }

    /** Starts a frame of spell shapes drawn with {@code pose} (camera-relative positions). */
    public static FxCanvas begin(PoseStack.Pose pose) {
        if (instance == null) instance = new FxCanvas();
        instance.pose = pose;
        instance.light = MeshFx.FULL_BRIGHT;
        instance.paint(null);
        MeshFx.outlines = com.arcaneguilds.magic.client.MagicFx.level() != FxBudget.Level.MINIMAL;
        return instance;
    }

    /** Spell shapes give off a little light: block light at least 8, so they read at night. */
    public static int magicLight(int packed) {
        int block = Math.max(packed & 0xFFFF, 8 << 4);
        return (packed & 0xFFFF0000) | block;
    }

    public FxCanvas light(int packed) {
        light = packed;
        return this;
    }

    /** Everything drawn from here on gets the colours of this spell style; null for its own colours. */
    public FxCanvas paint(SpellPaint paint) {
        this.paint = paint;
        unpainted = painted = 0;
        return this;
    }

    public SpellPaint paint() {
        return paint;
    }

    /** One colour at a time stays the same for hundreds of corners, so only the last one is kept. */
    private int painted(int argb) {
        if (argb != unpainted) {
            unpainted = argb;
            painted = paint.apply(argb);
        }
        return painted;
    }

    /** The colourless circles, which take whatever colour they are drawn in. */
    public MeshFx.Sink plainSeal() {
        return plainSeal;
    }

    public MeshFx.Sink plainSealGlow() {
        return plainSealGlow;
    }

    public FxCanvas pose(PoseStack.Pose pose) {
        this.pose = pose;
        return this;
    }

    /** Puts this pass's view into a fresh {@code stack}, for bodies drawn with the game's own model code. */
    public void copyPose(PoseStack stack) {
        stack.last().pose().set(pose.pose());
        stack.last().normal().set(pose.normal());
    }

    /** Draws everything written since {@link #begin}, pass by pass in {@link FxRenderTypes#passes} order. */
    public void end() {
        source.endBatch();
    }

    @Override public MeshFx.Sink solid() { return solid; }
    @Override public MeshFx.Sink translucent() { return translucent; }
    @Override public MeshFx.Sink ink() { return ink; }
    @Override public MeshFx.Sink glow() { return glow; }
    @Override public MeshFx.Sink seal() { return seal; }
    @Override public MeshFx.Sink sealGlow() { return sealGlow; }
    @Override public MeshFx.Sink particle() { return particle; }
    @Override public MeshFx.Sink particleGlow() { return particleGlow; }
    @Override public MeshFx.Sink decal() { return decal; }
    @Override public int light() { return light; }

    private final class Adapter implements MeshFx.Sink {
        private final RenderType type;

        Adapter(RenderType type) {
            this.type = type;
        }

        @Override
        public void vertex(float x, float y, float z, int argb, float u, float v, int packedLight) {
            VertexConsumer out = source.getBuffer(type);
            out.addVertex(pose, x, y, z).setColor(paint == null ? argb : painted(argb)).setUv(u, v).setLight(packedLight);
        }
    }
}
