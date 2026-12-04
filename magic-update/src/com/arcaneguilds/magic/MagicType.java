package com.arcaneguilds.magic;

public enum MagicType {
   NONE,
   CASTER,
   HOLDER;

   public static MagicType byName(String name) {
      for (MagicType t : values()) {
         if (t.name().equalsIgnoreCase(name)) {
            return t;
         }
      }

      return NONE;
   }

   public String translationKey() {
      return "magic.arcaneguilds.type." + this.name().toLowerCase();
   }
}
