package com.arcaneguilds.guild;

import com.arcaneguilds.registry.ModRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class DefenseRequests {
    private static final int REQUEST_ID = 3;
    private static final int REWARD = 12;
    private static final int RADIUS = 16;
    private static final int MUSTER_TICKS = 200;
    private static final int BATTLE_TICKS = 1800;
    private static final int MAX_PARTY = 4;
    private static final String ENCOUNTER_MOB = "arcaneguilds.defense_mob";
    private static final Map<Site, Defense> ACTIVE = new HashMap<>();

    private DefenseRequests() {}

    public static void showOffer(ServerPlayer player, GuildData guilds, long day) {
        if (guilds.hasCompleted(player.getUUID(), day, REQUEST_ID)) {
            player.sendSystemMessage(text("completed_today").withStyle(ChatFormatting.GRAY));
            return;
        }
        player.sendSystemMessage(text("offer", REWARD, RADIUS)
            .append(button("join", "/guild defend")).withStyle(ChatFormatting.GOLD));
    }

    private static MutableComponent button(String label, String command) {
        return text(label).withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    public static Component join(ServerPlayer player) {
        BlockPos board = Requests.openBoard(player);
        if (board == null) {
            return Component.translatable("message.arcaneguilds.board.too_far");
        }
        GuildData guilds = GuildData.get(player.server);
        GuildData.Guild guild = guilds.of(player.getUUID());
        if (guild == null || !survivalMage(player)) {
            return text("needs_mage");
        }
        if (guilds.hasCompleted(player.getUUID(), Requests.today(player), REQUEST_ID)) {
            return text("completed_today");
        }
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return text("peaceful");
        }
        Site site = new Site(level, board);
        Defense defense = ACTIVE.get(site);
        if (defense == null) {
            boolean busy = ACTIVE.entrySet().stream().anyMatch(entry -> entry.getKey().level().getServer() == player.server
                && (entry.getValue().guild == guild || (entry.getKey().level() == level
                    && entry.getKey().board().distSqr(board) < 4 * RADIUS * RADIUS)));
            if (busy) {
                return text("busy");
            }
            defense = new Defense(site, guild, level.getGameTime() + MUSTER_TICKS);
            ACTIVE.put(site, defense);
        }
        if (defense.guild != guild || defense.started || defense.party.size() >= MAX_PARTY) {
            return text("busy");
        }
        if (defense.party.putIfAbsent(player.getUUID(), 0) == null) {
            defense.announce(text("muster", MUSTER_TICKS / 20, defense.party.size(), MAX_PARTY));
        }
        return null;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (Iterator<Defense> it = ACTIVE.values().iterator(); it.hasNext();) {
            Defense defense = it.next();
            if (defense.site.level().getServer() == event.getServer() && !defense.tick()) {
                it.remove();
                defense.removeMobs();
            }
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        ACTIVE.values().removeIf(defense -> {
            if (defense.site.level().getServer() != event.getServer()) {
                return false;
            }
            defense.removeMobs();
            return true;
        });
    }

    @SubscribeEvent
    public static void onLoad(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(ENCOUNTER_MOB)) {
            // Jobs end when their site unloads or the server stops.
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (event.getEntity().getTags().contains(ENCOUNTER_MOB)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void experience(LivingExperienceDropEvent event) {
        if (event.getEntity().getTags().contains(ENCOUNTER_MOB)) {
            event.setDroppedExperience(0);
        }
    }

    @SubscribeEvent
    public static void protectEncounter(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        Entity target = event.getEntity();
        if (target.getTags().contains(ENCOUNTER_MOB) && attacker instanceof Player player && !belongsToParty(target, player)) {
            event.setCanceled(true);
        }
        if (attacker != null && attacker.getTags().contains(ENCOUNTER_MOB) && !target.getTags().contains(ENCOUNTER_MOB)
            && (!(target instanceof Player player) || !belongsToParty(attacker, player))) {
            event.setCanceled(true);
        }
    }

    private static boolean belongsToParty(Entity raider, Player player) {
        return player instanceof ServerPlayer serverPlayer && ACTIVE.values().stream()
            .anyMatch(defense -> defense.mobs.contains(raider) && defense.participant(serverPlayer));
    }

    private static boolean survivalMage(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator() && player.getData(ModRegistry.MAGIC).hasChosen();
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("message.arcaneguilds.defense." + key, args);
    }

    private record Site(ServerLevel level, BlockPos board) {}

    private static final class Defense {
        private final Site site;
        private final GuildData.Guild guild;
        private final Map<UUID, Integer> party = new LinkedHashMap<>();
        private final List<Mob> mobs = new ArrayList<>();
        private long deadline;
        private boolean started;

        Defense(Site site, GuildData.Guild guild, long deadline) {
            this.site = site;
            this.guild = guild;
            this.deadline = deadline;
        }

        private boolean participant(ServerPlayer player) {
            return party.containsKey(player.getUUID()) && atSite(player);
        }

        private boolean atSite(ServerPlayer player) {
            return player != null && player.serverLevel() == site.level() && survivalMage(player)
                && GuildData.get(player.server).of(player.getUUID()) == guild
                && site.board().closerToCenterThan(player.position(), RADIUS);
        }

        private ServerPlayer player(UUID id) {
            return site.level().getServer().getPlayerList().getPlayer(id);
        }

        private void announce(Component message) {
            for (UUID id : party.keySet()) {
                ServerPlayer player = player(id);
                if (player != null) {
                    player.sendSystemMessage(message);
                }
            }
        }

        private boolean tick() {
            ServerLevel level = site.level();
            long now = level.getGameTime();
            List<ServerPlayer> present = party.keySet().stream().map(this::player).filter(this::atSite).toList();
            if (present.isEmpty() || !Requests.isBoard(level, site.board()) || level.getDifficulty() == Difficulty.PEACEFUL) {
                announce(text("failed"));
                return false;
            }
            if (!started) {
                if (now < deadline) {
                    return true;
                }
                party.keySet().retainAll(present.stream().map(ServerPlayer::getUUID).toList());
                return startWave(present.getFirst(), 1 + present.size());
            }
            if (now >= deadline || mobs.stream().anyMatch(mob -> mob.isRemoved()
                || !site.board().closerToCenterThan(mob.position(), RADIUS + 4))) {
                announce(text("failed"));
                return false;
            }
            for (ServerPlayer player : present) {
                party.merge(player.getUUID(), 1, Integer::sum);
            }
            mobs.removeIf(Mob::isDeadOrDying);
            if (mobs.isEmpty()) {
                finish(present);
                return false;
            }
            for (Mob mob : mobs) {
                if (!(mob.getTarget() instanceof ServerPlayer target) || !participant(target)) {
                    mob.setTarget(present.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElseThrow());
                }
            }
            return true;
        }

        private boolean startWave(ServerPlayer leader, int count) {
            for (int i = 0; i < count; i++) {
                Mob mob = (i == 0 ? EntityType.SKELETON : EntityType.ZOMBIE).create(site.level());
                if (mob == null || !placeMob(leader, mob, i)) {
                    announce(text("no_space"));
                    return false;
                }
            }
            started = true;
            deadline = site.level().getGameTime() + BATTLE_TICKS;
            announce(text("wave", count, BATTLE_TICKS / 20));
            return true;
        }

        private boolean placeMob(ServerPlayer leader, Mob mob, int start) {
            ServerLevel level = site.level();
            int rotation = 0;
            while (rotation < 8) {
                double angle = (rotation++ + start) * Math.PI / 4;
                BlockPos column = site.board().offset((int) Math.round(6 * Math.cos(angle)), 0,
                    (int) Math.round(6 * Math.sin(angle)));
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = column.above(dy);
                    if (!level.isLoaded(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.mayInteract(leader, pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                        || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                        continue;
                    }
                    mob.moveTo(Vec3.atBottomCenterOf(pos));
                    if (!level.noCollision(mob) || !level.getEntities(mob, mob.getBoundingBox().inflate(0.5)).isEmpty()) {
                        continue;
                    }
                    mob.addTag(ENCOUNTER_MOB);
                    mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    if (mob instanceof Skeleton) {
                        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    }
                    mob.restrictTo(site.board(), RADIUS);
                    mob.setTarget(leader);
                    if (level.addFreshEntity(mob)) {
                        mobs.add(mob);
                        return true;
                    }
                    return false;
                }
            }
            return false;
        }

        private void finish(List<ServerPlayer> present) {
            GuildData data = GuildData.get(site.level().getServer());
            boolean fameEarned = false;
            for (ServerPlayer player : present) {
                long day = Requests.today(player);
                if (party.get(player.getUUID()) < 40 || data.hasCompleted(player.getUUID(), day, REQUEST_ID)) {
                    player.sendSystemMessage(text("no_credit"));
                    continue;
                }
                data.markCompleted(player.getUUID(), day, REQUEST_ID);
                player.getData(ModRegistry.MAGIC).completeDefense();
                Requests.rewardMage(player, REWARD, Requests.MANA_REWARD);
                player.sendSystemMessage(text("success", REWARD).withStyle(ChatFormatting.GREEN));
                fameEarned = true;
            }
            if (fameEarned) {
                data.addFame(guild, 2);
            }
        }

        private void removeMobs() {
            mobs.forEach(Mob::discard);
        }
    }
}
