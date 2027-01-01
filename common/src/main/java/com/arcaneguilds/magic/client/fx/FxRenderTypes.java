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

    /** Guild marks: smooth, see-through at the edges, lit like the body they lie on and pulled a hair off it so they don't flicker. */
    public static RenderType tattoo(ResourceLocation texture) {
        return RenderType.create(
                "arcaneguilds_tattoo",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                        .setTextureState(new TextureStateShard(texture, true, true))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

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

    /** Layered beam and trail quads: additive like glow parts. */
    public static final RenderType BEAM = ADDITIVE_GLOW;

    public static final ResourceLocation SEALS =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/fx/seals.png");
    public static final ResourceLocation PARTICLES =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/fx/particles.png");

    private static RenderType flat(String name, ResourceLocation texture, boolean additive, boolean blur) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS,
                BUFFER,
                false,
                !additive,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_TEXT_SHADER)
                        .setTextureState(new TextureStateShard(texture, blur, false))
                        .setTransparencyState(additive ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** Seal layers: smooth-filtered, both sides, blended, full-bright, no depth writes. */
    public static final RenderType SEAL = flat("arcaneguilds_fx_seal", SEALS, false, true);

    public static final RenderType SEAL_GLOW = flat("arcaneguilds_fx_seal_glow", SEALS, true, true);

    /** Every circle in white and grey, and the circles of the spell styles (tools/art/fx/make_style_seals.py). */
    public static final ResourceLocation PLAIN_SEALS =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/fx/seals_plain.png");

    public static final RenderType PLAIN_SEAL = flat("arcaneguilds_fx_plain_seal", PLAIN_SEALS, false, true);

    public static final RenderType PLAIN_SEAL_GLOW = flat("arcaneguilds_fx_plain_seal_glow", PLAIN_SEALS, true, true);

    /** The signs in the Spirit World's sky ({@link com.arcaneguilds.world.spirit.client.SpiritSigns}), drawn on their own. */
    public static final RenderType SKY_SIGNS = flat("arcaneguilds_sky_signs",
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/environment/spirit_signs.png"), true, true);

    /** Our particle sprites: pixel-sharp, blended. */
    public static final RenderType PARTICLE = flat("arcaneguilds_fx_particle", PARTICLES, false, false);

    public static final RenderType PARTICLE_GLOW = flat("arcaneguilds_fx_particle_glow", PARTICLES, true, false);

    public static final ResourceLocation DECALS =
            ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/fx/decals.png");

    /**
     * Ground marks: pixel-sharp, blended, lit by the world, pulled towards the camera a little
     * (vanilla's view-offset layering) so they never fight the block top they lie on.
     */
    public static final RenderType DECAL =
            RenderType.create(
                    "arcaneguilds_fx_decal",
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    BUFFER,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_TEXT_SHADER)
                            .setTextureState(new TextureStateShard(DECALS, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));

    /** Draw order for one frame of spell visuals. */
    public static RenderType[] passes() {
        return new RenderType[] {
            CEL, TRANSLUCENT_WORLD, INK, DECAL, SEAL, PLAIN_SEAL, PARTICLE, ADDITIVE_GLOW, SEAL_GLOW, PLAIN_SEAL_GLOW, PARTICLE_GLOW
        };
    }
}
