package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.LabelStack;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Poses;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * L5: what other players see before a spell fires. The caster's arms take the move's cast pose
 * (third person, both loaders), a school-coloured silhouette glows around them while they cast,
 * and the move's name pops up above them as it fires (your own goes to the action bar). Running
 * out of Ethernano makes the seal sputter out with grey smoke and a dull sound. All client side,
 * timed on the fx clock so the hit pause freezes poses too.
 */
public final class CastFx {
    private CastFx() {}

    private static final class State {
        MoveDef move;
        Poses.Pose pose;
        double windup = Double.NaN, release = Double.NaN;
    }

    private record Callout(MoveDef move, double born) {}
    private record WorldCallout(MoveDef move, Component label, Vec3 at, double born, int rgb) {}
    private record DamageNumber(MoveDef move, Vec3 at, float amount, boolean bonus, double born, double dx, double dz) {}
    private record RankFlash(int owner, Vec3 fallbackAt, int color, String letter, double born) {}
    private record LabelEntry(Component text, Vec3 at, int rgb, float alpha, float scale) {}

    private static final Map<Integer, State> STATES = new HashMap<>();
    /** Mages whose fists still burn from their last spell: a Fire Dragon Slayer's stay alight between casts. */
    private record Kindled(MoveDef move, double at) {}
    private static final Map<Integer, Kindled> KINDLED = new HashMap<>();
    static final double KINDLED_TICKS = 60, KINDLED_FADE = 15;
    private static final Map<Integer, Callout> CALLOUTS = new HashMap<>();
    private static final WorldCallout[] WIN_CALLOUTS = new WorldCallout[8];
    private static final DamageNumber[] NUMBERS = new DamageNumber[32];
    private static final RankFlash[] RANK_FLASHES = new RankFlash[8];
    private static int winNext, numberNext, rankFlashNext;
    private static final double CALLOUT_TICKS = 30, DAMAGE_TICKS = 20, RANK_FLASH_TICKS = 45,
            CALLOUT_RANGE = 24, AURA_AFTER = 4;
    private static boolean callouts = true, damageNumbers = true;

    static Poses.Pose pose(MoveDef m) {
        if (m != null && m.fx().pose() != null && !m.fx().pose().isBlank()) {
            try {
                return Poses.Pose.valueOf(m.fx().pose().trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }
        return FxPresets.get(m).pose;
    }

    private static Component displayName(MoveDef m) {
        return Component.translatableWithFallback(m.translationKey(), m.title());
    }

    private static Path calloutSetting() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-no-callouts");
    }

    private static Path damageNumberSetting() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-no-damage-numbers");
    }

    static void init() {
        callouts = !Files.isRegularFile(calloutSetting());
        damageNumbers = !Files.isRegularFile(damageNumberSetting());
    }

    static void callouts(boolean on) {
        callouts = on;
        try {
            if (on) Files.deleteIfExists(calloutSetting());
            else {
                Files.createDirectories(calloutSetting().getParent());
                Files.writeString(calloutSetting(), "off");
            }
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft callout setting", e);
        }
        var player = Minecraft.getInstance().player;
        if (player != null)
            player.displayClientMessage(Component.translatable(on ? "arcaneguilds.callouts.on" : "arcaneguilds.callouts.off"), true);
    }

    static void damageNumbers(boolean on) {
        damageNumbers = on;
        try {
            if (on) Files.deleteIfExists(damageNumberSetting());
            else {
                Files.createDirectories(damageNumberSetting().getParent());
                Files.writeString(damageNumberSetting(), "off");
            }
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft damage number setting", e);
        }
        var player = Minecraft.getInstance().player;
        if (player != null)
            player.displayClientMessage(Component.translatable(on ? "arcaneguilds.damagenumbers.on" : "arcaneguilds.damagenumbers.off"), true);
    }

    static void clear() {
        STATES.clear();
        KINDLED.clear();
        CALLOUTS.clear();
        java.util.Arrays.fill(WIN_CALLOUTS, null);
        java.util.Arrays.fill(NUMBERS, null);
        java.util.Arrays.fill(RANK_FLASHES, null);
    }

