package com.arcaneguilds.world.edolas;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** The X-Ball's effect: Earth Land magic answers in Edolas while it lasts. It does nothing on its own. */
public final class XBallEffect extends MobEffect {
    public XBallEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8D36A);
    }
}
