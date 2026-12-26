package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Step38bShapes;
import com.arcaneguilds.magic.kit.ArsenalEntry.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bounded client-only tracks for weapon poses and short combat effects. */
final class WeaponFx {
    private record Look(Kind kind, int tint, long until) {}
    private record Track(String phase, int owner, int victim, Kind kind, int tint, String element, Vec3 a, Vec3 b,
                         long start, int duration) {}
    private static final Map<Integer, Look> DRAWN = new HashMap<>();
    private static final List<Track> EFFECTS = new ArrayList<>();

    private WeaponFx() {}

    static void clear() {
        DRAWN.clear();
        EFFECTS.clear();
    }

    static boolean idle() { return DRAWN.isEmpty() && EFFECTS.isEmpty(); }

    static void receive(CompoundTag tag, long time) {
        int owner = tag.getInt("owner");
        String phase = tag.getString("phase");
        if (phase.equals("weapon_sheathe")) {
            DRAWN.remove(owner);
            return;
        }
        if (phase.equals("weapon_draw") && HeldItems.model(tag.getString("item")) != null) {
            HeldItems.quickDraw(owner, tag.getString("item"), time + Math.max(1, tag.getInt("ticks")));
            return;
        }
        if (tag.getString("kind").isEmpty()) return;
        if (phase.equals("weapon_shot")) HeldItems.shot(owner);
        var kind = Kind.parse(tag.getString("kind"));
        int tint = tag.getInt("tint") & 0xFFFFFF;
        if (phase.equals("weapon_draw")) {
            int ticks = tag.contains("ticks") ? Math.max(1, tag.getInt("ticks")) : 55;
            DRAWN.put(owner, new Look(kind, tint, time + ticks));
            return;
        }
        var a = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        var b = new Vec3(tag.getDouble("u"), tag.getDouble("v"), tag.getDouble("w"));
        int duration = switch (phase) {
            case "weapon_swing", "weapon_hit", "weapon_shot" -> 8;
            case "weapon_trace", "weapon_arc" -> 4;
            case "weapon_mark" -> Math.max(1, tag.getInt("ticks"));
            default -> 14;
        };
        if (EFFECTS.size() >= 96) EFFECTS.removeFirst();
        EFFECTS.add(new Track(phase, owner, tag.contains("victim") ? tag.getInt("victim") : -1, kind, tint,
                tag.getString("element"), a, b, time, duration));
        var level = Minecraft.getInstance().level;
        String sound = switch (phase) {
            case "weapon_swing" -> "weapon_swing";
            case "weapon_shot" -> kind == Kind.CARD ? "weapon_swing" : "weapon_shot";
            case "weapon_pop", "weapon_requip" -> "weapon_pop";
            default -> "";
        };
        if (level != null && !sound.isEmpty())
            level.playLocalSound(a.x, a.y, a.z, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                    com.arcaneguilds.core.ArcaneGuilds.id(sound)), net.minecraft.sounds.SoundSource.PLAYERS, .6f, 1, false);
    }

    static void draw(FxCanvas canvas, Vec3 camera, float partial) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        DRAWN.entrySet().removeIf(e -> now >= e.getValue().until || level.getEntity(e.getKey()) == null);
        EFFECTS.removeIf(t -> now - t.start >= t.duration);
        int count = 0;
        for (var e : DRAWN.entrySet()) {
            var actor = level.getEntity(e.getKey());
            if (actor == null || actor.isInvisible() || actor.isSpectator() || actor.position().distanceToSqr(camera) > 48 * 48
                    || RequipWorn.hasBody(actor.getId())    // the armour brings its own weapon
                    || HeldItems.shows(actor.getId())
                    || EFFECTS.stream().anyMatch(t -> t.owner == e.getKey() && (t.phase.equals("weapon_swing") || t.phase.equals("weapon_shot"))))
                continue;
            if (++count > FxBudget.SHAPES) break;
            Vec3 look = actor.getLookAngle();
            Vec3 hand = actor.getEyePosition(partial).subtract(camera).add(look.z * .34, -.55, -look.x * .34)
                    .add(look.scale(LedgerEffects.ownFirstPerson(actor) ? .50 : .21));
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    actor.blockPosition())));
            Step38bShapes.weapon(canvas, e.getValue().kind, hand, look.add(0, -.15, 0), e.getValue().tint, 1,
                    now + partial);
        }
        var swordSchool = com.arcaneguilds.magic.MagicKits.active().schools()
                .get(com.arcaneguilds.magic.School.SWORD_MAGIC.id);
        for (var re : GearLook.requips().entrySet()) {
            int id = re.getKey();
            if (DRAWN.containsKey(id) || swordSchool == null) continue;
            var actor = level.getEntity(id);
            if (actor == null || actor.isInvisible() || actor.isSpectator() || actor.position().distanceToSqr(camera) > 48 * 48
                    || RequipWorn.hasBody(actor.getId())    // the armour brings its own weapon
                    || EFFECTS.stream().anyMatch(t -> t.owner == id && (t.phase.equals("weapon_swing") || t.phase.equals("weapon_shot"))))
                continue;
            var entry = swordSchool.arsenalEntry(re.getValue());
            if (entry == null || entry.weapon() == null) continue;
            if (++count > FxBudget.SHAPES) break;
            Vec3 look = actor.getLookAngle();
            Vec3 hand = actor.getEyePosition(partial).subtract(camera).add(look.z * .34, -.55, -look.x * .34)
                    .add(look.scale(LedgerEffects.ownFirstPerson(actor) ? .50 : .21));
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    actor.blockPosition())));
            Step38bShapes.weapon(canvas, entry.weapon().kind(), hand, look.add(0, -.15, 0),
                    entry.rarity().color, 1, now + partial);
        }
        for (var t : EFFECTS) {
            if (!FxBudget.inRange(t.a.distanceTo(camera)) || ++count > FxBudget.SHAPES) continue;
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    net.minecraft.core.BlockPos.containing(t.a))));
            Vec3 a = t.a.subtract(camera), b = t.b.subtract(camera), dir = b.subtract(a);
            double u = Math.clamp((now - t.start + partial) / t.duration, 0, 1);
            switch (t.phase) {
                case "weapon_swing" -> Step38bShapes.swing(canvas, t.kind, a, dir, u, t.tint);
                case "weapon_shot" -> {
                    if (t.kind == Kind.CARD) Step38bShapes.cardRelease(canvas, a, dir, u, t.tint);
                    else Step38bShapes.muzzle(canvas, t.kind, a, dir, u, t.tint, !HeldItems.shows(t.owner));
                }
                case "weapon_art_fx" -> {
                    // Evan's pick 6 (Dec 14): Arts swing bigger; Dash-Slash and Lunge leave afterimages along the
                    // dash, and Slam sends a shockwave ring over the ground (visual only).
                    if (t.kind.gun()) Step38bShapes.muzzle(canvas, t.kind, a, dir, u, t.tint, !HeldItems.shows(t.owner));
                    else Step38bShapes.swing(canvas, t.kind, a, dir, Math.min(1, u * 1.6), t.tint,
                            t.kind == Kind.AXE ? 1.5 : 1.35);
                    if (t.kind == Kind.SWORD || t.kind == Kind.SPEAR) {
                        var owner = level.getEntity(t.owner);
                        if (owner != null) Step38bShapes.afterimages(canvas, a,
                                owner.getEyePosition(partial).subtract(camera), t.tint, u);
                    }
                    if (t.kind == Kind.HAMMER)
                        Step38bShapes.shockwave(canvas, a.add(0, -1.62, 0), t.tint, u, LedgerEffects.low());
                }
                case "weapon_trace" -> {
                    if (t.kind == Kind.CARD) Step38bShapes.cardTrace(canvas, a, b, u, t.tint, t.start);
                    else Step38bShapes.trace(canvas, a, b, t.tint, t.element.equals("lightning"), t.start);
                }
                case "weapon_arc" -> Step38bShapes.trace(canvas, a, b, t.tint, true, t.start);
                case "weapon_mark" -> {
                    var victim = level.getEntity(t.victim);
                    if (victim == null || !victim.isAlive()) continue;
                    Vec3 facing = camera.subtract(victim.position()).normalize();
                    Vec3 at = victim.getPosition(partial).subtract(camera).add(0, victim.getBbHeight() * .58, 0)
                            .add(facing.scale(victim.getBbWidth() * .51));
                    Step38bShapes.mark(canvas, t.kind, at, facing, u, t.tint);
                }
                default -> Step38bShapes.impact(canvas, a, t.element, t.tint, u, !t.phase.equals("weapon_hit"),
                        LedgerEffects.low());
            }
        }
    }
}
