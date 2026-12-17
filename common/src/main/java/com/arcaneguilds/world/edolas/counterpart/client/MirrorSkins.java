package com.arcaneguilds.world.edolas.counterpart.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * E3.6: a counterpart wears its owner's skin with the hues turned half way round the colour wheel. Made on this
 * client from the skin texture it already has; nothing is stored or sent anywhere.
 */
public final class MirrorSkins {
    private record Made(ResourceLocation source, ResourceLocation mirrored) {}

    private static final Map<UUID, Made> made = new HashMap<>();

    private MirrorSkins() {}

    /** The owner's skin as this client knows it: from the player list if they're online, else the default for them. */
    static PlayerSkin skin(UUID owner) {
        var mc = Minecraft.getInstance();
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(owner);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(owner);
    }

    /** The mirrored texture for {@code owner}, made once per source skin (and remade when the skin changes). */
    public static ResourceLocation texture(UUID owner) {
        PlayerSkin skin = skin(owner);
        var known = made.get(owner);
        if (known != null && known.source().equals(skin.texture())) return known.mirrored();
        var mirrored = mirror(owner, skin.texture());
        if (mirrored == null) return skin.texture();
        if (known != null) Minecraft.getInstance().getTextureManager().release(known.mirrored());
        made.put(owner, new Made(skin.texture(), mirrored));
        return mirrored;
    }

    /** Reads the skin back from the GPU and writes a hue-inverted copy. Null if it isn't ready yet. */
    static ResourceLocation mirror(UUID owner, ResourceLocation source) {
        var tm = Minecraft.getInstance().getTextureManager();
        var tex = tm.getTexture(source);
        if (tex == null || tex.getId() <= 0) return null;
        RenderSystem.assertOnRenderThread();
        RenderSystem.bindTexture(tex.getId());
        int[] w = new int[1], h = new int[1];
        org.lwjgl.opengl.GL11.glGetTexLevelParameteriv(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH, w);
        org.lwjgl.opengl.GL11.glGetTexLevelParameteriv(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT, h);
        if (w[0] < 64 || h[0] < 32) return null;
        var img = new NativeImage(w[0], h[0], false);
        img.downloadTexture(0, false);
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++) img.setPixelRGBA(x, y, com.arcaneguilds.world.edolas.counterpart.CounterpartRules.invertHue(img.getPixelRGBA(x, y)));
        var id = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "counterpart/" + owner.toString().replace("-", ""));
        tm.register(id, new DynamicTexture(img));
        return id;
    }

    /** Forgets every mirrored skin (leaving a world). */
    public static void clear() {
        var tm = Minecraft.getInstance().getTextureManager();
        for (var m : made.values()) tm.release(m.mirrored());
        made.clear();
    }
}
