package com.arcaneguilds.neoforge.mixin;

import com.arcaneguilds.magic.client.QuietChat;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A message of the game that says the same again takes the last one's place ({@link QuietChat}). */
@Mixin(ChatComponent.class)
abstract class ChatQuietMixin {
    @Shadow
    @Final
    private List<GuiMessage> allMessages;

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true)
    private Component fairycraftQuiet(Component line, Component same, MessageSignature signature, GuiMessageTag tag) {
        return signature != null ? line : QuietChat.add((ChatComponent) (Object) this, this.allMessages, line, tag);
    }

    @Inject(method = "addRecentChat", at = @At("HEAD"))
    private void fairycraftTyped(String text, CallbackInfo ci) {
        QuietChat.typed(text);
    }
}
