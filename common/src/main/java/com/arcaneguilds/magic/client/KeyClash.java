package com.arcaneguilds.magic.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Evan (Dec 21 2026): "I can't use my Exceed ... too much overlap". FairyCraft's keys (R V K X B H G U C Z) share
 * default letters with other keys in the pack (Xaero's minimap waypoint keys, vanilla's creative toolbar
 * save/load on C and X). When two keys in the same context share a letter, both fire, and a mod screen that
 * opens on the same press swallows the FairyCraft action.
 *
 * <p>Once per install, any other key that is still on its default letter and clashes with a FairyCraft key that
 * is still on its own default is unbound (the player can bind it again under Controls). Keys the player has set
 * themselves are never touched, and FairyCraft's own keys never move.
 */
public final class KeyClash {
    /** Bump to run the check again after FairyCraft's defaults change. */
    static final int VERSION = 1;
    private static boolean done;
    private static List<String> moved = List.of();
    private static boolean told;

    private KeyClash() {}

    /** Every other key that clashes with one of {@code ours}, as the game would fire it today. */
    public static List<KeyMapping> clashes(KeyMapping[] all, List<KeyMapping> ours) {
        var out = new ArrayList<KeyMapping>();
        for (var other : all) {
            if (ours.contains(other) || other.isUnbound() || !other.isDefault()) continue;
            for (var mine : ours) {
                if (mine.isUnbound() || !mine.isDefault()) continue;
                if (mine.same(other)) {
                    out.add(other);
                    break;
                }
            }
        }
        return out;
    }

    static void tick(Minecraft mc, List<KeyMapping> ours) {
        if (!done) {
            done = true;
            Path flag = mc.gameDirectory.toPath().resolve("config").resolve("arcaneguilds-keys.done");
            try {
                if (Files.exists(flag) && Files.readString(flag).trim().equals(Integer.toString(VERSION))) return;
                var names = new ArrayList<String>();
                for (var other : clashes(mc.options.keyMappings, ours)) {
                    names.add(Component.translatable(other.getName()).getString()
                            + " (" + other.getTranslatedKeyMessage().getString() + ")");
                    other.setKey(InputConstants.UNKNOWN);
                }
                if (!names.isEmpty()) {
                    KeyMapping.resetMapping();
                    mc.options.save();
                }
                moved = names;
                Files.createDirectories(flag.getParent());
                Files.writeString(flag, Integer.toString(VERSION));
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger("arcaneguilds").warn("FairyCraft key clash check failed", e);
            }
        }
        if (!told && mc.player != null && !moved.isEmpty()) {
            told = true;
            mc.player.displayClientMessage(Component.literal("FairyCraft freed its keys: unbound "
                    + String.join(", ", moved) + ". Set them again under Options > Controls if you use them."), false);
        }
    }
}
