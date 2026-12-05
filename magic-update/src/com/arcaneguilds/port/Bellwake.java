package com.arcaneguilds.port;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.GuildData.Guild;
import com.arcaneguilds.magic.MagicTraining;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class Bellwake {
    public static final ResourceKey<Level> SEA = ResourceKey.create(Registries.DIMENSION, ArcaneGuilds.id("bellwake"));
    static final String BOSS = "arcaneguilds.bellwake_warden";
    private static final String PILOT = "arcaneguilds.bellwake_pilot";
    private static final List<BlockPos> PILOT_ROUTE = List.of(new BlockPos(1,1,14),
        new BlockPos(9,1,14), new BlockPos(14,1,12));
    private static final String RETURN = "arcaneguilds.harbor_return";
    private static final List<String> JOBS = List.of("escort", "retrieval", "warden");

    private Bellwake() {}

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("port").executes(c -> enter(c.getSource().getPlayerOrException()));
        for (String action : List.of("board", "join", "home", "deliver", "cancel", "status")) {
            root.then(Commands.literal(action).executes(c -> act(c.getSource().getPlayerOrException(), action)));
        }
        for (String job : JOBS) root.then(Commands.literal(job).executes(c -> accept(c.getSource().getPlayerOrException(), job)));
        var kit = Commands.literal("kit");
        for (String role : List.of("flame", "ice", "spirit"))
            kit.then(Commands.literal(role).executes(c -> pick(c.getSource().getPlayerOrException(), role)));
        root.then(kit);
        var vote = Commands.literal("vote");
        for (String choice : List.of("beacon", "library"))
            vote.then(Commands.literal(choice).executes(c -> vote(c.getSource().getPlayerOrException(), choice)));
        event.getDispatcher().register(root.then(vote));
    }

    static BlockPos origin(Guild g) {
        int index = g.portId - 1;
        return new BlockPos((index % 512) * 256, 64, (index / 512) * 256);
    }

    static Guild guild(ServerPlayer p) { return GuildData.get(p.server).of(p.getUUID()); }
    static boolean here(ServerPlayer p, Guild g) {
        return g != null && g.portId > 0 && p.level().dimension() == SEA && origin(g).closerToCenterThan(p.position(), 112);
    }
    static void dirty(ServerPlayer p) { GuildData.get(p.server).changed(); }
    static CompoundTag group(Guild g, String key) {
        if (!g.port.contains(key, 10)) g.port.put(key, new CompoundTag());
        return g.port.getCompound(key);
    }
    static boolean enlisted(ServerPlayer p, Guild g) {
        return here(p, g) && group(g, "crew").contains(p.getStringUUID()) && !p.isSpectator() && p.isAlive();
    }
    private static boolean hall(ServerPlayer p, Guild g) {
        return here(p, g) && origin(g).offset(0, 1, -5).closerToCenterThan(p.position(), 9);
    }
    static int tell(ServerPlayer p, String text) { p.sendSystemMessage(Component.literal(text)); return 1; }
    private static void link(ServerPlayer p, String label, String command) {
        p.sendSystemMessage(Component.literal(label).withStyle(s -> s.withColor(ChatFormatting.AQUA)
            .withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/port " + command))));
    }
    private static void announce(ServerLevel level, Guild g, String text) {
        for (var p : level.getServer().getPlayerList().getPlayers()) if (g.members.contains(p.getUUID())) tell(p, text);
    }

    public static int enter(ServerPlayer p) {
        var g = guild(p);
        if (g == null) return tell(p, "Create a guild with /guild create <name> or join a friend's guild first.");
        var sea = p.server.getLevel(SEA);
        if (sea == null) return tell(p, "Bellwake is unavailable. Restart the server with the matching FairyCraft pack.");
        GuildData.get(p.server).allocatePort(g);
        BlockPos base = origin(g);
        if (!sea.getBlockState(base.offset(0, 1, -5)).is(Blocks.LECTERN)) {
            if (p.server.getFunctions().get(ArcaneGuilds.id("port/build")).isEmpty())
                return tell(p, "Bellwake is missing its town map. Reinstall the FairyCraft pack.");
            for (int x = -4; x <= 3; x++) for (int z = -1; z <= 1; z++) sea.getChunk((base.getX() >> 4) + x, (base.getZ() >> 4) + z);
            var source = p.server.createCommandSourceStack().withLevel(sea).withPosition(Vec3.atLowerCornerOf(base)).withSuppressedOutput();
            p.server.getCommands().performPrefixedCommand(source, "function arcaneguilds:port/build");
        }
        if (p.level().dimension() != SEA) {
            var back = new CompoundTag();
            back.putString("dimension", p.level().dimension().location().toString());
            back.putDouble("x", p.getX()); back.putDouble("y", p.getY()); back.putDouble("z", p.getZ());
            p.getPersistentData().put(RETURN, back);
        }
        p.teleportTo(sea, base.getX() + 0.5, 65, base.getZ() - 0.5, 180, 0);
        tell(p, "Welcome to Bellwake. Your guild owns this hall. Right-click its lectern to find a crew, collect Jewel, or vote.");
        return board(p, g);
    }

    private static int home(ServerPlayer p) {
        if (p.level().dimension() != SEA) return tell(p, "You are already outside Bellwake.");
        var tag = p.getPersistentData().getCompound(RETURN);
        var id = ResourceLocation.tryParse(tag.getString("dimension"));
        var level = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null || !tag.contains("x")) {
            level = p.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            p.teleportTo(level, spawn.getX()+0.5, spawn.getY()+1, spawn.getZ()+0.5, 0, 0);
        } else p.teleportTo(level, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"), 0, 0);
        p.getPersistentData().remove(RETURN);
        return 1;
    }

    private static int act(ServerPlayer p, String action) {
        if (action.equals("home")) return home(p);
        var g = guild(p);
        if (g == null) return tell(p, "Join a player-run guild first.");
        if (action.equals("status")) { tell(p, objective(g)); link(p, "Travel to the hall", ""); return 1; }
        if (!hall(p, g)) return tell(p, "Return to your guild lectern with /port.");
        return switch (action) {
            case "join" -> join(p, g);
            case "deliver" -> deliver(p, g);
            case "cancel" -> {
                if (!p.getUUID().equals(g.leader) && !p.getStringUUID().equals(g.port.getString("captain")))
                    yield tell(p, "Only the contract captain or guild leader can cancel.");
                clearJob(p.serverLevel(), g); dirty(p); yield tell(p, "Contract cleared. The board is open.");
            }
            default -> board(p, g);
        };
    }

    private static String objective(Guild g) {
        String job = g.port.getString("job"), phase = g.port.getString("phase");
        if (job.isEmpty()) return "Bellwake board is open. Choose a contract for 1–4 guildmates.";
        if (phase.equals("return")) return "Objective complete. One crew member must deliver the report at the guild lectern.";
        return switch (job) {
            case "escort" -> "Meet the harbor pilot at the south wharf, guide her to the fish market and use its bell.";
            case "retrieval" -> phase.equals("archive") ? "The margin note points upstairs. Search the east archive barrel." : "Search the library lectern inside Greywake House, east of the hall.";
            default -> "Reach the west island's stone plinth. Break the Warden's shield and defeat it.";
        };
    }
    private static int board(ServerPlayer p, Guild g) {
        claim(p, g);
        tell(p, objective(g));
        if (!group(g, "kits").contains(p.getStringUUID())) {
            for (String role : List.of("flame", "ice", "spirit")) link(p, "Learn " + role + " for this playtest", "kit " + role);
        } else tell(p, "Harbor kit: " + group(g, "kits").getString(p.getStringUUID()) + " • V to cast, sneak + V for support.");
        if (g.port.getString("job").isEmpty()) {
            link(p, "Pilot's Passage · escort · 12 Jewel", "escort");
            link(p, "The Salt Ledger · mansion retrieval · 16 Jewel", "retrieval");
            link(p, "The Undertow Warden · island boss · 24 Jewel", "warden");
        } else {
            tell(p, "Crew " + group(g,"crew").size() + "/4 • " + g.port.getString("job"));
            if (g.port.getString("phase").equals("return")) link(p, "Deliver the crew's report", "deliver");
            else link(p, "Join this guild crew", "join");
        }
        if (group(g,"electors").contains(p.getStringUUID()) && g.port.getString("upgrade").isEmpty()) {
            link(p, "Vote for the hall beacon", "vote beacon"); link(p, "Vote for the hall library", "vote library");
        }
        return 1;
    }

    static int pick(ServerPlayer p, String role) {
        var g = guild(p);
        if (!hall(p,g) || !List.of("flame","ice","spirit").contains(role)) return tell(p, "Choose a harbor kit at your guild hall.");
        var kits = group(g,"kits");
        if (kits.contains(p.getStringUUID())) return tell(p, "Your harbor kit is already bound.");
        kits.putString(p.getStringUUID(), role); dirty(p);
        String moves = switch (role) {
            case "ice" -> "Ice-Make: V shoots a slowing shard. Sneak + V raises frost armor.";
            case "spirit" -> "Spirit Calling: V sends a revealing wisp. Sneak + V heals and wards nearby guildmates.";
            default -> "Flame: V fires a bolt. Sneak + V releases a close-range burst.";
        };
        return tell(p, moves + " Your Z/X spells also work here.");
    }

    static int accept(ServerPlayer p, String job) {
        var g = guild(p);
        if (!hall(p,g) || !JOBS.contains(job)) return tell(p, "Accept contracts at the guild hall.");
        if (!g.port.getString("job").isEmpty()) return tell(p, "Your guild already has an active crew. Use /port join.");
        if (!group(g,"kits").contains(p.getStringUUID()) || p.isSpectator()) return tell(p, "Choose your harbor kit before taking a job.");
        g.port.putString("job",job); g.port.putString("phase","outbound"); g.port.putString("captain",p.getStringUUID());
        join(p,g);
        announce(p.serverLevel(),g,p.getScoreboardName() + " took " + job + ". Visit /port to join. " + objective(g));
        return 1;
    }
    private static int join(ServerPlayer p, Guild g) {
        var crew = group(g,"crew");
        if (g.port.getString("job").isEmpty() || !g.port.getString("phase").equals("outbound"))
            return tell(p,"The crew can form until fieldwork starts.");
        if (!group(g,"kits").contains(p.getStringUUID()) || p.isSpectator()) return tell(p,"Choose a kit before joining.");
        if (crew.size() >= 4 && !crew.contains(p.getStringUUID())) return tell(p,"This crew is full.");
        crew.putBoolean(p.getStringUUID(),true); dirty(p);
        return tell(p,"You are on the crew. " + objective(g));
    }

    private static void clearJob(ServerLevel level, Guild g) {
        if (g.port.hasUUID("actor")) {
            var actor = level.getEntity(g.port.getUUID("actor"));
            if (actor != null) actor.discard();
        }
        for (String key : List.of("job","phase","captain","crew","actor")) g.port.remove(key);
    }
    private static void ready(ServerLevel level, Guild g) {
        g.port.putString("phase","return");
        GuildData.get(level.getServer()).changed();
        announce(level,g,objective(g));
    }
    static int deliver(ServerPlayer p, Guild g) {
        if (!hall(p,g) || !enlisted(p,g) || !g.port.getString("phase").equals("return")) return tell(p,"Complete the shared objective and return to the hall.");
        String job = g.port.getString("job");
        int jewel = job.equals("warden") ? 24 : job.equals("retrieval") ? 16 : 12;
        var lessons = group(g,"lessons");
        var claims = group(g,"claims"); var crew = group(g,"crew");
        for (String id : crew.getAllKeys()) {
            claims.putInt(id, claims.getInt(id) + jewel);
            lessons.putInt(id, lessons.getInt(id) + 1);
            if (job.equals("retrieval")) group(g,"charted").putBoolean(id,true);
        }
        if (job.equals("warden") && g.port.getString("upgrade").isEmpty() && group(g,"electors").getAllKeys().stream().noneMatch(id -> g.members.contains(UUID.fromString(id))))
            g.port.put("electors",crew.copy());
        clearJob(p.serverLevel(),g);
        GuildData.get(p.server).addFame(g,1);
        announce(p.serverLevel(),g,"Report delivered. The crew earned " + jewel + " Jewel each. Collect at the hall; another contract is ready.");
        for (var player : p.serverLevel().players()) if (guild(player) == g && hall(player,g)) claim(player,g);
        return board(p,g);
    }
    private static void claim(ServerPlayer p, Guild g) {
        var claims = group(g,"claims");
        int amount = claims.getInt(p.getStringUUID());
        if (amount <= 0) return;
        claims.remove(p.getStringUUID());
        var data = p.getData(ModRegistry.MAGIC);
        data.earnJewel(amount);
        var lessons = group(g,"lessons");
        for (int i = 0; i < lessons.getInt(p.getStringUUID()); i++) MagicTraining.rewardRequest(p,data);
        lessons.remove(p.getStringUUID());
        p.setData(ModRegistry.MAGIC,data); ModNetwork.sync(p); dirty(p);
        tell(p,"Collected " + amount + " Jewel from the guild.");
    }
    static int vote(ServerPlayer p, String choice) {
        var g = guild(p);
        if (!hall(p,g) || !List.of("beacon","library").contains(choice) || !g.port.getString("upgrade").isEmpty())
            return tell(p,"The hall has no open upgrade ballot here.");
        var electorate = group(g,"electors");
        if (!electorate.contains(p.getStringUUID())) return tell(p,"Complete the Warden contract with the voting crew first.");
        var votes = group(g,"votes"); votes.putString(p.getStringUUID(),choice); dirty(p);
        var eligible = electorate.getAllKeys().stream().filter(id -> g.members.contains(UUID.fromString(id))).toList();
        long count = eligible.stream().filter(id -> votes.getString(id).equals(choice)).count();
        if (count * 2 <= eligible.size()) return tell(p,"Vote recorded (" + count + "/" + eligible.size() + "). You can change it until a majority agrees.");
        g.port.putString("upgrade",choice);
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withLevel(p.serverLevel())
            .withPosition(Vec3.atLowerCornerOf(origin(g))).withSuppressedOutput(), "function arcaneguilds:port/" + choice);
        announce(p.serverLevel(),g,"Your crew built the hall " + choice + "."); return 1;
    }

    private static boolean inTown(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sea) || sea.dimension() != SEA) return false;
        for (Guild g : GuildData.get(sea.getServer()).all()) {
            if (g.portId == 0) continue;
            var base = origin(g);
            int x = pos.getX() - base.getX(), z = pos.getZ() - base.getZ();
            if (x >= -55 && x <= 47 && z >= -16 && z <= 28) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void protectBlocks(BlockEvent.BreakEvent event) {
        if (!event.getPlayer().isCreative() && inTown(event.getLevel(),event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void protectPaths(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.isCreative() && inTown(event.getLevel(),event.getPos()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void protectTownFromExplosions(ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension() == SEA)
            event.getAffectedBlocks().removeIf(pos -> inTown(event.getLevel(),pos));
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var g = guild(p);
        if (!here(p,g) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        BlockPos base = origin(g), pos = event.getPos();
        if (pos.equals(base.offset(0,1,-5))) board(p,g);
        else if (enlisted(p,g) && g.port.getString("job").equals("retrieval") && pos.equals(base.offset(29,1,-6))) {
            if (g.port.getString("phase").equals("outbound")) {
                g.port.putString("phase","archive"); dirty(p); announce(p.serverLevel(),g,objective(g));
            }
        } else if (enlisted(p,g) && g.port.getString("job").equals("retrieval") && pos.equals(base.offset(39,5,-9))) {
            if (g.port.getString("phase").equals("archive")) ready(p.serverLevel(),g);
            else tell(p,"The ledger index is in the downstairs library.");
        } else if (enlisted(p,g) && pos.equals(base.offset(14,1,10)) && g.port.getString("job").equals("escort")) {
            Entity pilot = actor(p.serverLevel(),g);
            if (g.port.getString("phase").equals("return")) return;
            if (pilot != null && pos.closerToCenterThan(pilot.position(),6)) ready(p.serverLevel(),g);
            else tell(p,"Bring the pilot close enough to hear the market bell.");
        } else return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
    }

    static Entity actor(ServerLevel level, Guild g) {
        return g.port.hasUUID("actor") ? level.getEntity(g.port.getUUID("actor")) : null;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % 5 != 0) return;
        var sea = server.getLevel(SEA);
        if (sea == null || sea.players().isEmpty()) return;
        for (Guild g : GuildData.get(server).all()) {
            String job = g.port.getString("job"), phase = g.port.getString("phase");
            if (!(job.equals("escort") || job.equals("warden")) || phase.equals("return")) continue;
            var team = sea.players().stream().filter(p -> enlisted(p,g)).toList();
            if (team.isEmpty()) continue;
            boolean escort = job.equals("escort");
            BlockPos site = origin(g).offset(escort ? 1 : -43,1,escort ? 21 : 5);
            if (phase.equals("outbound") && team.stream().anyMatch(p -> site.closerToCenterThan(p.position(),8))) {
                if (!escort && sea.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
                    if (server.getTickCount() % 100 == 0) announce(sea,g,"The Warden needs Easy, Normal, or Hard difficulty.");
                    continue;
                }
                Mob mob = escort ? EntityType.VILLAGER.create(sea) : EntityType.HUSK.create(sea);
                if (mob == null) continue;
                mob.moveTo(Vec3.atBottomCenterOf(site));
                mob.setCustomName(Component.literal(escort ? "Harbor Pilot Mira" : "Undertow Warden • ward 6/6"));
                mob.setCustomNameVisible(true); mob.setPersistenceRequired();
                mob.addTag(escort ? PILOT : BOSS);
                if (mob instanceof Villager villager) {
                    villager.setInvulnerable(true);
                    villager.setNoAi(true);
                }
                if (mob instanceof Husk husk) {
                    husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(28 + 5 * team.size());
                    husk.setHealth(husk.getMaxHealth());
                    husk.getPersistentData().putInt("ward",6);
                    husk.getPersistentData().putInt("port",g.portId);
                    husk.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new net.minecraft.world.item.ItemStack(Blocks.CARVED_PUMPKIN));
                }
                if (!sea.addFreshEntity(mob)) continue;
                g.port.putUUID("actor",mob.getUUID()); g.port.putString("phase","field");
                GuildData.get(server).changed();
                announce(sea,g,escort ? "Mira will walk the market route while a crewmate stays within ten blocks. Ring the bell together." :
                    "Ice opens a three-second fracture. Another mage's Flame shatters it. Solo hits also wear the ward down.");
            }
            Entity actor = actor(sea,g);
            if (!(actor instanceof Mob mob)) continue;
            ServerPlayer nearest = team.stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(mob))).orElseThrow();
            if (escort) {
                if (nearest.distanceToSqr(mob) <= 100) walkPilot(mob,g);
            } else {
                if (server.getTickCount() % 10 == 0) HarborMagic.showWard(mob,sea);
                mob.setTarget(nearest);
                if (!site.closerToCenterThan(mob.position(),17)) mob.teleportTo(site.getX()+0.5,site.getY(),site.getZ()+0.5);
            }
        }
    }

    private static void walkPilot(Mob pilot, Guild g) {
        int step = pilot.getPersistentData().getInt("routeStep");
        if (step >= PILOT_ROUTE.size()) return;
        Vec3 stop = Vec3.atBottomCenterOf(origin(g).offset(PILOT_ROUTE.get(step)));
        Vec3 delta = stop.subtract(pilot.position()).multiply(1,0,1);
        if (delta.length() < 0.25) {
            pilot.getPersistentData().putInt("routeStep",step + 1);
            return;
        }
        float yaw = (float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        pilot.setYRot(yaw);
        pilot.setYHeadRot(yaw);
        pilot.setYBodyRot(yaw);
        pilot.move(net.minecraft.world.entity.MoverType.SELF, delta.normalize().scale(Math.min(0.55,delta.length())));
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !event.getEntity().getTags().contains(BOSS)) return;
        for (Guild g : GuildData.get(level.getServer()).all()) {
            if (g.port.hasUUID("actor") && g.port.getUUID("actor").equals(event.getEntity().getUUID())) {
                g.port.remove("actor"); ready(level,g); return;
            }
        }
    }
}
