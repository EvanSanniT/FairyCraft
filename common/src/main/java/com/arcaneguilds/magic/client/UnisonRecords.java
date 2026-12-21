package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.School;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

final class UnisonRecords {
    private static ListTag catalog = new ListTag();

    private UnisonRecords() {}

    static void sync(CompoundTag tag) {
        catalog = tag.getList("unison_raids", Tag.TAG_COMPOUND);
    }

    static void clear() {
        catalog = new ListTag();
    }

    static int height() {
        return 29 + catalog.size() * 25;
    }

    static void draw(GuiGraphics g, Font font, CompoundTag found, long ready, int left, int y, int width,
                     int ink, int muted) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        g.drawString(font, Component.translatable("unison.arcaneguilds.collection"), left, y + 4, ink, false);
        String unisonKey = HudMath.optionalKeyLabel(ClientEvents.UNISON.isUnbound(), ClientEvents.glyph(ClientEvents.UNISON));
        var status = ready > now ? Component.translatable("unison.arcaneguilds.cooldown", (ready - now + 19) / 20)
                : unisonKey.isEmpty() ? Component.translatable("unison.arcaneguilds.key_hint_unbound")
                : Component.translatable("unison.arcaneguilds.key_hint", unisonKey);
        g.drawString(font, MenuLayout.fit(status.getString(), width, font::width), left, y + 15, muted, false);
        y += 29;
        for (int i = 0; i < catalog.size(); i++, y += 25) {
            var entry = catalog.getCompound(i);
            String id = entry.getString("id");
            boolean unlocked = found.contains(id);
            int colour = unlocked ? 0xff000000 | entry.getInt("tint") : 0xff50465c;
            // Two joined seals make a small silhouette even before the entry is discovered.
            g.fill(left + 1, y + 3, left + 12, y + 18, colour);
            g.fill(left + 6, y + 6, left + 17, y + 15, colour);
            g.fill(left + 4, y + 7, left + 10, y + 14, 0xff262031);
            var name = unlocked ? Component.translatableWithFallback("raid." + id.replace(':', '.'), entry.getString("title"))
                    : Component.translatable("unison.arcaneguilds.unknown");
            g.drawString(font, MenuLayout.fit(name.getString(), width - 22, font::width), left + 21, y + 2, ink, false);
            if (!unlocked) continue;
            var discovery = found.getCompound(id);
            var school = School.find(discovery.getString("partner"));
            if (school != null && !discovery.getString("date").isEmpty()) {
                var detail = Component.translatable("unison.arcaneguilds.discovery", school.title(), discovery.getString("date"));
                g.drawString(font, MenuLayout.fit(detail.getString(), width - 22, font::width), left + 21, y + 13, muted, false);
            }
        }
    }
}
