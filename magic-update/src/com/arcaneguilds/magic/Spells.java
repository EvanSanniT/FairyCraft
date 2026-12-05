package com.arcaneguilds.magic;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.item.FocusItem;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class Spells {
    private static final ParticleOptions STONE_CHIPS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
    private static final ParticleOptions ICE_CHIPS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());

    private Spells() {}

    public static String spellKey(Element element, int slot) {
        return "spell.arcaneguilds." + element.name().toLowerCase(Locale.ROOT) + "." + slot;
    }

    static String kitKey(MagicData data, int slot) {
        return SpellSpec.key(data.type(), data.element(), slot);
    }

    public static void cast(ServerPlayer player, int slot) {
        if (slot < 0 || slot > 1 || !player.isAlive() || player.isSpectator()) {
            return;
        }
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!data.hasChosen()) {
            ModNetwork.openChoiceScreen(player);
            return;
        }
        if (MagicTraining.hasPendingCast(player) || IceWallCharge.active(player) || !canCast(player, data, slot)) {
            return;
        }
        SpellSpec spell = SpellSpec.of(data.type(), data.element(), slot);
        if (data.element() == Element.ICE && slot == 1) {
            IceWallCharge.begin(player, data, false);
        } else if (spell.windup() != 0) {
            MagicTraining.beginCast(player, data, slot, spell.windup());
            CastCircles.show(player, data, slot, true);
        } else {
            finish(player, slot);
        }
    }

    public static boolean beginStaffWall(ServerPlayer player) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!player.isAlive() || player.isSpectator() || data.type() != MagicType.HOLDER || data.element() != Element.ICE
            || MagicTraining.hasPendingCast(player) || IceWallCharge.active(player) || !canCast(player, data, 1)) return false;
        IceWallCharge.begin(player, data, true);
        return true;
    }

    static boolean hasFocus(ServerPlayer player, Element element) {
        return player.getMainHandItem().getItem() instanceof FocusItem focus && focus.element() == element;
    }

    static long clock(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private static boolean canCast(ServerPlayer player, MagicData data, int slot) {
        if (data.type() == MagicType.HOLDER && !hasFocus(player, data.element())) {
            message(player, "message.arcaneguilds.need_staff");
            return false;
        }
        long remaining = data.cooldownLeft(slot, clock(player));
        if (remaining > 0) {
            message(player, "message.arcaneguilds.cooldown", Component.translatable(kitKey(data, slot)),
                String.format(Locale.ROOT, "%.1f", remaining / 20.0));
            return false;
        }
        if (!player.isCreative() && data.mana() < SpellSpec.of(data.type(), data.element(), slot).mana()) {
            message(player, "message.arcaneguilds.no_mana");
            return false;
        }
        return true;
    }

    static void finish(ServerPlayer player, int slot) { finish(player, slot, 0); }

    static void finish(ServerPlayer player, int slot, int wallStage) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!player.isAlive() || player.isSpectator() || !data.hasChosen() || !canCast(player, data, slot)) {
            return;
        }
        SpellSpec spell = SpellSpec.of(data.type(), data.element(), slot);
        boolean holder = data.type() == MagicType.HOLDER;
        int tier = data.tier(slot);
        List<BlockPos> wall = List.of();
        if (data.element() == Element.ICE && slot == 1) {
            wall = wallPositions(player, holder, tier, wallStage);
            if (wall.isEmpty()) {
                message(player, "message.arcaneguilds.training.wall_blocked");
                return;
            }
        }
        boolean movement = slot == 1 && (data.element() == Element.WIND
            || data.element() == Element.LIGHTNING && !holder);
        if (movement && (!player.onGround() || player.isPassenger() || player.isFallFlying()
            || (data.element() == Element.LIGHTNING && rayEnd(player, 1.5).distanceTo(player.getEyePosition()) < 1.3))) {
            message(player, "message.arcaneguilds.training.need_footing");
            return;
        }
        if (!player.isCreative() && !data.trySpend(spell.mana())) {
            return;
        }
        long now = clock(player);
        data.startCooldown(slot, now, spell.cooldown());
        CastCircles.show(player, data, slot, false);
        boolean sealEffect = slot == 1 && SpellSeals.discharge(player, tier);
        boolean practiced = switch (data.element()) {
            case FIRE -> slot == 0 ? flame(player, holder, tier) : burst(player, holder, tier);
            case WATER -> slot == 0 ? waterJet(player, holder, tier) : mend(player, holder, tier);
            case WIND -> slot == 0 ? gale(player, holder, tier) : windMovement(player, holder, tier);
            case EARTH -> slot == 0 ? stoneSpike(player, holder, tier) : stoneSkin(player, holder, tier);
            case LIGHTNING -> slot == 0 ? lightning(player, holder, tier) : sparkStep(player, holder, tier);
            case ICE -> slot == 0 ? frost(player, holder, tier) : placeIce(player, wall, holder, tier);
            case NONE -> false;
        };
        if (slot == 0 && !practiced && tier >= 1) {
            Vec3 start = player.getEyePosition();
            var aim = player.serverLevel().clip(new ClipContext(start, start.add(player.getLookAngle().scale(12)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (aim.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                Vec3 face = Vec3.atLowerCornerOf(aim.getDirection().getNormal());
                SpellSeals.mark(player, aim.getLocation().add(face.scale(0.08)));
            }
        }
        if ((practiced || sealEffect) && !player.isCreative()) {
            int oldTier = data.tier(slot);
            if (data.practice(slot, now)) {
                MagicTraining.announceUpgrade(player, data, slot, oldTier);
            }
        }
        player.setData(ModRegistry.MAGIC, data);
        ModNetwork.sync(player);
    }

    private static boolean flame(ServerPlayer player, boolean holder, int tier) {
        List<LivingEntity> hits = line(player, holder ? 20 + 2 * tier : 18 + 2 * tier,
            holder ? 2 + (tier == 2 ? 1 : 0) : 1);
        player.playSound(SoundEvents.BLAZE_SHOOT, 0.8f, 1.1f);
        boolean success = false;
        for (LivingEntity hit : hits) {
            if (primaryHit(player, hit, (holder ? 4 : 5) + tier)) {
                hit.igniteForSeconds(2 + tier);
                if (SpellChain.CINDERLIFT.finish(player, hit)) {
                    push(hit, player.position(), 1.25);
                }
                success = true;
            }
        }
        return success;
    }

    private static boolean burst(ServerPlayer player, boolean holder, int tier) {
        double radius = holder ? 6 + tier : 3.5 + 0.5 * tier;
        List<LivingEntity> targets = holder ? cone(player, radius, 0.55, 4 + tier) : around(player, radius, 5 + tier);
        if (holder) {
            fan(player, radius, 0.55);
        } else {
            ring(player, player.position(), radius, ParticleTypes.FLAME);
        }
        player.playSound(SoundEvents.FIRECHARGE_USE, 0.8f, 1);
        boolean success = false;
        for (LivingEntity hit : targets) {
            if (hurt(player, hit, 4 + tier)) {
                hit.igniteForSeconds((holder ? 3 : 2) + tier);
                double strength = holder ? 0.5 : 0.9;
                push(hit, player.position(), strength + (SpellChain.CINDERLIFT.finish(player, hit) ? 1.25 : 0));
                success = true;
            }
        }
        return success;
    }

    private static boolean waterJet(ServerPlayer player, boolean holder, int tier) {
        List<LivingEntity> targets = line(player, (holder ? 16 : 18) + 2 * tier, 1);
        if (targets.isEmpty()) {
            return false;
        }
        LivingEntity hit = targets.getFirst();
        if (!primaryHit(player, hit, 3 + tier)) {
            return false;
        }
        hit.clearFire();
        Vec3 source = holder ? hit.position().add(hit.position().subtract(player.position())) : player.position();
        push(hit, source, 1 + 0.2 * tier);
        SpellChain.RIMELOCK.prime(player, hit);
        return true;
    }

    private static boolean mend(ServerPlayer player, boolean holder, int tier) {
        double radius = holder ? 7 + tier : 4 + 0.5 * tier;
        ring(player, player.position(), radius, ParticleTypes.SPLASH);
        boolean success = false;
        for (ServerPlayer ally : allies(player, radius)) {
            success |= ally.getHealth() < ally.getMaxHealth() || ally.isOnFire();
            motes(player, ally, ParticleTypes.FALLING_WATER, 12);
            ally.heal((holder ? 3 : 5) + tier);
            ally.clearFire();
            if (holder) {
                success |= ally.removeEffect(MobEffects.POISON);
                success |= ally.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            } else if (tier >= 1) {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40 + 20 * tier, 0));
            }
        }
        return success;
    }

    private static boolean gale(ServerPlayer player, boolean holder, int tier) {
        List<LivingEntity> targets = holder ? line(player, 16 + 2 * tier, 2 + tier)
            : cone(player, 6 + tier, 0.5, 5 + tier);
        if (!holder) {
            fan(player, 6 + tier, 0.5);
        }
        boolean success = false;
        for (LivingEntity hit : targets) {
            if (primaryHit(player, hit, (holder ? 3 : 2) + tier)) {
                push(hit, player.position(), (holder ? 1 : 1.6) + 0.2 * tier);
                SpellChain.CINDERLIFT.prime(player, hit);
                success = true;
            }
        }
        return success;
    }

    private static boolean windMovement(ServerPlayer player, boolean holder, int tier) {
        Vec3 direction = horizontalLook(player);
        if (holder) {
            move(player, direction.scale(0.9 + 0.1 * tier).add(0, 0.35, 0));
            for (ServerPlayer ally : allies(player, 4 + tier)) {
                motes(player, ally, ParticleTypes.CLOUD, 6);
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 + tier * 20, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60 + tier * 20, 0));
            }
        } else {
            move(player, direction.scale(0.45).add(0, 0.85 + 0.12 * tier, 0));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60 + tier * 30, 0));
        }
        ring(player, player.position(), 1.4, ParticleTypes.CLOUD);
        return true;
    }

    private static boolean stoneSpike(ServerPlayer player, boolean holder, int tier) {
        List<LivingEntity> targets = holder ? cone(player, 6 + tier, 0.6, 3 + tier)
            : line(player, 16 + 2 * tier, 1);
        if (holder) {
            fan(player, 6 + tier, 0.6);
        }
        boolean success = false;
        for (LivingEntity hit : targets) {
            if (primaryHit(player, hit, (holder ? 4 : 6) + tier)) {
                CastCircles.trail(player, hit.position(), hit.getEyePosition().add(0, 0.4, 0));
                if (holder) {
                    hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 + 10 * tier, 0));
                } else {
                    hit.push(0, 0.55 + 0.08 * tier, 0);
                    hit.hurtMarked = true;
                }
                success = true;
            }
        }
        return success;
    }

    private static boolean stoneSkin(ServerPlayer player, boolean holder, int tier) {
        boolean inCombat = !around(player, 12, 1).isEmpty();
        if (holder) {
            for (ServerPlayer ally : allies(player, 4 + tier)) {
                motes(player, ally, STONE_CHIPS, 14);
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80 + 20 * tier, 0));
            }
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0));
        } else {
            motes(player, player, STONE_CHIPS, 18);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 55 + 15 * tier, 1));
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.4f, 1.3f);
        ring(player, player.position(), holder ? 4 + tier : 1.2, STONE_CHIPS);
        return inCombat;
    }

    private static boolean lightning(ServerPlayer player, boolean holder, int tier) {
        if (!holder) {
            List<LivingEntity> targets = line(player, 23 + 2 * tier, 1);
            if (targets.isEmpty()) return false;
            LivingEntity target = targets.getFirst();
            Vec3 head = target.getEyePosition();
            Vec3 top = player.serverLevel().clip(new ClipContext(head, head.add(0, 4, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            CastCircles.trail(player, top, head);
            return primaryHit(player, target, 7 + tier);
        }
        List<LivingEntity> initial = line(player, 19 + 2 * tier, 1);
        if (initial.isEmpty() || !primaryHit(player, initial.getFirst(), 5 + tier)) {
            return false;
        }
        LivingEntity origin = initial.getFirst();
        double radius = 3.5 + 0.5 * tier;
        player.serverLevel().getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(radius),
            target -> target != origin && isEnemy(player.serverLevel(), player, target)
                && origin.distanceTo(target) <= radius && origin.hasLineOfSight(target) && player.hasLineOfSight(target))
            .stream().sorted(Comparator.comparingDouble(origin::distanceToSqr)).limit(1 + tier).forEach(target -> {
                primaryHit(player, target, 2 + tier);
                CastCircles.trail(player, origin.getEyePosition(), target.getEyePosition());
            });
        return true;
    }

    private static boolean sparkStep(ServerPlayer player, boolean holder, int tier) {
        if (holder) {
            ring(player, player.position(), 4 + 0.5 * tier, ParticleTypes.ELECTRIC_SPARK);
            boolean success = false;
            for (LivingEntity target : around(player, 4 + 0.5 * tier, 4 + tier)) {
                if (hurt(player, target, 2 + tier)) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25 + 10 * tier, 0));
                    success = true;
                }
            }
            return success;
        }
        CastCircles.trail(player, player.getEyePosition(), rayEnd(player, 3));
        move(player, horizontalLook(player).scale(1.05 + 0.18 * tier).add(0, 0.12, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35 + tier * 12, 0));
        ring(player, player.position(), 0.9, ParticleTypes.ELECTRIC_SPARK);
        return true;
    }

    private static boolean frost(ServerPlayer player, boolean holder, int tier) {
        List<LivingEntity> targets = holder ? cone(player, 6 + tier, 0.62, 2 + tier)
            : line(player, 19 + 2 * tier, 1);
        if (holder) {
            fan(player, 6 + tier, 0.62);
        }
        boolean success = false;
        for (LivingEntity target : targets) {
            if (!primaryHit(player, target, (holder ? 3 : 5) + tier)) {
                continue;
            }
            boolean combo = SpellChain.RIMELOCK.finish(player, target);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                20 + 8 * tier + (combo ? 20 : 0), tier == 2 ? 1 : 0));
            success = true;
        }
        return success;
    }

    private static List<BlockPos> wallPositions(ServerPlayer player, boolean holder, int tier, int stage) {
        ServerLevel level = player.serverLevel();
        Direction face = player.getDirection();
        Direction side = face.getClockWise();
        BlockPos center = player.blockPosition().relative(face, 3 + 2 * stage);
        List<BlockPos> cells = new ArrayList<>();
        int halfWidth = 1 + stage + (tier == 2 ? 1 : 0);
        for (int x = -halfWidth; x <= halfWidth; x++) {
            for (int y = 0; y < 2 + stage; y++) {
                cells.add(center.relative(side, x).above(y));
            }
        }
        if (holder) {
            BlockPos corner = center.relative(side, halfWidth);
            for (int depth = 1; depth <= (tier == 2 ? 2 : 1); depth++) {
                for (int y = 0; y < 2 + stage; y++) {
                    cells.add(corner.relative(face.getOpposite(), depth).above(y));
                }
            }
        }
        return cells.stream().filter(pos -> level.isLoaded(pos) && level.mayInteract(player, pos)
            && level.getBlockState(pos).isAir() && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()
            && level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS)
            .toList();
    }

    private static boolean placeIce(ServerPlayer player, List<BlockPos> cells, boolean holder, int tier) {
        ServerLevel level = player.serverLevel();
        BlockState state = ModRegistry.SHAPED_ICE.get().defaultBlockState();
        for (BlockPos pos : cells) {
            if (level.setBlockAndUpdate(pos, state)) {
                level.sendParticles(ICE_CHIPS, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    6, 0.34, 0.22, 0.34, 0.04);
                level.scheduleTick(pos, state.getBlock(), (holder ? 140 : 100) + 10 * tier);
            }
        }
        return true;
    }

    private static boolean primaryHit(ServerPlayer player, LivingEntity target, float damage) {
        if (!hurt(player, target, damage)) return false;
        SpellSeals.mark(player, target.position().add(0, 0.2, 0));
        return true;
    }

    static boolean hurt(ServerPlayer player, LivingEntity target, float damage) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (com.arcaneguilds.port.HarborMagic.intercept(player, target, data.element())) return false;
        if (!target.hurt(player.damageSources().indirectMagic(player, player), data.mageLevel().spellDamage(damage))) {
            return false;
        }
        ParticleOptions impact = switch (data.element()) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case WIND -> ParticleTypes.CLOUD;
            case EARTH -> STONE_CHIPS;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case ICE -> ICE_CHIPS;
            case NONE -> ParticleTypes.CRIT;
        };
        motes(player, target, impact, 16 + data.mageLevel().level());
        if (data.element() == Element.FIRE) {
            motes(player, target, ParticleTypes.LAVA, 6);
            motes(player, target, ParticleTypes.SMOKE, 7);
        }
        return true;
    }

    private static void push(LivingEntity entity, Vec3 from, double strength) {
        entity.knockback(strength, from.x - entity.getX(), from.z - entity.getZ());
        entity.hurtMarked = true;
    }

    private static Vec3 horizontalLook(ServerPlayer player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    private static void move(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    private static Vec3 rayEnd(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        return player.serverLevel().clip(new ClipContext(start, start.add(player.getLookAngle().scale(range)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    private static List<LivingEntity> line(ServerPlayer player, double range, int limit) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 end = rayEnd(player, range);
        Vec3 visualEnd = end;
        AABB box = player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1);
        List<LivingEntity> targets = new ArrayList<>();
        Set<Entity> visited = new HashSet<>();
        while (targets.size() < limit) {
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, start, end, box,
                target -> !visited.contains(target) && isEnemy(level, player, target));
            if (hit == null) {
                break;
            }
            LivingEntity target = (LivingEntity) hit.getEntity();
            targets.add(target);
            visited.add(target);
            if (targets.size() == limit) {
                visualEnd = hit.getLocation();
            }
        }
        CastCircles.trail(player, start, visualEnd);
        return targets;
    }

    private static List<LivingEntity> cone(ServerPlayer player, double range, double arc, int limit) {
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition();
        return nearby(player, range).stream()
            .filter(target -> target.getEyePosition().subtract(start).normalize().dot(look) >= arc)
            .limit(limit).toList();
    }

    private static List<LivingEntity> around(ServerPlayer player, double radius, int limit) {
        return nearby(player, radius).stream().limit(limit).toList();
    }

    private static List<LivingEntity> nearby(ServerPlayer player, double radius) {
        ServerLevel level = player.serverLevel();
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
            entity -> isEnemy(level, player, entity) && entity.distanceTo(player) <= radius && player.hasLineOfSight(entity))
            .stream().sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
    }

    private static List<ServerPlayer> allies(ServerPlayer player, double radius) {
        GuildData guilds = GuildData.get(player.server);
        return player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(radius),
            target -> target == player || !target.isSpectator() && target.isAlive() && target.distanceTo(player) <= radius
                && guilds.sameGuild(player.getUUID(), target.getUUID()) && player.hasLineOfSight(target));
    }

    public static boolean isEnemy(ServerLevel level, ServerPlayer player, Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity == player
            || entity instanceof OwnableEntity) {
            return false;
        }
        if (entity instanceof ServerPlayer target) {
            return player.server.isPvpAllowed() && !target.isSpectator() && !target.isCreative() && player.canHarmPlayer(target)
                && !GuildData.get(level.getServer()).sameGuild(player.getUUID(), target.getUUID());
        }
        return entity instanceof Enemy;
    }

    private static void motes(ServerPlayer player, LivingEntity target, ParticleOptions particle, int count) {
        player.serverLevel().sendParticles(particle, target.getX(), target.getY(0.55), target.getZ(),
            count, target.getBbWidth() * 0.4, target.getBbHeight() * 0.22, target.getBbWidth() * 0.4, 0.055);
    }

    private static void fan(ServerPlayer player, double range, double arc) {
        Vec3 start = player.getEyePosition();
        Vec3 forward = player.getLookAngle();
        Vec3 right = Vec3.directionFromRotation(0, player.getYRot() + 90);
        for (int i = -1; i <= 1; i++) {
            double angle = i * Math.acos(arc);
            Vec3 direction = forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
            Vec3 end = player.serverLevel().clip(new ClipContext(start, start.add(direction.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            CastCircles.trail(player, start, end);
        }
    }

    private static void ring(ServerPlayer player, Vec3 center, double radius, ParticleOptions particle) {
        boolean flame = particle == ParticleTypes.FLAME;
        int samples = flame ? 32 : 20;
        for (int i = 0; i < samples; i++) {
            double angle = Math.PI * 2 * i / samples;
            if (flame && i % 2 == 0) {
                double inner = radius * 0.78;
                player.serverLevel().sendParticles(ParticleTypes.SMALL_FLAME, center.x + inner * Math.cos(angle),
                    center.y + 0.55, center.z + inner * Math.sin(angle), 4, 0.07, 0.18, 0.07, 0.025);
            }
            player.serverLevel().sendParticles(particle, center.x + radius * Math.cos(angle), center.y + 0.2,
                center.z + radius * Math.sin(angle), 3, 0.05, 0.12, 0.05, 0.015);
        }
    }

    static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.GRAY), true);
    }
}
