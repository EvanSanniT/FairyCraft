package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.HubSigns;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Signs of the hub map that nobody could read. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ReadableTextTests {
    private static SignBlockEntity sign(GameTestHelper h, BlockPos at, Component... lines) {
        h.setBlock(at, Blocks.SPRUCE_SIGN);
        SignBlockEntity sign = h.getBlockEntity(at);
        var text = sign.getFrontText();
        for (int i = 0; i < lines.length; i++) text = text.setMessage(i, lines[i]);
        sign.setText(text, true);
        return sign;
    }

    @GameTest(template = "empty", batch = "readable_text", timeoutTicks = 100)
    public static void aMapSignIsWrittenInLightLetters(GameTestHelper h) {
        var click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/spawn");
        var sign = sign(h, new BlockPos(1, 2, 1),
                Component.literal("Harbor Master").withStyle(s -> s.withBold(true).withColor(ChatFormatting.DARK_BLUE).withClickEvent(click)),
                Component.literal("Magnolia Harbor").withStyle(ChatFormatting.BLACK),
                Component.empty().append(Component.literal("Open ").withStyle(ChatFormatting.DARK_RED)).append(Component.literal("now").withStyle(ChatFormatting.BOLD)));
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        HubSigns.look(p);
        var text = sign.getFrontText();
        h.assertTrue(text.hasGlowingText(), "the letters get an outline");
        String[] words = {"Harbor Master", "Magnolia Harbor", "Open now", ""};
        for (int i = 0; i < 4; i++) {
            var line = text.getMessage(i, false);
            h.assertTrue(line.getString().equals(words[i]), "the words stay: " + line.getString());
            for (var part : line.toFlatList()) {
                h.assertTrue(!part.getStyle().isBold(), "nothing is bold: " + part);
                if (part.getString().isEmpty()) continue;
                int c = part.getStyle().getColor().getValue();
                double light = .3 * (c >> 16 & 255) + .59 * (c >> 8 & 255) + .11 * (c & 255);
                h.assertTrue(light > 170, "light letters: " + part);
            }
        }
        h.assertTrue(click.equals(text.getMessage(0, false).getStyle().getClickEvent()), "a sign that did something still does");
        h.assertTrue(!sign.getBackText().hasGlowingText(), "an empty side is left alone");
        h.assertTrue(!HubSigns.repaint(sign), "once is enough");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "readable_text", timeoutTicks = 100)
    public static void whatAPlayerWroteIsLeftAlone(GameTestHelper h) {
        var sign = sign(h, new BlockPos(1, 2, 1), Component.literal("Bob's house"));
        var before = sign.getFrontText();
        h.assertTrue(!HubSigns.repaint(sign) && sign.getFrontText() == before, "no change");
        h.succeed();
    }
}
