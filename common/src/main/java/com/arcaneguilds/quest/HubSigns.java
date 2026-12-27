package com.arcaneguilds.quest;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;

import java.util.List;

/**
 * The Fiore hub map's signs were written in small bold black, dark blue, dark red and grey letters, mostly on spruce and
 * dark oak, where nobody can read them (Brad, Dec 26). As players come near, each one is written again: the same words,
 * not bold, in a light shade of the same colour with a dark outline. It is saved with the world, so once is enough.
 *
 * <p>Only signs with their own styling are touched. What a player writes on a sign has none.
 */
public final class HubSigns {
    /** How many chunks round a player are looked at. */
    private static final int REACH = 4;
    /** Glowing letters get an outline in a dark shade of the sign's dye: with brown, that is nearly black. */
    static final DyeColor OUTLINE = DyeColor.BROWN;
    private static final int CREAM = 0xfff0d0, BLUE = 0x9cccff, RED = 0xffa494, GOLD = 0xffd65c, GREEN = 0xa4e88c, AQUA = 0x88e6e0, PURPLE = 0xdeb4ff;
    private static final LongSet DONE = new LongOpenHashSet();

    private HubSigns() {}

    static void reset() {
        DONE.clear();
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (var p : server.getPlayerList().getPlayers()) look(p);
    }

    /** Reads the signs in the loaded chunks round a player, each chunk once until the server stops. */
    public static void look(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) return;
        var level = p.serverLevel();
        var at = p.chunkPosition();
        for (int x = at.x - REACH; x <= at.x + REACH; x++) for (int z = at.z - REACH; z <= at.z + REACH; z++) {
            long key = ChunkPos.asLong(x, z);
            if (DONE.contains(key)) continue;
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            DONE.add(key);
            for (var be : List.copyOf(chunk.getBlockEntities().values())) if (be instanceof SignBlockEntity sign) repaint(sign);
        }
    }

    /** Whether anything on the sign had to change. */
    public static boolean repaint(SignBlockEntity sign) {
        boolean changed = false;
        for (boolean front : new boolean[]{true, false}) {
            var text = sign.getText(front);
            if (text.hasGlowingText() || !styled(text)) continue;
            for (int i = 0; i < 4; i++) text = text.setMessage(i, readable(text.getMessage(i, false)));
            sign.setText(text.setColor(OUTLINE).setHasGlowingText(true), front);
            changed = true;
        }
        return changed;
    }

    private static boolean styled(SignText text) {
        for (int i = 0; i < 4; i++) if (styled(text.getMessage(i, false))) return true;
        return false;
    }

    private static boolean styled(Component c) {
        return !c.getString().isBlank() && (c.getStyle().isBold() || c.getStyle().getColor() != null || c.getSiblings().stream().anyMatch(HubSigns::styled));
    }

    /** The same words, hover text and clicks; only bold and the colour change. */
    private static Component readable(Component c) {
        MutableComponent out = MutableComponent.create(c.getContents());
        out.setStyle(light(c.getStyle()));
        for (var part : c.getSiblings()) {
            // a part without a colour takes the one before it, so it must not get cream of its own
            var made = readable(part);
            out.append(part.getStyle().getColor() == null ? made.copy().withStyle(s -> s.withColor((net.minecraft.network.chat.TextColor) null)) : made);
        }
        return out;
    }

    private static Style light(Style s) {
        String name = s.getColor() == null ? "" : s.getColor().serialize();
        return s.withBold(null).withColor(switch (name) {
            case "dark_blue", "blue" -> BLUE;
            case "dark_red", "red" -> RED;
            case "gold", "yellow" -> GOLD;
            case "dark_green", "green" -> GREEN;
            case "dark_aqua", "aqua" -> AQUA;
            case "dark_purple", "light_purple" -> PURPLE;
            default -> CREAM;
        });
    }
}
