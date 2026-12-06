package com.arcaneguilds.magic.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Render types for spell shapes, built only from vanilla {@link RenderType#create} and {@link
 * RenderStateShard} pieces so they work the same on Fabric and NeoForge. All use the vanilla text
 * shader (texture × vertex colour × lightmap, no normal shading): the cel tones come from the
 * vertex colours MeshFx picks per face.
 */
public final class FxRenderTypes extends RenderStateShard {
    private FxRenderTypes() {
        super("arcaneguilds_fx", () -> {}, () -> {});
    }

    /** One sheet holds every material tile, so all bodies batch into a single draw. */
    public static final ResourceLocation SHEET =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/fx/materials.png");

    private static final int BUFFER = 1 << 18;

    /** Opaque cel bodies: culled, depth-writing, lit by the world. */
    public static final RenderType CEL =
            RenderType.create(
                    "arcaneguilds_fx_cel",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    BUFFER,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_TEXT_SHADER)
                            .setTextureState(new TextureStateShard(SHEET, false, false))
                            .setTransparencyState(NO_TRANSPARENCY)
                            .setCullState(CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .createCompositeState(false));

    /** Translucent cel bodies (shields, walls): blended, still depth-writing so the ink stays behind. */
    public static final RenderType TRANSLUCENT_WORLD =
            RenderType.create(
                    "arcaneguilds_fx_translucent",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    BUFFER,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_TEXT_SHADER)
                            .setTextureState(new TextureStateShard(SHEET, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .createCompositeState(false));

    /** Inverted-hull ink: the same state as CEL, drawn after the bodies. */
    public static final RenderType INK =
            RenderType.create(
                    "arcaneguilds_fx_ink",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    BUFFER,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_TEXT_SHADER)
                            .setTextureState(new TextureStateShard(SHEET, false, false))
                            .setTransparencyState(NO_TRANSPARENCY)
                            .setCullState(CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .createCompositeState(false));

    /** Glow parts: additive, both sides, full-bright, depth-tested but not depth-writing. */
    public static final RenderType ADDITIVE_GLOW =
            RenderType.create(
                    "arcaneguilds_fx_glow",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    BUFFER,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_TEXT_SHADER)
                            .setTextureState(new TextureStateShard(SHEET, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));

    /** Layered beam quads (BeamRenderer, step L3): additive like glow parts. */
    public static final RenderType BEAM = ADDITIVE_GLOW;

    /** Draw order for one frame of spell shapes. */
    public static RenderType[] passes() {
        return new RenderType[] {CEL, TRANSLUCENT_WORLD, INK, ADDITIVE_GLOW};
    }
}
