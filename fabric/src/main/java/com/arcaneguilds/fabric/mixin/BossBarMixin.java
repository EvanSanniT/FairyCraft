package com.arcaneguilds.fabric.mixin;

import com.arcaneguilds.magic.client.OverheadBars;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Bosses with their bar above their head don't have one on the screen as well ({@link OverheadBars}). */
@Mixin(BossHealthOverlay.class)
abstract class BossBarMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> fairycraftOverhead(Map<UUID, LerpingBossEvent> events) {
        return events.values().stream().filter(e -> !OverheadBars.take(e)).toList();
    }
}
