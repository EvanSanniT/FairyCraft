package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.LostTeacher;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TeacherSpawns;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lost Magic tour (Evan, Dec 18: "show me how to obtain lost magic", for every Lost Magic school): on the bench's
 * integrated server the bench player walks one way of earning a Lost Magic on camera: meets the teacher (or finds
 * the tome or lacrima), does each trial step through the real trial code, takes the offer on the real K-menu card,
 * watches the teacher leave and casts the new magic's first spell. Long steps (20 training days, 30 kills, a
 * minute in fire) are shown briefly and then counted on through the same code. Each beat writes a cue so the
 * recording can be cut and captioned. Bench only ({@code FC_LOST=1}).
 */
final class LostTour {
    record Plan(String source, int route, String mode, String element, School student) {
        String key() {
            String base = source.substring(source.indexOf(':') + 1);
            return switch (mode) {
                case "lacrima" -> base + "__lacrima";
                case "tome" -> base;
                default -> base + "__" + new ArrayList<>(LostSources.get(source).routes().keySet()).get(route - 1);
            };
        }
    }

    private record Beat(String id, String caption, int ticks, Consumer<ServerPlayer> start, Consumer<ServerPlayer> each) {}

    private static final List<Beat> beats = new ArrayList<>();
    private static int beat = -1, t;
    private static Plan plan;
    private static Path cues;
    private static Vec3 origin;
    private static volatile int cameraId = -1;
    private static Entity camera;
    private static LostTeacher teacher;
    private static final List<LivingEntity> props = new ArrayList<>();
    private static volatile boolean beatDone;
    private static long releaseAt = -1;

    private LostTour() {}

    /** Every way to earn every Lost Magic, in a fixed order. */
    static List<Plan> plans() {
        var out = new ArrayList<Plan>();
        for (var s : LostSources.all().values().stream().sorted(java.util.Comparator.comparing(LostSources.Source::id)).toList()) {
            if (s.kind().equals("tome")) {
                out.add(new Plan(s.id(), 1, "tome", null, School.EARTH));
                continue;
            }
            for (int r = 1; r <= s.routes().size(); r++) {
                School student = School.WATER;
                if (r == 1 && !s.affinity().isEmpty() && School.find(s.affinity().getFirst()) != null)
                    student = School.find(s.affinity().getFirst());
                if (s.kind().equals("mirror")) student = School.ICE_MAKE;
                out.add(new Plan(s.id(), r, "teacher", null, student));
            }
            if (s.kind().equals("dragon")) {
                String el = s.key().replace("_dragon", "");
                out.add(new Plan(s.id(), 0, "lacrima", el, School.WIND));
            }
        }
        return out;
    }

    static boolean running() {
        return beat >= 0;
    }

