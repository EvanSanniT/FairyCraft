package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.ItemKits;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Release playtest, live (Evan, Dec 18: "show me the automated play test"): on the bench's
 * integrated server the bench player really casts every spell of one school at three husks, seen
 * from behind in third person with the HUD on. CI records the screen; {@code live/cues.tsv} says
 * which spell was cast when and how much damage it did, so the recording can be cut into clips.
 * Bench only ({@code FC_LIVE=1}); never in a normal game.
 */
final class LivePlaytest {
    private static final int LEAD = 12, WATCH = 46;
    private static final double TARGET_HP = 5000;

    private static List<MoveDef> moves = List.of();
    private static int index = -1, t;
    private static String school;
    private static final List<LivingEntity> targets = new ArrayList<>();
    private static double hpStart;
    private static float manaStart;
    private static Path cues;
    private static Vec3 origin;
    private static volatile int cameraId = -1;
    private static net.minecraft.world.entity.Entity camera;

    private LivePlaytest() {}

    static boolean running() {
        return index >= 0;
    }

    static void start(String schoolId, Path out) {
        var mc = Minecraft.getInstance();
        school = schoolId;
        origin = LookBench.origin();
        moves = MagicKits.active().moves().values().stream()
                .filter(m -> m.school().equals(schoolId))
                .sorted(java.util.Comparator.comparing(MoveDef::id)).toList();
        cues = out.resolve("cues.tsv");
        mc.options.hideGui = false;
        mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
        index = moves.isEmpty() ? -1 : 0;
        t = 0;
        onServer(sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.setNoGravity(false);
            sp.setInvulnerable(true);
            var d = Casting.state(sp);
            d.setProgress(100, Long.MAX_VALUE, 5);
            var s = School.find(schoolId);
            if (s != null) d.rebind(s);
            d.regen(d.maxMana());
            ModNetwork.claim(sp);
            ModNetwork.sync(sp);
            targets.forEach(e -> e.discard());
            targets.clear();
            if (camera != null) camera.discard();
            // A hidden stand three-quarters behind the mage is the camera, so the mage, the targets and the
            // whole spell stay in frame (the bench player keeps casting; only the view moves).
            var stand = EntityType.ARMOR_STAND.create(sp.serverLevel());
            if (stand != null) {
                Vec3 at = origin.add(4.0, 1.1, -2.6);
                Vec3 look = origin.add(0.2, 0.9, 4.6).subtract(at.add(0, stand.getEyeHeight(), 0));
                float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
                stand.setInvisible(true);
                stand.setNoGravity(true);
                stand.setInvulnerable(true);
                stand.moveTo(at.x, at.y, at.z, yaw, pitch);
                stand.setYHeadRot(yaw);
                sp.serverLevel().addFreshEntity(stand);
                camera = stand;
                cameraId = stand.getId();
            }
            double[][] spots = {{-2.2, 7}, {0, 9.5}, {2.2, 7}, {1.6, 2.8}};
            for (double[] spot : spots) {
                var husk = EntityType.HUSK.create(sp.serverLevel());
                if (husk == null) continue;
                husk.setNoAi(true);
                husk.setPersistenceRequired();
                husk.setSilent(true);
                husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TARGET_HP);
                husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                husk.moveTo(origin.x + spot[0], origin.y, origin.z + spot[1], 180, 0);
                husk.setCustomNameVisible(true);
                sp.serverLevel().addFreshEntity(husk);
                targets.add(husk);
            }
        });
    }

    static void tick(Minecraft mc) {
        if (index < 0) return;
        mc.getToasts().clear();
        if (cameraId >= 0 && mc.level != null) {
            var cam = mc.level.getEntity(cameraId);
            if (cam != null && mc.getCameraEntity() != cam) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.setCameraEntity(cam);
                // The bench player's held focus would float in front of the side camera.
                mc.gameRenderer.setRenderHand(false);
            }
        }
        var m = moves.get(index);
        int windup = Math.max(0, m.windupTicks());
        int castAt = LEAD, releaseAt = m.charge() ? LEAD + IceGuard.CHARGE_TICKS + 1 : -1;
        int end = LEAD + windup + WATCH + (m.charge() ? IceGuard.CHARGE_TICKS : 0);
        if (t == 0) {
            onServer(sp -> {
                Casting.clear(sp);
                PowerUps.stop(sp, false);
                sp.setHealth(sp.getMaxHealth());
                sp.teleportTo(origin.x, origin.y, origin.z);
                var d = Casting.state(sp);
                if (ItemKits.isItemSpell(m)) {
                    var owner = ItemKits.owner(MagicKits.active(), m);
                    if (owner != null) {
                        d.setCollection(new MagicData.Collection(java.util.Map.of(), List.of(owner.id())));
                        if (!owner.id().equals(Casting.drawnItem(sp))) Casting.input(sp, "item");
                    }
                }
                equipFocus(sp, m);
                d.regen(d.maxMana());
                for (var e : targets) {
                    e.setHealth((float) TARGET_HP);
                    e.removeAllEffects();
                    e.clearFire();
                    e.setDeltaMovement(Vec3.ZERO);
                }
                for (int i = 0; i < targets.size(); i++) {
                    double[][] spots = {{-2.2, 7}, {0, 9.5}, {2.2, 7}, {1.6, 2.8}};
                    targets.get(i).teleportTo(origin.x + spots[i][0], origin.y, origin.z + spots[i][1]);
                }
                hpStart = targets.stream().mapToDouble(LivingEntity::getHealth).sum();
                manaStart = d.mana();
                ModNetwork.sync(sp);
            });
            cue("start", m, 0, 0);
        }
        onServer(sp -> {
            for (var e : targets)
                e.setCustomName(Component.literal(String.format(Locale.ROOT, "%.0f / %.0f HP", e.getHealth(), TARGET_HP)));
        });
        if (t == castAt) onServer(sp -> {
            boolean shortReach = (m.shape() == com.arcaneguilds.magic.kit.MoveShape.STRIKE
                    || m.shape() == com.arcaneguilds.magic.kit.MoveShape.CONE) && m.range() < 7;
            var mid = targets.size() > 3 ? targets.get(shortReach ? 3 : 1) : null;
            if (mid != null) sp.lookAt(EntityAnchorArgument.Anchor.EYES, mid.getBoundingBox().getCenter());
            var d = Casting.state(sp);
            if (m.equals(Casting.slotDef(sp, d, 1))) Casting.input(sp, "start1");
            else if (m.equals(Casting.slotDef(sp, d, 2))) Casting.input(sp, "start2");
            else Casting.castPoolForTest(sp, m);
        });
        if (t == releaseAt) onServer(sp -> Casting.input(sp, "release"));
        if (t >= end) {
            onServer(sp -> {
                double dealt = hpStart - targets.stream().mapToDouble(e -> e.isAlive() ? e.getHealth() : 0).sum();
                cue("end", m, dealt, 0);
            });
            t = 0;
            if (++index >= moves.size()) {
                index = -1;
                onServer(sp -> {
                    Casting.clear(sp);
                    PowerUps.stop(sp, false);
                    targets.forEach(e -> e.discard());
                    targets.clear();
                });
                mc.setCameraEntity(mc.player);
                mc.gameRenderer.setRenderHand(true);
                cameraId = -1;
                onServer(sp -> {
                    if (camera != null) camera.discard();
                    camera = null;
                });
            }
            return;
        }
        t++;
    }

    private static void equipFocus(ServerPlayer p, MoveDef m) {
        if (m.focusPaths().isEmpty() || m.inventoryFocus()) return;
        var item = ModRegistry.FOCI.get(m.focusPaths().getFirst());
        if (item == null) return;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item.get())) {
                var old = inv.getItem(inv.selected);
                inv.setItem(inv.selected, inv.getItem(i));
                inv.setItem(i, old);
                return;
            }
        }
    }

    private static void cue(String event, MoveDef m, double dealt, float mana) {
        String line = String.join("\t", Long.toString(System.currentTimeMillis()), event,
                school.substring(school.indexOf(':') + 1), m.id().substring(m.id().indexOf(':') + 1),
                m.title() == null ? "" : m.title(), String.format(Locale.ROOT, "%.1f", dealt),
                String.format(Locale.ROOT, "%.1f", mana)) + "\n";
        try {
            Files.createDirectories(cues.getParent());
            Files.writeString(cues, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (java.io.IOException ignored) {
        }
    }

    private static void onServer(java.util.function.Consumer<ServerPlayer> action) {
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
                com.mojang.logging.LogUtils.getLogger().warn("[FairyCraft live] {} failed", school, e);
            }
        });
    }
}
