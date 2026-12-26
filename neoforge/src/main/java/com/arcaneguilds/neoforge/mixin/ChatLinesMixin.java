package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.ActionBarDodge;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Tells {@link ActionBarDodge} how many chat lines show. */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin implements ActionBarDodge.ChatLines {
    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;

    @Override
    public int fairycraft$showing(int guiTick) {
        int n = 0;
        // newest first; the game fades a line out over its first 200 ticks
        while (n < this.trimmedMessages.size() && guiTick - this.trimmedMessages.get(n).addedTime() < 200) n++;
        return n;
    }
}