    static void start(Plan p, Path out) {
        var mc = Minecraft.getInstance();
        plan = p;
        origin = LookBench.origin();
        cues = out.resolve("cues.tsv");
        mc.options.hideGui = false;
        mc.options.chatVisibility().set(ChatVisiblity.FULL);
        beats.clear();
        build();
        beat = 0;
        t = 0;
        onServer(sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.setNoGravity(false);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            sp.removeAllEffects();
            sp.clearFire();
            for (String tag : List.copyOf(sp.getTags())) if (tag.startsWith(LostSources.FLAG)) sp.removeTag(tag);
            var d = Casting.state(sp);
            d.rebind(p.student());
            d.setProgress(40, 0, 0);
            d.setLost(MagicData.Lost.EMPTY);
            d.revision++;
            d.regen(d.maxMana());
            ModNetwork.claim(sp);
            ModNetwork.sync(sp);
            sp.teleportTo(origin.x, origin.y, origin.z);
            sp.setYRot(0);
            sp.setYHeadRot(0);
            var level = sp.serverLevel();
            level.setWeatherParameters(6000, 0, false, false);
            level.setDayTime(6000);
            props.forEach(Entity::discard);
            props.clear();
            if (teacher != null) teacher.discard();
            teacher = null;
            if (camera != null) camera.discard();
            var src = LostSources.get(p.source());
            boolean big = src.kind().equals("dragon") && !p.mode().equals("lacrima");
            var stand = EntityType.ARMOR_STAND.create(level);
            if (stand != null) {
                Vec3 at = origin.add(big ? 9.5 : 6.0, big ? 3.6 : 2.2, big ? -4.5 : -2.6);
                Vec3 look = origin.add(0, big ? 2.4 : 1.3, big ? 4.5 : 3.6).subtract(at.add(0, stand.getEyeHeight(), 0));
                float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
                stand.setInvisible(true);
                stand.setNoGravity(true);
                stand.setInvulnerable(true);
                stand.moveTo(at.x, at.y, at.z, yaw, pitch);
                stand.setYHeadRot(yaw);
                level.addFreshEntity(stand);
                camera = stand;
                cameraId = stand.getId();
            }
            if (p.mode().equals("teacher")) {
                teacher = TeacherSpawns.spawn(level, BlockPos.containing(origin.add(0, 0, big ? 8 : 6)), src);
                if (teacher != null) sp.lookAt(EntityAnchorArgument.Anchor.EYES, teacher.getBoundingBox().getCenter());
            }
        });
    }

    private static String where(LostSources.Source s) {
        if (plan.mode().equals("lacrima")) return "Dragon Lacrima: Ancient City chests (0.2% per chest), right-click it";
        if (plan.mode().equals("tome")) return "Lost Tome: Stronghold libraries and Ancient City chests (0.5% per chest)";
        var sp = s.spawn();
        String place = sp == null ? "" : sp.where().equals("peak") ? "on a mountain peak above y " + sp.minY()
                : "in a deep cave below y " + sp.maxY();
        String lock = s.locked() == null ? "" : " (only after Tartaros)";
        return "Find the " + s.kind().replace("mirror", "Mirror Demon").replace("shrine", "shrine keeper")
                .replace("dragon", "dragon") + " " + place + lock + ", then right-click it";
    }

    private static String pathLabel(LostSources.Source s) {
        return switch (plan.mode()) {
            case "lacrima" -> "2nd generation (Dragon Lacrima)";
            case "tome" -> "Lost Tome";
            default -> switch (new ArrayList<>(s.routes().keySet()).get(plan.route() - 1)) {
                case "first_gen" -> "1st generation (train with the dragon)";
                case "third_gen" -> "3rd generation (sneak + right-click: quests, lacrima, duel)";
                case "shrine" -> "God Slayer shrine trial";
                case "mirror" -> "Mirror Demon duel";
                default -> "trial";
            };
        };
    }

    static String title() {
        var s = LostSources.get(plan.source());
        return s.school().title().getString() + "  -  " + pathLabel(s);
    }

    private static void build() {
        var s = LostSources.get(plan.source());
        beats.add(new Beat("intro", where(s), 70, sp -> {}, sp -> lookAtTeacher(sp)));
        switch (plan.mode()) {
            case "lacrima" -> beats.add(new Beat("lacrima", "Right-click the Dragon Lacrima: the offer appears at once", 60, sp -> {
                var stack = new ItemStack(ModRegistry.LOST_ITEMS.get("dragon_lacrima_" + plan.element()).get());
                sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                stack.use(sp.serverLevel(), sp, InteractionHand.MAIN_HAND);
            }, sp -> {}));
            case "tome" -> {
                String key = s.key().replace("_tome", "");
                beats.add(new Beat("tome", "Right-click the Lost Tome to start its trial", 60, sp -> {
                    var stack = new ItemStack(ModRegistry.LOST_ITEMS.get("lost_tome_" + key).get());
                    sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    stack.use(sp.serverLevel(), sp, InteractionHand.MAIN_HAND);
                }, sp -> {}));
                addSteps(s, s.routes().values().iterator().next().steps().subList(1, s.routes().values().iterator().next().steps().size()));
            }
            default -> {
                var route = new ArrayList<>(s.routes().values()).get(plan.route() - 1);
                if (s.locked() != null) {
                    beats.add(new Beat("locked", "Before the story reaches Tartaros it ignores you", 60,
                            sp -> LostSources.talk(sp, teacher), sp -> lookAtTeacher(sp)));
                    beats.add(new Beat("tartaros", "Reaching Tartaros (Phase 4 story; for now an op runs /fc lost tartaros)", 50,
                            sp -> LostSources.setFlag(sp, s.locked()), sp -> {}));
                }
                boolean sneak = plan.route() == 2;
                boolean firstIsDuel = route.steps().getFirst().type().endsWith("duel");
                if (!firstIsDuel) {
                    beats.add(new Beat("talk", sneak ? "Sneak + right-click on your first visit picks its quests" : "Right-click it to start",
                            60, sp -> {
                        sp.setShiftKeyDown(sneak);
                        LostSources.talk(sp, teacher);
                        sp.setShiftKeyDown(false);
                    }, sp -> lookAtTeacher(sp)));
                    // The first talk already did the first training session or item hand-over.
                }
                addSteps(s, route.steps());
            }
        }
        beats.add(new Beat("offer", "The offer card in the K menu: Switch, then Confirm (or Decline)", 110, sp -> {}, sp -> {}));
        beats.add(new Beat("accepted", "Accepted: your magic changes" + (plan.mode().equals("teacher") ? " and the teacher leaves" : ""),
                70, sp -> {}, sp -> {}));
        beats.add(new Beat("spell", "Your first new spell", 70, sp -> {
            var husk = EntityType.HUSK.create(sp.serverLevel());
            if (husk != null) {
                husk.setNoAi(true);
                husk.setSilent(true);
                husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                husk.setHealth(500);
                husk.moveTo(origin.x + 0.5, origin.y, origin.z + 4.5, 180, 0);
                sp.serverLevel().addFreshEntity(husk);
                props.add(husk);
                sp.lookAt(EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
            }
            var d = Casting.state(sp);
            d.regen(d.maxMana());
            MoveDef m = Casting.slotDef(sp, d, 1);
            if (m != null) {
                Casting.input(sp, "start1");
                releaseAt = m.charge() ? sp.serverLevel().getGameTime() + IceGuard.CHARGE_TICKS + 1 : -1;
            }
        }, sp -> {
            if (releaseAt >= 0 && sp.serverLevel().getGameTime() >= releaseAt) {
                Casting.input(sp, "release");
                releaseAt = -1;
            }
        }));
    }

    private static void addSteps(LostSources.Source s, List<LostSources.Step> steps) {
        for (var step : steps) {
            switch (step.type()) {
                case "train" -> beats.add(new Beat("train", "Train: one session per in-game day, " + step.count()
                        + " days (" + step.affinityCount() + " if your magic matches its element)", 90, sp -> {}, sp -> {
                    if (beatTick() % 22 == 0 && beatTick() < 70) {
                        LostSources.skipCooldowns = true;
                        LostSources.talk(sp, teacher);
                        LostSources.skipCooldowns = false;
                    }
                    if (beatTick() == 80) {
                        // The other training days, through the same code.
                        LostSources.skipCooldowns = true;
                        for (int k = 0; k < 40 && !Casting.state(sp).lost().pending(sp.serverLevel().getGameTime()); k++)
                            LostSources.talk(sp, teacher);
                        LostSources.skipCooldowns = false;
                    }
                    lookAtTeacher(sp);
                }));
                case "kill_tag" -> {
                    String what = step.tag().substring(step.tag().indexOf(':') + 1).replace('_', ' ');
                    beats.add(new Beat("hunt", "Hunt " + step.count() + " " + what + " (5 shown, the rest counted on)", 100,
                            sp -> spawnPrey(sp, step.tag()), sp -> huntTick(sp, step)));
                }
                case "bring_item" -> {
                    var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(step.item()));
                    beats.add(new Beat("bring", "Bring " + step.count() + " " + new ItemStack(item).getHoverName().getString(), 60, sp -> {
                        sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, step.count()));
                    }, sp -> {
                        if (beatTick() == 25) LostSources.talk(sp, teacher);
                        lookAtTeacher(sp);
                    }));
                }
                case "survive_element" -> beats.add(new Beat("survive", surviveCaption(step), 90,
                        sp -> surviveStart(sp, step.element()), sp -> {
                    surviveTick(sp, step.element());
                    if (beatTick() == 80) {
                        LostSources.addSurvive(sp, s.id(), step.count());
                        surviveEnd(sp, step.element());
                    }
                }));
                case "receive_lacrima" -> beats.add(new Beat("lacrima", "Talk again: it gives you its lacrima", 60,
                        sp -> LostSources.talk(sp, teacher), sp -> lookAtTeacher(sp)));
                case "duel", "mirror_duel" -> beats.add(new Beat("duel", step.type().equals("mirror_duel")
                        ? "1v1 against yourself one rank stronger, then its Ice Devil Slayer form"
                        : "Win the 1v1 duel (nobody else can interfere)", 420, sp -> {
                    sp.teleportTo(origin.x, origin.y, origin.z);
                    LostSources.talk(sp, teacher);
                }, LostTour::duelTick));
                default -> {}
            }
        }
    }

    private static String surviveCaption(LostSources.Step step) {
        return switch (step.element()) {
            case "fire" -> "Stand in fire for " + step.count() + " s";
            case "sky" -> "Stand under the open sky above y 180 for " + step.count() + " s";
            case "lightning" -> "Stand under the open sky in a thunderstorm for " + step.count() + " s";
            case "dark" -> "Stand in near-total darkness for " + step.count() + " s";
            case "poison" -> "Endure poison for " + step.count() + " s";
            default -> "Endure " + step.element() + " for " + step.count() + " s";
        } + " (shown briefly)";
    }

    private static int beatTick() {
        return t;
    }

    private static void lookAtTeacher(ServerPlayer sp) {
        if (teacher != null && !teacher.isRemoved()) sp.lookAt(EntityAnchorArgument.Anchor.EYES, teacher.getBoundingBox().getCenter());
    }

    private static EntityType<?> mobFor(String tag) {
        var key = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(tag));
        var preferred = switch (tag) {
            case "minecraft:skeletons" -> EntityType.SKELETON;
            case "minecraft:zombies", "minecraft:undead" -> EntityType.ZOMBIE;
            case "minecraft:raiders" -> EntityType.PILLAGER;
            case "minecraft:arthropod" -> EntityType.SPIDER;
            case "minecraft:illager" -> EntityType.VINDICATOR;
            default -> null;
        };
        if (preferred != null && preferred.is(key)) return preferred;
        for (var type : BuiltInRegistries.ENTITY_TYPE) if (type.is(key)) return type;
        return EntityType.ZOMBIE;
    }

    private static void spawnPrey(ServerPlayer sp, String tag) {
        var type = mobFor(tag);
        for (int i = 0; i < 5; i++) {
            var e = type.create(sp.serverLevel());
            if (!(e instanceof LivingEntity mob)) continue;
            if (mob instanceof Mob m) {
                m.setNoAi(true);
                m.setPersistenceRequired();
            }
            mob.setSilent(true);
            mob.moveTo(origin.x - 3 + i * 1.5, origin.y, origin.z + 4, 180, 0);
            sp.serverLevel().addFreshEntity(mob);
            props.add(mob);
        }
    }

    private static void huntTick(ServerPlayer sp, LostSources.Step step) {
        int i = beatTick() / 14;
        var alive = props.stream().filter(e -> e.isAlive() && !(e.getType() == EntityType.HUSK)).toList();
        if (!alive.isEmpty()) sp.lookAt(EntityAnchorArgument.Anchor.EYES, alive.getFirst().getBoundingBox().getCenter());
        if (beatTick() % 14 == 4 && i < 5 && !alive.isEmpty()) {
            var d = Casting.state(sp);
            d.regen(d.maxMana());
            var m = Casting.slotDef(sp, d, 1);
            if (m != null && !m.charge()) Casting.input(sp, "start1");
        }
        if (beatTick() % 14 == 12 && !alive.isEmpty()) alive.getFirst().hurt(sp.damageSources().playerAttack(sp), 100_000f);
        if (beatTick() == 90) {
            var type = mobFor(step.tag());
            for (int k = 0; k < step.count(); k++) {
                var e = type.create(sp.serverLevel());
                if (e instanceof LivingEntity le) LostSources.onKill(sp, le);
            }
        }
    }

    private static void surviveStart(ServerPlayer sp, String element) {
        var level = sp.serverLevel();
        switch (element) {
            case "fire" -> {
                sp.setInvulnerable(false);
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
            }
            case "poison" -> {
                sp.setInvulnerable(false);
                sp.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2, false, false));
            }
            case "lightning" -> level.setWeatherParameters(0, 2000, true, true);
            case "dark" -> level.setDayTime(18000);
            case "sky" -> {
                sp.setNoGravity(true);
                sp.teleportTo(origin.x, 200, origin.z);
                if (camera != null) camera.teleportTo(camera.getX(), camera.getY() + 200 - origin.y, camera.getZ());
            }
            default -> {}
        }
    }

    private static void surviveTick(ServerPlayer sp, String element) {
        if (element.equals("fire")) sp.setRemainingFireTicks(40);
        if (element.equals("sky")) sp.setDeltaMovement(Vec3.ZERO);
    }

    private static void surviveEnd(ServerPlayer sp, String element) {
        var level = sp.serverLevel();
        sp.setInvulnerable(true);
        sp.clearFire();
        sp.removeAllEffects();
        sp.setHealth(sp.getMaxHealth());
        level.setWeatherParameters(6000, 0, false, false);
        level.setDayTime(6000);
        if (element.equals("sky")) {
            sp.setNoGravity(false);
            sp.teleportTo(origin.x, origin.y, origin.z);
            if (camera != null) camera.teleportTo(camera.getX(), camera.getY() - (200 - origin.y), camera.getZ());
        }
    }

    /** The student fights with its own spells; after 18 s a duel still going is finished off, so clips stay short. */
    private static void duelTick(ServerPlayer sp) {
        if (teacher == null || teacher.isRemoved()) return;
        if (!teacher.duelling()) {
            if (beatTick() > 40) beatDone = true;
            return;
        }
        lookAtTeacher(sp);
        var d = Casting.state(sp);
        long now = sp.serverLevel().getGameTime();
        if (releaseAt >= 0) {
            if (now >= releaseAt) {
                Casting.input(sp, "release");
                releaseAt = -1;
            }
        } else {
            for (int slot = 1; slot <= 4; slot++) {
                MoveDef m = Casting.slotDef(sp, d, slot);
                if (m == null || m.shape().defensive() || !d.canCast(m, now)) continue;
                d.regen(m.cost());
                Casting.input(sp, "start" + slot);
                if (m.charge()) releaseAt = now + IceGuard.CHARGE_TICKS + 1;
                break;
            }
        }
        if (beatTick() >= 360 && beatTick() % 10 == 0) {
            teacher.invulnerableTime = 0;
            teacher.hurt(sp.damageSources().playerAttack(sp), teacher.getMaxHealth() * 0.6f);
        }
    }

    static void tick(Minecraft mc) {
        if (beat < 0) return;
        mc.getToasts().clear();
        if (cameraId >= 0 && mc.level != null) {
            var cam = mc.level.getEntity(cameraId);
            if (cam != null && mc.getCameraEntity() != cam) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.setCameraEntity(cam);
                mc.gameRenderer.setRenderHand(false);
            }
        }
        var b = beats.get(beat);
        if (t == 0) {
            beatDone = false;
            cue("start", b);
            onServer(b.start());
            if (b.id().equals("offer")) mc.setScreen(new PlayerMenuScreen());
        }
        if (b.id().equals("offer")) {
            String offer = ClientPayloads.state == null ? "" : ClientPayloads.state.getString("lost_offer");
            if (offer.isEmpty()) offer = null;
            if (t == 40 && offer != null) ClientPayloads.intent("lost_review", offer);
            if (t == 80 && offer != null) ClientPayloads.intent("lost_accept", offer);
        }
        if (b.id().equals("accepted") && t == 0 && mc.screen instanceof PlayerMenuScreen) mc.setScreen(null);
        onServer(b.each());
        t++;
        if (t >= b.ticks() || (beatDone && t > 20)) {
            cue("end", b);
            t = 0;
            if (++beat >= beats.size()) {
                beat = -1;
                onServer(sp -> {
                    Casting.clear(sp);
                    props.forEach(Entity::discard);
                    props.clear();
                    if (teacher != null) teacher.discard();
                    teacher = null;
                    if (camera != null) camera.discard();
                    camera = null;
                });
                if (mc.screen instanceof PlayerMenuScreen) mc.setScreen(null);
                mc.setCameraEntity(mc.player);
                mc.gameRenderer.setRenderHand(true);
                cameraId = -1;
            }
        }
    }

    private static void cue(String event, Beat b) {
        String line = String.join("\t", Long.toString(System.currentTimeMillis()), event, plan.key(), b.id(),
                b.caption().replace('\t', ' '), title().replace('\t', ' ')) + "\n";
        try {
            Files.createDirectories(cues.getParent());
            Files.writeString(cues, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (java.io.IOException ignored) {
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            try {
                action.accept(sp);
            } catch (Throwable e) {
                com.mojang.logging.LogUtils.getLogger().warn("[FairyCraft lost tour] {} failed", plan, e);
            }
        });
    }
}