    static void rankFlash(int owner, Vec3 at, int rgb, String letter) {
        rankFlash(owner, at, rgb, letter, 0);
    }

    static void rankFlash(int owner, Vec3 at, int rgb, String letter, int aged) {
        int i = rankFlashNext;
        rankFlashNext = (rankFlashNext + 1) % RANK_FLASHES.length;
        RANK_FLASHES[i] = new RankFlash(owner, at, rgb, letter, ImpactFx.now(0) - aged);
    }

    static void damageNumber(MoveDef m, Vec3 at, float amount, boolean bonus) {
        if (!damageNumbers || amount <= 0f) return;
        int cap = LedgerEffects.low() ? 12 : NUMBERS.length;
        int i = numberNext;
        numberNext = (numberNext + 1) % cap;
        double angle = (i * 2.39996) % (Math.PI * 2);
        double r = ((i % 4) + 1) * 0.06;
        NUMBERS[i] = new DamageNumber(m, at, amount, bonus, ImpactFx.now(0), Math.cos(angle) * r, Math.sin(angle) * r);
    }

    static void clashWon(MoveDef m, Vec3 at) {
        if (!callouts) return;
        int i = winNext;
        winNext = (winNext + 1) % WIN_CALLOUTS.length;
        WIN_CALLOUTS[i] = new WorldCallout(m, Component.translatable("callout.arcaneguilds.clash_won"),
                at.add(0, 0.55, 0), ImpactFx.now(0), 0);
    }

    static void reaction(String key, String fallback, Vec3 at, int rgb, int aged) {
        if (!callouts) return;
        int i = winNext;
        winNext = (winNext + 1) % WIN_CALLOUTS.length;
        WIN_CALLOUTS[i] = new WorldCallout(null, Component.translatableWithFallback(key, fallback),
                at.add(0, 0.72, 0), ImpactFx.now(0) - aged, rgb);
    }

    /** A cast's tell began {@code aged} fx ticks ago. */
    static void tell(int owner, MoveDef m, int aged) {
        if (m == null) return;
        var s = STATES.computeIfAbsent(owner, k -> new State());
        s.move = m;
        s.pose = pose(m);
        s.windup = ImpactFx.now(0) - aged;
        s.release = Double.NaN;
    }

