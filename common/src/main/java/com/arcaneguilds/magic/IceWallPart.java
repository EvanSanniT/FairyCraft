package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One invisible, solid column of the Ice-Make: Shield wall. Not a block (magic never changes
 * terrain): an entity players and mobs collide with, the way they collide with a boat, on both
 * the server and every client, so nobody can walk through the drawn wall. Entity boxes cannot
 * turn, so a wall at any angle is a row of overlapping columns {@link #SIZE} wide; the ice the
 * players see is drawn by the client from the guard message. Never saved: a wall lives a few
 * seconds and {@link Casting} removes it when the guard ends.
 */
public final class IceWallPart extends Entity {
    /** Column width in blocks; the height is the wall's full height. */
    public static final float SIZE = .5f;
    /** Columns sit at most this far apart, so even a diagonal wall has no gap a mob fits through. */
    static final double STEP = .45;
    /** How often (ticks) a column checks that its wall still stands; a stray one removes itself. */
    private static final int CHECK = 20;

    public IceWallPart(EntityType<? extends IceWallPart> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Column centres along the pane, from one edge to the other, kept inside the drawn ice. */
    public static List<Vec3> columns(IceGuard wall) {
        Vec3 side = new Vec3(-wall.normal().z, 0, wall.normal().x);
        var out = new ArrayList<Vec3>();
        for (double x : SpellGeometry.columnOffsets(wall.radius(), SIZE, STEP))
            out.add(wall.center().add(side.scale(x)).add(0, -IceGuard.HEIGHT, 0));
        return out;
    }

    /** Raises the solid columns for a wall; the caller discards them when it ends. */
    static List<IceWallPart> raise(ServerLevel level, IceGuard wall) {
        var parts = new ArrayList<IceWallPart>();
        for (Vec3 at : columns(wall)) {
            var part = new IceWallPart(ModRegistry.ICE_WALL.get(), level);
            part.moveTo(at.x, at.y, at.z, 0, 0);
            if (level.addFreshEntity(part)) parts.add(part);
        }
        return parts;
    }

    /**
     * Raises the solid columns of any upright magic wall {@code 2 * radius} wide whose bottom
     * centre is {@code base}, facing {@code normal} (Iron Rock Wall uses the 3-tall type).
     */
    static List<IceWallPart> raise(ServerLevel level, EntityType<IceWallPart> type, Vec3 base, Vec3 normal,
                                   double radius) {
        Vec3 side = new Vec3(-normal.z, 0, normal.x);
        var parts = new ArrayList<IceWallPart>();
        for (double x : SpellGeometry.columnOffsets(radius, SIZE, STEP)) {
            Vec3 at = base.add(side.scale(x));
            var part = new IceWallPart(type, level);
            part.moveTo(at.x, at.y, at.z, 0, 0);
            if (level.addFreshEntity(part)) parts.add(part);
        }
        return parts;
    }

    @Override
    public void tick() {
        // Walls have no fixed life here (the ice wall stands until it breaks or its caster casts
        // again), so a column lives as long as its wall; one left behind removes itself.
        if (!level().isClientSide && tickCount % CHECK == 0 && !Casting.standing(this)) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }
}
