package com.arcaneguilds.magic;

import net.minecraft.ChatFormatting;

public enum Element {
   NONE(ChatFormatting.GRAY, 11184810),
   FIRE(ChatFormatting.RED, 16733474),
   WATER(ChatFormatting.BLUE, 3377407),
   WIND(ChatFormatting.GREEN, 10092492),
   EARTH(ChatFormatting.GOLD, 11171652),
   LIGHTNING(ChatFormatting.YELLOW, 16772659),
   ICE(ChatFormatting.AQUA, 10414335);

   public final ChatFormatting chatColor;
   public final int rgb;

   private Element(ChatFormatting chatColor, int rgb) {
      this.chatColor = chatColor;
      this.rgb = rgb;
   }

   public static Element byName(String name) {
      for (Element e : values()) {
         if (e.name().equalsIgnoreCase(name)) {
            return e;
         }
      }

      return NONE;
   }

   public static Element[] choosable() {
      return new Element[]{FIRE, WATER, WIND, EARTH, LIGHTNING, ICE};
   }

   public String translationKey() {
      return "magic.arcaneguilds.element." + this.name().toLowerCase();
   }
}
