package com.arcaneguilds.law;

import com.arcaneguilds.quest.StoryMage;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** An officer of the Magic Council, sent after one wanted mage by the {@link Hunters}. Never saved: a new squad is sent instead. */
public class RuneKnight extends StoryMage {
    private @Nullable UUID quarry;

    public RuneKnight(EntityType<? extends RuneKnight> type, Level level) {
        super(type, level);
    }

    /** Whom this knight is after. */
    public @Nullable UUID quarry() {
        return quarry;
    }

    void after(UUID id) {
        quarry = id;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 == 0) Hunters.orders(this);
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
