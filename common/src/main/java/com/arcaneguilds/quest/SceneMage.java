package com.arcaneguilds.quest;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

/** Somebody in a quest scene ({@link QuestScenes}): a suspect, a prisoner, a guard, somebody on the run, or a Rune Knight who helps. Never saved. */
public class SceneMage extends StoryMage {
    @Nullable QuestScenes.Scene scene;
    /** Which of the scene's people this is. */
    int part;
    /** On their knees, waiting for the cuffs. */
    boolean beaten;

    public SceneMage(EntityType<? extends SceneMage> type, Level level) {
        super(type, level);
    }

    /** The scene tells them what to do. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (scene == null || scene.over) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || scene == null) return false;
        float take = scene.hurt(this, source, amount);
        return take > 0 && super.hurt(source, take);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && scene != null) scene.touch(p, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
