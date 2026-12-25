package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.cosmetic.GuildMark;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Turns guild drawings into textures: one for each different drawing, let go when it hasn't been seen for long. */
final class GuildMarkArt {
    private GuildMarkArt() {}

    private static final int KEEP = 128;
    private static final Map<String, ResourceLocation> DRAWN = new LinkedHashMap<>(32, .75f, true);
    private static final Map<String, ResourceLocation> CRESTS = new java.util.HashMap<>();

    /** White on clear, so the wearer's ink can tint it. */
    static ResourceLocation texture(Wardrobe.Look look) {
        String art = look.drawing();
        if (!art.isEmpty()) return drawn(art);
        String motif = look.markMotif();
        return CRESTS.computeIfAbsent(motif == null || motif.isBlank() ? "crest_guild" : motif,
                m -> ArcaneGuilds.id("textures/cosmetic/" + m + ".png"));
    }

    static ResourceLocation drawn(String art) {
        var known = DRAWN.get(art);
        if (known != null) return known;
        var cells = GuildMark.decode(art);
        var image = new NativeImage(GuildMark.SIZE, GuildMark.SIZE, true);
        for (int i = 0; i < cells.length; i++)
            image.setPixelRGBA(i % GuildMark.SIZE, i / GuildMark.SIZE, cells[i] ? 0xFFFFFFFF : 0x00FFFFFF);
        var textures = Minecraft.getInstance().getTextureManager();
        var id = textures.register("arcaneguilds_guild_mark", new DynamicTexture(image));
        DRAWN.put(art, id);
        if (DRAWN.size() > KEEP) {
            var oldest = DRAWN.entrySet().iterator();
            textures.release(oldest.next().getValue());
            oldest.remove();
        }
        return id;
    }
}