    /** The spell fired {@code aged} fx ticks ago: snap to the release pose and call out its name. */
    static void release(int owner, MoveDef m, int aged) {
        if (m == null) return;
        var s = STATES.computeIfAbsent(owner, k -> new State());
        if (s.move == null || !s.move.id().equals(m.id()) || Double.isNaN(s.windup)) {
            s.move = m;
            s.pose = pose(m);
            s.windup = ImpactFx.now(0) - aged - 1;
        }
        s.release = ImpactFx.now(0) - aged;
        if (m.school().equals("arcaneguilds:fire_dragon_slayer")) KINDLED.put(owner, new Kindled(m, s.release));
        if (!callouts) return;
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == owner) {
            if (aged == 0)
                mc.player.displayClientMessage(Component.empty().append(displayName(m))
                        .withStyle(st -> st.withColor(TextColor.fromRgb(MagicFx.tint(m, Math.round(ImpactFx.now(0))))).withBold(true)), true);
            if (mc.options.getCameraType().isFirstPerson()) return;
        }
        CALLOUTS.put(owner, new Callout(m, ImpactFx.now(0) - aged));
    }

    /** The cast ended before it fired. */
    static void cancel(int owner) {
        STATES.remove(owner);
    }

    private static final FxParticles.Style SMOKE = new FxParticles.Style(SchoolFx.EARTH, .03, .5, .8, -.002f, .9f,
            .22f, 14, 20, FxParticles.Sprite.PUFF, 0x8C8A90);

    /** Out of Ethernano: grey smoke at the hand and a dull fizzle (the seal sputter is drawn by LedgerEffects). */
    static void noMana(int owner, MoveDef m, Vec3 hand) {
        STATES.remove(owner);
        SoundStacks.play(SoundStacks.FIZZLE, hand);
        MagicFx.PARTICLES.burst(SMOKE, 8, hand.x, hand.y, hand.z, 0, 1, 0,
                Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(hand), owner, -2,
                Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == owner, false);
    }

    /** How brightly this mage's fists still burn after a spell, 0 to 1. */
    static double kindled(int id, float partial) {
        var k = KINDLED.get(id);
        return k == null ? 0 : Math.clamp((KINDLED_TICKS - ImpactFx.now(partial) + k.at) / KINDLED_FADE, 0, 1);
    }

    /** The spell that set them alight, or null. */
    static MoveDef kindling(int id) {
        var k = KINDLED.get(id);
        return k == null ? null : k.move;
    }

    /** How far into its casting pose this mage is, 0 (not casting) to 1. */
    static double weight(int id, float partial) {
        var s = STATES.get(id);
        return s == null ? 0 : Poses.angles(s.pose, ImpactFx.now(partial), s.windup, s.release, s.move == null ? 0 : s.move.windupTicks(), OUT);
    }

    static MoveDef casting(int id) {
        var s = STATES.get(id);
        return s == null ? null : s.move;
    }

    static boolean bothHands(int id) {
        var s = STATES.get(id);
        return s != null && s.pose != Poses.Pose.PALM_THRUST && s.pose != Poses.Pose.SWORD_SLASH;
    }

    static void tick() {
        double now = ImpactFx.now(0);
        KINDLED.values().removeIf(k -> now - k.at > KINDLED_TICKS);
        STATES.values().removeIf(s -> !Double.isNaN(s.release) && now - s.release > Poses.HOLD + Poses.EASE_OUT
                || Double.isNaN(s.release) && now - s.windup > 200);
        CALLOUTS.values().removeIf(c -> now - c.born > CALLOUT_TICKS);
        for (int i = 0; i < WIN_CALLOUTS.length; i++) {
            if (WIN_CALLOUTS[i] != null && now - WIN_CALLOUTS[i].born > CALLOUT_TICKS) WIN_CALLOUTS[i] = null;
        }
        for (int i = 0; i < NUMBERS.length; i++) {
            if (NUMBERS[i] != null && now - NUMBERS[i].born > DAMAGE_TICKS) NUMBERS[i] = null;
        }
        for (int i = 0; i < RANK_FLASHES.length; i++) {
            if (RANK_FLASHES[i] != null && now - RANK_FLASHES[i].born > RANK_FLASH_TICKS) RANK_FLASHES[i] = null;
        }
    }

    static boolean idle() {
        if (!STATES.isEmpty() || !CALLOUTS.isEmpty()) return false;
        for (var wc : WIN_CALLOUTS) if (wc != null) return false;
        for (var dn : NUMBERS) if (dn != null) return false;
        for (var rf : RANK_FLASHES) if (rf != null) return false;
        return true;
    }

    private static final float[] OUT = new float[6];

    /** Called at the end of {@code HumanoidModel.setupAnim} on both loaders. */
    public static void apply(HumanoidModel<?> model, LivingEntity e, float ageInTicks) {
        float partial = ageInTicks - (float) Math.floor(ageInTicks);
        HeldItems.pose(model, e, partial);
        if (STATES.isEmpty()) return;
        var s = STATES.get(e.getId());
        if (s == null) return;
        double w = Poses.angles(s.pose, ImpactFx.now(partial), s.windup, s.release,
                s.move == null ? 0 : s.move.windupTicks(), OUT);
        if (w <= 0) return;
        boolean left = e.getMainArm() == HumanoidArm.LEFT;
        // Left-handed casters mirror the pose: arms swap and turn the other way.
        var main = left ? model.leftArm : model.rightArm;
        var off = left ? model.rightArm : model.leftArm;
        float m = left ? -1 : 1;
        main.xRot = Poses.blend(main.xRot, OUT[0], w);
        main.yRot = Poses.blend(main.yRot, OUT[1] * m, w);
        main.zRot = Poses.blend(main.zRot, OUT[2] * m, w);
        off.xRot = Poses.blend(off.xRot, OUT[3], w);
        off.yRot = Poses.blend(off.yRot, OUT[4] * m, w);
        off.zRot = Poses.blend(off.zRot, OUT[5] * m, w);
    }

    /** Silhouette strength while casting: builds through the wind-up, fading just after it fires. */
    static float aura(double now, double windup, double release) {
        return aura(now, windup, release, 0);
    }

    static float aura(double now, double windup, double release, int windupTicks) {
        if (Double.isNaN(windup) || now < windup) return 0;
        double age = now - windup;
        double riseLen = windupTicks > 0 ? Math.min(3, Math.max(1, windupTicks * 0.65)) : 3;
        double charge = windupTicks > 6 ? Math.clamp(age / windupTicks, 0, 1) * .12 : 0;
        double base = .2 + charge + .06 * Math.sin(age * (.8 + (windupTicks > 6 ? .4 : 0)));
        double rise = Math.min(1, age / riseLen);
        if (!Double.isNaN(release) && now >= release) {
            double t = now - release;
            return t >= AURA_AFTER ? 0 : (float) (base * (1 - t / AURA_AFTER));
        }
        return (float) (base * rise);
    }

    private static final FxPose POSE = new FxPose();
    private static final double[] R = {1, 0, 0}, U = {0, 1, 0}, F = {0, 0, 1};

    /** School-coloured silhouettes around casters, in the additive glow pass. */
    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double now = ImpactFx.now(partial);
        var sphere = Primitives.sphere(1, 1);
        // Rank-up rings can play with no caster aura active (e.g. /fc xp add, guild-job XP), so they
        // are drawn below even when STATES is empty.
        for (var entry : STATES.entrySet()) {
            var s = entry.getValue();
            float a = aura(now, s.windup, s.release, s.move == null ? 0 : s.move.windupTicks());
            if (a <= 0) continue;
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            AABB box = e.getBoundingBox();
            Vec3 c = box.getCenter().add(e.getPosition(partial).subtract(e.position())).subtract(camera);
            SchoolFx school = MagicFx.school(s.move);
            int primary = MagicFx.tint(s.move, Math.round(now));
            canvas.paint(StyleFx.paint(e.getId()));
            POSE.origin(c.x, c.y, c.z).axes(R, U, F).scale(box.getXsize() * .78, box.getYsize() * .6, box.getZsize() * .78);
            MeshFx.glow(sphere, POSE, Materials.argb(a, primary), canvas.glow());
            POSE.scale(box.getXsize() * .95, box.getYsize() * .68, box.getZsize() * .95);
            MeshFx.glow(sphere, POSE, Materials.argb(a * .45f, school.edge), canvas.glow());
        }
        canvas.paint(null);
        renderRankFlashes(canvas, camera, now, partial, sphere);
    }

    private static void renderRankFlashes(
            FxCanvas canvas, Vec3 camera, double now, float partial, com.arcaneguilds.magic.client.fx.FxMesh sphere) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (var rf : RANK_FLASHES) {
            if (rf == null) continue;
            double age = now - rf.born;
            if (age < 0 || age >= RANK_FLASH_TICKS) continue;
            float fade = (float) Math.sin(Math.PI * Math.clamp((age + 4) / (RANK_FLASH_TICKS + 4), 0, 1));
            Entity e = mc.level.getEntity(rf.owner);
            Vec3 center = e != null
                    ? e.getPosition(partial).add(0, e.getBbHeight() * 0.55, 0)
                    : rf.fallbackAt.add(0, 1.0, 0);
            Vec3 c = center.subtract(camera);
            double rad = 1.1 + (age / RANK_FLASH_TICKS) * 1.4;
            com.arcaneguilds.magic.client.fx.Impacts.ring(c.x, c.y - 0.6, c.z, rad, 0.35, rf.color, fade * 0.85f, canvas.glow());
            com.arcaneguilds.magic.client.fx.Impacts.ring(c.x, c.y + 0.35, c.z, rad * 0.78, 0.25, 0xFFF7D7, fade * 0.7f, canvas.glow());
            if (!LedgerEffects.low()) {
                POSE.origin(c.x, c.y, c.z).axes(R, U, F).scale(rad * 0.55, 1.1, rad * 0.55);
                MeshFx.glow(sphere, POSE, Materials.argb(fade * 0.28f, rf.color), canvas.glow());
            }
        }
    }

    /**
     * Renders persistent overhead mage rank seals (and gold prestige Roman numerals) next to every
     * visible player's nameplate, plus owner-only practice dummy DPS / last-hit readout.
     */
    static void renderOverhead(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var buffers = mc.renderBuffers().bufferSource();
        long gameTime = mc.level.getGameTime();
        boolean drew = false;
        if (Minecraft.renderNames()) {
            var camEntity = mc.getCameraEntity();
            for (var player : mc.level.players()) {
                if (player == camEntity || player.isDiscrete() || player.isInvisibleTo(mc.player)) continue;
                var tr = ClientPayloads.trackedRank(player.getId());
                if (tr == null || !tr.chosen()) continue;
                if (!teamShowsName(player, mc.player)) continue;
                Vec3 head = player.getPosition(partial).add(0, player.getBbHeight() + 0.52, 0).subtract(camera);
                if (head.lengthSqr() > 4096.0) continue;
                drew = true;
                boolean popping = tr.popUntil() > gameTime;
                float pop = !popping ? 1.0f
                        : LedgerEffects.low() ? 1.4f : (float) (1.25 + 0.35 * Math.sin((gameTime + partial) * 0.35));
                float scale = 0.025f * pop;
                pose.pushPose();
                pose.translate(head.x, head.y, head.z);
                pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
                pose.scale(scale, -scale, scale);
                float nameHalf = mc.font.width(player.getDisplayName()) / 2f;
                String seal = "[" + tr.rank().letter + "]";
                int sealW = mc.font.width(seal);
                mc.font.drawInBatch8xOutline(
                        Component.literal(seal).getVisualOrderText(),
                        -nameHalf - sealW - 5,
                        0,
                        0xFF000000 | (tr.rank().color & 0xFFFFFF),
                        tr.lost() ? 0xFFD49A1A : 0xFF000000 | (Materials.INK & 0xFFFFFF),
                        pose.last().pose(),
                        buffers,
                        LightTexture.FULL_BRIGHT);
                if (tr.prestige() > 0) {
                    String roman = com.arcaneguilds.magic.progress.MageRank.prestigeRoman(tr.prestige());
                    mc.font.drawInBatch8xOutline(
                            Component.literal(roman).getVisualOrderText(),
                            nameHalf + 5,
                            0,
                            0xFF000000 | (com.arcaneguilds.magic.progress.MageRank.PRESTIGE_COLOR & 0xFFFFFF),
                            0xFF000000 | (Materials.INK & 0xFFFFFF),
                            pose.last().pose(),
                            buffers,
                            LightTexture.FULL_BRIGHT);
                }
                pose.popPose();
            }
        }
        var dps = ClientPayloads.dummyDps(gameTime);
        if (dps != null) {
            Entity dummy = mc.level.getEntity(dps.entityId());
            if (dummy != null && dummy.isAlive()) {
                Vec3 at = dummy.getPosition(partial).add(0, dummy.getBbHeight() + 0.92, 0).subtract(camera);
                if (at.lengthSqr() <= 4096.0) {
                    drew = true;
                    String text = Component.translatable("callout.arcaneguilds.dummy_dps",
                            com.arcaneguilds.magic.Power.shown(dps.dps()),
                            formatDamage(dps.lastHit())).getString();
                    var vo = Component.literal(text).getVisualOrderText();
                    float s = 0.028f;
                    pose.pushPose();
                    pose.translate(at.x, at.y, at.z);
                    pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
                    pose.scale(s, -s, s);
                    mc.font.drawInBatch8xOutline(vo, -mc.font.width(vo) / 2f, 0,
                            0xFFFFD447, 0xFF000000 | (Materials.INK & 0xFFFFFF),
                            pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
                    pose.popPose();
                }
            }
        }
        if (drew) buffers.endBatch();
    }

    private static boolean teamShowsName(net.minecraft.world.entity.player.Player target,
                                         net.minecraft.world.entity.player.Player viewer) {
        var team = target.getTeam();
        if (team == null) return true;
        var viewerTeam = viewer.getTeam();
        return switch (team.getNameTagVisibility()) {
            case NEVER -> false;
            case HIDE_FOR_OTHER_TEAMS -> viewerTeam != null && team.isAlliedTo(viewerTeam);
            case HIDE_FOR_OWN_TEAM -> viewerTeam == null || !team.isAlliedTo(viewerTeam);
            case ALWAYS -> true;
        };
    }

    /**
     * Move names above other casters, clash callouts and floating damage numbers, ink-outlined
     * in the school colour (gold on monster-bonus hits), popping in then fading via {@link LabelStack}.
     */
    static void renderCallouts(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double now = ImpactFx.now(partial);
        var cam = mc.gameRenderer.getMainCamera();
        org.joml.Vector3f look = cam.getLookVector(), up = cam.getUpVector(), left = cam.getLeftVector();
        double line = (mc.font.lineHeight + 2) * CALLOUT_BASE;
        int n = 0;
        for (var entry : CALLOUTS.entrySet()) {
            if (n == SHOWN.length) break;
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            var c = entry.getValue();
            double t = now - c.born;
            float a = calloutAlpha(t);
            if (a <= 0) continue;
            Vec3 p = e.getPosition(partial).add(0, e.getBbHeight() + .95, 0).subtract(camera);
            n = addLabel(n, p, look, displayName(c.move), MagicFx.tint(c.move, Math.round(now)), a,
                    (float) (CALLOUT_BASE * calloutScale(t)));
        }
        for (var wc : WIN_CALLOUTS) {
            if (wc == null || n == SHOWN.length) continue;
            double t = now - wc.born;
            float a = calloutAlpha(t);
            if (a <= 0) continue;
            Vec3 p = wc.at.subtract(camera);
            int rgb = wc.move != null ? MagicFx.tint(wc.move, Math.round(now))
                    : (wc.rgb != 0 ? wc.rgb : 0xFFE382);
            n = addLabel(n, p, look, wc.label, rgb, a, (float) (CALLOUT_BASE * 1.1 * calloutScale(t)));
        }
        int numCap = LedgerEffects.low() ? 12 : NUMBERS.length;
        for (int idx = 0; idx < numCap && n < SHOWN.length; idx++) {
            var dn = NUMBERS[idx];
            if (dn == null) continue;
            double t = now - dn.born;
            float a = damageAlpha(t);
            if (a <= 0) continue;
            Vec3 p = dn.at.add(dn.dx, 0.45 + t * 0.045, dn.dz).subtract(camera);
            int rgb = dn.bonus ? 0xFFD447 : (dn.move != null ? MagicFx.tint(dn.move, Math.round(now)) : 0xF5E6C8);
            float distBoost = (float) Math.clamp(p.length() / 10.0, 1.0, 2.2);
            float mul = (dn.bonus ? 1.4f : 1.05f) * distBoost;
            n = addLabel(n, p, look, Component.literal(formatDamage(dn.amount)), rgb, a,
                    (float) (CALLOUT_BASE * mul * calloutScale(t)));
        }
        if (n == 0) return;
        for (int i = 0; i < n; i++) {
            Vec3 p = AT[i];
            double d = DEPTH[i];
            LX[i] = -(p.x * left.x() + p.y * left.y() + p.z * left.z()) / d;
            LY[i] = (p.x * up.x() + p.y * up.y() + p.z * up.z()) / d;
            LW[i] = (mc.font.width(SHOWN[i].text) + 12) * SHOWN[i].scale / 2 / d;
            LH[i] = (mc.font.lineHeight + 2) * SHOWN[i].scale / d;
        }
        // Step 2.5: step labels around the side HUD box (drawn last frame) so it never hides them. Moved
        // before stacking, so labels pushed beside the box still stack instead of printing over each other.
        double[] hud = ClientEvents.hudShown
                ? HudDodge.guiToNdc(ClientEvents.hudX0, ClientEvents.hudY0, ClientEvents.hudX1, ClientEvents.hudY1,
                        ClientEvents.hudGuiW, ClientEvents.hudGuiH)
                : null;
        var proj = com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix();
        for (int i = 0; i < n; i++) {
            SHIFT[i] = hud == null ? 0 : HudDodge.shift(LX[i], LW[i], LY[i] + LH[i] * .25, LH[i] * 1.25,
                    proj.m00(), proj.m11(), hud[0], hud[1], hud[2], hud[3]);
            LX[i] += SHIFT[i];
        }
        LabelStack.place(LX, LY, LW, LH, n, STEPS);
        var buffers = mc.renderBuffers().bufferSource();
        for (int i = 0; i < n; i++) {
            var c = SHOWN[i];
            double lift = LabelStack.bottom(0, line, STEPS[i]);
            if (hud != null) {
                // A label lifted by the stack into the box moves right too.
                double top = LY[i] + (lift + LH[i] * DEPTH[i] * .25) / DEPTH[i];
                SHIFT[i] += HudDodge.shift(LX[i], LW[i], top, LH[i] * 1.25, proj.m00(), proj.m11(),
                        hud[0], hud[1], hud[2], hud[3]);
            }
            double dx = SHIFT[i] * DEPTH[i];
            Vec3 p = AT[i].add(up.x() * lift - left.x() * dx, up.y() * lift - left.y() * dx,
                    up.z() * lift - left.z() * dx);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(c.scale, -c.scale, c.scale);
            var text = c.text.getVisualOrderText();
            int a = Math.max(5, (int) (c.alpha * 255)) << 24;
            mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, 0, a | (c.rgb & 0xFFFFFF),
                    a | (Materials.INK & 0xFFFFFF), pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
            SHOWN[i] = null;
            AT[i] = null;
        }
        buffers.endBatch();
    }

    private static int addLabel(int n, Vec3 p, org.joml.Vector3f look, Component text, int rgb, float alpha, float scale) {
        double depth = p.x * look.x() + p.y * look.y() + p.z * look.z();
        if (p.length() > CALLOUT_RANGE || depth < .1) return n;
        int i = n++;
        while (i > 0 && DEPTH[i - 1] > depth) {
            SHOWN[i] = SHOWN[i - 1];
            AT[i] = AT[i - 1];
            DEPTH[i] = DEPTH[i - 1];
            i--;
        }
        SHOWN[i] = new LabelEntry(text, p, rgb, alpha, scale);
        AT[i] = p;
        DEPTH[i] = depth;
        return n;
    }

    /** Step 2.8: damage as players read it (x display_scale, so 12.5 reads "125"). */
    static String formatDamage(float amount) {
        return com.arcaneguilds.magic.Power.shown(amount);
    }

    // Step 2.18 (Evan: the HUD must not take up the screen): move-name callouts a quarter smaller.
    private static final double CALLOUT_BASE = .022;
    private static final LabelEntry[] SHOWN = new LabelEntry[64];
    private static final Vec3[] AT = new Vec3[64];
    private static final double[] DEPTH = new double[64], LX = new double[64], LY = new double[64],
            LW = new double[64], LH = new double[64], SHIFT = new double[64];
    private static final int[] STEPS = new int[64];

    /** Pops in with a small overshoot over 4 ticks. */
    static double calloutScale(double t) {
        double u = Math.clamp(t / 4, 0, 1) - 1;
        return 1 + 2.2 * u * u * u + 1.2 * u * u;
    }

    static float calloutAlpha(double t) {
        if (t < 0 || t >= CALLOUT_TICKS) return 0;
        return t < CALLOUT_TICKS - 8 ? 1 : (float) ((CALLOUT_TICKS - t) / 8);
    }

    static float damageAlpha(double t) {
        if (t < 0 || t >= DAMAGE_TICKS) return 0;
        return t < DAMAGE_TICKS - 6 ? 1 : (float) ((DAMAGE_TICKS - t) / 6);
    }
}
