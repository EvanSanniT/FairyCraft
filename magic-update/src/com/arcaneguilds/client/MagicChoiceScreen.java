package com.arcaneguilds.client;

import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.SpellSpec;
import com.arcaneguilds.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MagicChoiceScreen extends Screen {
   private MagicType type = MagicType.NONE;
   private Element element = Element.NONE;
   private int step = 1;

   public MagicChoiceScreen() {
      super(Component.translatable("screen.arcaneguilds.choose.title"));
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int y = this.height / 2;
      if (this.step == 1) {
         this.addRenderableWidget(
            Button.builder(Component.translatable(MagicType.CASTER.translationKey()), b -> this.pickType(MagicType.CASTER))
               .bounds(cx - 155, y + 40, 150, 20)
               .build()
         );
         this.addRenderableWidget(
            Button.builder(Component.translatable(MagicType.HOLDER.translationKey()), b -> this.pickType(MagicType.HOLDER))
               .bounds(cx + 5, y + 40, 150, 20)
               .build()
         );
      } else if (this.step == 2) {
         Element[] all = Element.choosable();
         int perRow = 3;
         int bw = 90;
         int gap = 6;
         int total = perRow * bw + (perRow - 1) * gap;

         for (int i = 0; i < all.length; i++) {
            Element e = all[i];
            int col = i % perRow;
            int row = i / perRow;
            this.addRenderableWidget(
               Button.builder(Component.translatable(e.translationKey()).withStyle(e.chatColor), b -> this.pickElement(e))
                  .bounds(cx - total / 2 + col * (bw + gap), y - 10 + row * 24, bw, 20)
                  .build()
            );
         }

         this.addRenderableWidget(Button.builder(Component.translatable("screen.arcaneguilds.back"), b -> {
            this.step = 1;
            this.rebuildWidgets();
         }).bounds(cx - 50, y + 60, 100, 20).build());
      } else {
         this.addRenderableWidget(
            Button.builder(Component.translatable("screen.arcaneguilds.confirm"), b -> this.confirm()).bounds(cx - 155, y + 60, 150, 20).build()
         );
         this.addRenderableWidget(Button.builder(Component.translatable("screen.arcaneguilds.back"), b -> {
            this.step = 2;
            this.rebuildWidgets();
         }).bounds(cx + 5, y + 60, 150, 20).build());
      }
   }

   private void pickType(MagicType t) {
      this.type = t;
      this.step = 2;
      this.rebuildWidgets();
   }

   private void pickElement(Element e) {
      this.element = e;
      this.step = 3;
      this.rebuildWidgets();
   }

   private void confirm() {
      ModNetwork.chooseFromClient(this.type, this.element);
      this.onClose();
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      int cx = this.width / 2;
      int y = this.height / 2;
      g.drawCenteredString(this.font, this.title, cx, y - 80, 14725375);
      if (this.step == 1) {
         g.drawCenteredString(this.font, Component.translatable("screen.arcaneguilds.choose.type"), cx, y - 60, 16777215);
         g.drawWordWrap(this.font, Component.translatable("screen.arcaneguilds.caster.desc"), cx - 155, y - 40, 150, 13421772);
         g.drawWordWrap(this.font, Component.translatable("screen.arcaneguilds.holder.desc"), cx + 5, y - 40, 150, 13421772);
      } else if (this.step == 2) {
         g.drawCenteredString(
            this.font, Component.translatable("screen.arcaneguilds.choose.element", Component.translatable(this.type.translationKey())), cx, y - 60, 16777215
         );
         g.drawCenteredString(this.font, Component.translatable("screen.arcaneguilds.choose.hint"), cx, y - 40, 11184810);
      } else {
         g.drawCenteredString(
            this.font,
            Component.translatable(
               "screen.arcaneguilds.summary", Component.translatable(this.element.translationKey()), Component.translatable(this.type.translationKey())
            ),
            cx,
            y - 60,
            this.element.rgb
         );
         drawSpell(g, cx, y - 44, 0);
         drawSpell(g, cx, y, 1);
         g.drawCenteredString(font, Component.translatable(type == MagicType.HOLDER
            ? "screen.arcaneguilds.controls.holder" : "screen.arcaneguilds.controls.caster"), cx, y + 45, 0xFFCC91);
      }
   }

   private void drawSpell(GuiGraphics graphics, int center, int top, int slot) {
      String key = SpellSpec.key(type, element, slot);
      Component input = (slot == 0 ? ClientEvents.CAST_PRIMARY : ClientEvents.CAST_SECONDARY).getTranslatedKeyMessage();
      graphics.drawCenteredString(font, Component.translatable("screen.arcaneguilds.spell_preview",
         input, Component.translatable(key)), center, top, 0xFFFFFF);
      graphics.drawCenteredString(font, SpellSpec.of(type, element, slot).timing(), center, top + 11, 0x86D4EE);
      int descriptionWidth = Math.min(310, width - 12);
      graphics.drawWordWrap(font, Component.translatable(key + ".desc"), center - descriptionWidth / 2,
         top + 22, descriptionWidth, 0xDDDDDD);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
