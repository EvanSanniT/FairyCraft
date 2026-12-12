package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.core.ArcaneGuilds;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** E3.3: the Rose Sword's debuff. Each stack takes {@link ArmRules#ARMOUR_PER_STACK} armour; it never touches blocks. */
public final class SoftenedEffect extends MobEffect {
    public SoftenedEffect() {
        super(MobEffectCategory.HARMFUL, 0xE8507A);
        addAttributeModifier(Attributes.ARMOR, ArcaneGuilds.id("rose_softened"), -ArmRules.ARMOUR_PER_STACK,
                AttributeModifier.Operation.ADD_VALUE);
    }
}
