package com.arcaneguilds.world.edolas;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * E1.6: the Gate questline. The Masked Wanderer, near the Fairy Tail hall, says pieces of another world are
 * leaking in. Three stray rifts in the Overworld are each guarded by a Rift Guardian that drops an Anima
 * Fragment for its rift. Carrying all three through the Anima Gate unlocks it for good
 * ({@link AnimaGate#UNLOCKED} in player data). Staff place the Wanderer and the rifts with {@code /edolas}.
 */
public final class GateQuest {
    public static final int RIFTS = 3;
    public static final String WANDERER = "arcaneguilds.masked_wanderer", GUARDIAN = "arcaneguilds.rift_guardian",
            STARTED = "arcaneguilds.edolas_quest", RIFT_KEY = "rift";
    public static final double GUARDIAN_HEALTH = 60, SPAWN_RANGE = 16;

    private GateQuest() {}

    // ---- Fragments ----

    public static ItemStack fragment(int rift) {
        var stack = new ItemStack(ModRegistry.ANIMA_FRAGMENT.get());
        var tag = new CompoundTag();
        tag.putInt(RIFT_KEY, rift);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Which rift a fragment came from, or -1 if it isn't one. */
    public static int riftOf(ItemStack stack) {
        if (!stack.is(ModRegistry.ANIMA_FRAGMENT.get())) return -1;
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains(RIFT_KEY) ? tag.getInt(RIFT_KEY) : -1;
    }

    public static Set<Integer> held(ServerPlayer p) {
        Set<Integer> found = new HashSet<>();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            int r = riftOf(inv.getItem(i));
            if (r >= 0 && r < RIFTS) found.add(r);
        }
        return found;
    }

    /** At the ring: three different fragments are used up and the Gate opens for this player for good. */
    public static boolean turnIn(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.getBoolean(AnimaGate.UNLOCKED) || held(p).size() < RIFTS) return false;
        var inv = p.getInventory();
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < inv.getContainerSize() && used.size() < RIFTS; i++) {
            int r = riftOf(inv.getItem(i));
            if (r >= 0 && r < RIFTS && used.add(r)) inv.getItem(i).shrink(1);
        }
        extra.putBoolean(AnimaGate.UNLOCKED, true);
        p.sendSystemMessage(Component.literal("The three fragments sink into the stone. The ring hums, and stays open for you."));
        return true;
    }

    // ---- The Masked Wanderer ----

    public static Villager spawnWanderer(ServerLevel level, Vec3 at, float yaw) {
        Villager v = EntityType.VILLAGER.create(level);
        if (v == null) return null;
        v.moveTo(at.x, at.y, at.z, yaw, 0);
        v.setCustomName(Component.literal("The Masked Wanderer"));
        v.setCustomNameVisible(true);
        v.setInvulnerable(true);
        v.setNoAi(true);
        v.setSilent(true);
        v.setPersistenceRequired();
        v.addTag(WANDERER);
        level.addFreshEntity(v);
        return v;
    }

    /** Right-clicking the Wanderer. Returns true when it handled the click (no trading screen). */
    public static boolean talk(ServerPlayer p, Entity e) {
        if (!e.getTags().contains(WANDERER)) return false;
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.getBoolean(AnimaGate.UNLOCKED)) {
            say(p, "The ring knows you now. Walk through it, and mind your magic on the other side.");
            return true;
        }
        if (!extra.getBoolean(STARTED)) {
            extra.putBoolean(STARTED, true);
            say(p, "You feel it too, don't you? Pieces of another world are leaking into this one.");
            say(p, "Three tears have opened near here. Something guards each of them.");
            say(p, "Bring me nothing. Take what they guard to the stone ring, and it will open for you.");
        } else {
            say(p, "You carry " + held(p).size() + " of " + RIFTS + " fragments. The ring wants all three.");
        }
        var rifts = EdolasData.get(p.server).rifts();
        if (rifts.isEmpty()) say(p, "The tears haven't opened yet. Come back later.");
        for (int i = 0; i < rifts.size(); i++)
            if (rifts.get(i) != null)
                p.sendSystemMessage(Component.literal("  Rift " + (i + 1) + ": x " + rifts.get(i).getX() + ", z " + rifts.get(i).getZ()
                        + (held(p).contains(i) ? " (fragment found)" : "")));
        return true;
    }

    private static void say(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("The Masked Wanderer: ").withStyle(s -> s.withColor(0xB5E853))
                .append(Component.literal(line).withStyle(s -> s.withColor(0xFFFFFF))));
    }

    // ---- Rifts and their guardians ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        var rifts = EdolasData.get(server).rifts();
        if (rifts.isEmpty()) return;
        ServerLevel level = server.overworld();
        for (int i = 0; i < rifts.size(); i++) {
            BlockPos site = rifts.get(i);
            if (site == null || !level.isLoaded(site)) continue;
            Vec3 c = Vec3.atCenterOf(site);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1, c.z, 24, .4, 1, .4, .02);
            if (level.getDifficulty() == Difficulty.PEACEFUL || guardian(level, i) != null) continue;
            int rift = i;
            boolean wanted = level.players().stream().anyMatch(p -> p.position().closerThan(c, SPAWN_RANGE)
                    && !p.isSpectator() && needs(p, rift));
            if (wanted) spawnGuardian(level, i, site);
        }
    }

    /** Whether this player is on the questline and still needs this rift's fragment. */
    public static boolean needs(ServerPlayer p, int rift) {
        var extra = PlayerStore.INSTANCE.extra(p);
        return extra.getBoolean(STARTED) && !extra.getBoolean(AnimaGate.UNLOCKED) && !held(p).contains(rift);
    }

    public static Mob guardian(ServerLevel level, int rift) {
        BlockPos site = EdolasData.get(level.getServer()).rifts().get(rift);
        var found = level.getEntitiesOfClass(Mob.class, new AABB(site).inflate(48),
                m -> m.isAlive() && m.getTags().contains(GUARDIAN) && PlayerStore.INSTANCE.extra(m).getInt(RIFT_KEY) == rift);
        return found.isEmpty() ? null : found.getFirst();
    }

    public static Mob spawnGuardian(ServerLevel level, int rift, BlockPos site) {
        var mob = EntityType.VINDICATOR.create(level);
        if (mob == null) return null;
        mob.moveTo(Vec3.atBottomCenterOf(site.above()));
        mob.setCustomName(Component.literal("Rift Guardian · rift " + (rift + 1)));
        mob.setCustomNameVisible(true);
        mob.setPersistenceRequired();
        mob.addTag(GUARDIAN);
        PlayerStore.INSTANCE.extra(mob).putInt(RIFT_KEY, rift);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(GUARDIAN_HEALTH);
        mob.setHealth(mob.getMaxHealth());
        level.addFreshEntity(mob);
        return mob;
    }

    /** Hooked to LIVING_DEATH: a guardian killed by a player drops its rift's fragment. */
    public static void died(LivingEntity e, DamageSource source) {
        if (!(e.level() instanceof ServerLevel level) || !e.getTags().contains(GUARDIAN)) return;
        if (!(source.getEntity() instanceof ServerPlayer)) return;
        int rift = PlayerStore.INSTANCE.extra(e).getInt(RIFT_KEY);
        var drop = new ItemEntity(level, e.getX(), e.getY() + .5, e.getZ(), fragment(rift));
        drop.setGlowingTag(true);
        level.addFreshEntity(drop);
    }

    // ---- Staff commands ----

    public static LiteralArgumentBuilder<CommandSourceStack> wandererCommand() {
        return Commands.literal("wanderer").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            if (p.level().dimension() != Level.OVERWORLD) return 0;
            spawnWanderer(p.serverLevel(), p.position(), p.getYRot() + 180);
            c.getSource().sendSuccess(() -> Component.literal("The Masked Wanderer waits here now."), true);
            return 1;
        });
    }

    public static LiteralArgumentBuilder<CommandSourceStack> riftCommand() {
        return Commands.literal("rift")
                .then(Commands.argument("number", IntegerArgumentType.integer(1, RIFTS)).executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (p.level().dimension() != Level.OVERWORLD) {
                        p.sendSystemMessage(Component.literal("Rifts open in the Overworld."));
                        return 0;
                    }
                    int n = IntegerArgumentType.getInteger(c, "number");
                    EdolasData.get(p.server).setRift(n - 1, p.blockPosition());
                    c.getSource().sendSuccess(() -> Component.literal("Rift " + n + " opened at " + p.blockPosition().toShortString() + "."), true);
                    return 1;
                }))
                .then(Commands.literal("clear").executes(c -> {
                    EdolasData.get(c.getSource().getServer()).clearRifts();
                    c.getSource().sendSuccess(() -> Component.literal("All rifts closed."), true);
                    return 1;
                }));
    }
}
