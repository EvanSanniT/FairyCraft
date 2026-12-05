package com.arcaneguilds.port;

import com.arcaneguilds.magic.CastCircles;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class HarborMagic {
    private HarborMagic() {}

    private static boolean participant(ServerPlayer player, LivingEntity target) {
        var g = Bellwake.guild(player);
        return Bellwake.enlisted(player,g) && g.port.hasUUID("actor") && g.port.getUUID("actor").equals(target.getUUID());
    }

    /** Return true when the ward intercepted the hit. Every role can erode it. */
    public static boolean intercept(ServerPlayer player, LivingEntity target, Element element) {
        if (!target.getTags().contains(Bellwake.BOSS)) return false;
        if (!participant(player,target)) return true;
        var state = target.getPersistentData();
        int ward = state.getInt("ward");
        if (ward <= 0) return false;
        long now = player.server.overworld().getGameTime();
        boolean combo = element == Element.FIRE && now < state.getLong("fractureUntil")
            && state.hasUUID("primer") && !player.getUUID().equals(state.getUUID("primer"));
        if (!combo && now < state.getLong("wardReady")) return true;
        if (element == Element.ICE) {
            state.putUUID("primer",player.getUUID()); state.putLong("fractureUntil",now+60);
            player.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE,target.getX(),target.getEyeY(),target.getZ(),34,0.5,0.7,0.5,0.05);
        }
        int left = combo ? 0 : ward-1;
        state.putInt("ward",left); state.putLong("wardReady",now+16);
        target.setCustomName(Component.literal(left == 0 ? "Undertow Warden • exposed" :
            "Undertow Warden • " + (element == Element.ICE ? "cracked " : "ward ") + left + "/6"));
        if (left == 0) {
            player.serverLevel().sendParticles(ParticleTypes.CRIT,target.getX(),target.getEyeY(),target.getZ(),60,0.8,0.8,0.8,0.16);
            player.serverLevel().playSound(null,target.blockPosition(),SoundEvents.GLASS_BREAK,SoundSource.HOSTILE,1.3f,0.68f);
        }
        var g = Bellwake.guild(player);
        for (var ally : player.serverLevel().players()) if (Bellwake.enlisted(ally,g))
            ally.displayClientMessage(Component.literal(left == 0 ? (combo ? "Ice + Flame! Shield shattered." : "Shield worn through!")
                : element == Element.ICE ? "Fracture! A teammate can shatter it with Flame." : "Ward strength " + left + "/6"),true);
        return true;
    }

    static void showWard(LivingEntity boss, net.minecraft.server.level.ServerLevel level) {
        var state = boss.getPersistentData();
        int ward = state.getInt("ward");
        if (ward <= 0) return;
        boolean cracked = state.getLong("fractureUntil") > level.getServer().overworld().getGameTime();
        boss.setCustomName(Component.literal("Undertow Warden • " + (cracked ? "cracked " : "ward ") + ward + "/6"));
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + boss.tickCount * 0.08;
            level.sendParticles(cracked ? ParticleTypes.SNOWFLAKE : ParticleTypes.ENCHANT,
                boss.getX() + Math.cos(angle), boss.getY(0.6), boss.getZ() + Math.sin(angle), 1, 0, 0.1, 0, 0);
        }
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        var target = event.getEntity();
        if (target.getTags().contains(Bellwake.BOSS)) {
            if (!(event.getSource().getEntity() instanceof ServerPlayer player) || intercept(player,target,Element.NONE))
                event.setCanceled(true);
        } else if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.getTags().contains(Bellwake.BOSS)
            && (!(target instanceof ServerPlayer p) || !participant(p,attacker))) event.setCanceled(true);
    }

    public static void cast(ServerPlayer p) {
        var g = Bellwake.guild(p);
        if (!Bellwake.here(p,g) || !p.isAlive() || p.isSpectator()) return;
        String kit = Bellwake.group(g,"kits").getString(p.getStringUUID());
        if (kit.isEmpty()) { Bellwake.tell(p,"Choose a trial kit at the hall lectern."); return; }
        boolean secondary = p.isShiftKeyDown();
        var cooldowns = Bellwake.group(g,secondary ? "supportCooldown" : "attackCooldown");
        long now = p.server.overworld().getGameTime();
        if (cooldowns.getLong(p.getStringUUID()) > now) return;
        var data = p.getData(ModRegistry.MAGIC);
        if (!p.isCreative() && !data.trySpend(secondary ? 16 : 9)) { Bellwake.tell(p,"Recover some mana first."); return; }
        cooldowns.putLong(p.getStringUUID(),now + (secondary ? 70 : 16));
        Bellwake.dirty(p);
        boolean learned = Bellwake.group(g,"charted").getBoolean(p.getStringUUID());
        Element el = kit.equals("flame") ? Element.FIRE : kit.equals("ice") ? Element.ICE : Element.WIND;
        Vec3 normal = secondary ? new Vec3(0,1,0) : p.getLookAngle();
        Vec3 circle = secondary ? p.position().add(0,0.12,0) : p.getEyePosition().add(normal.scale(1.7));
        p.serverLevel().sendParticles(CastCircles.of(el),circle.x,circle.y,circle.z,0,normal.x,normal.y,normal.z,
            secondary ? CastCircles.FIELD : CastCircles.AIMED);
        if (el == Element.WIND) p.getPersistentData().putLong("arcaneguilds.harbor_wisp",now + 48);
        if (secondary && el == Element.WIND) {
            // Summon the harbor light above the caller, then watch it travel to each warded ally.
            var level = p.serverLevel();
            Vec3 light = p.getEyePosition().add(0,1.1,0);
            level.sendParticles(ParticleTypes.END_ROD,light.x,light.y,light.z,30,0.18,0.25,0.18,0.035);
            double range = learned ? 12 : 8;
            for (var ally : level.players()) if (ally.isAlive() && !ally.isSpectator() && (ally == p || g.members.contains(ally.getUUID()))
                && p.distanceToSqr(ally) <= range*range && p.hasLineOfSight(ally)) {
                trace(p,Element.WIND,light,ally.getEyePosition());
                ally.heal(3); ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,100,0));
            }
        } else if (secondary && el == Element.ICE) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,learned ? 120 : 80,0));
            p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE,p.getX(),p.getY(0.5),p.getZ(),32,0.45,0.65,0.45,0.035);
        } else if (secondary) {
            double r = learned ? 5 : 4;
            p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(r),
                e -> Spells.isEnemy(p.serverLevel(),p,e) && p.distanceToSqr(e)<=r*r && p.hasLineOfSight(e)).stream()
                .sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(6).forEach(e -> hit(p,e,el,4));
        } else {
            Vec3 start = p.getEyePosition(), look = p.getLookAngle();
            Vec3 end = p.serverLevel().clip(new ClipContext(start,start.add(look.scale(20)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
            var hit = ProjectileUtil.getEntityHitResult(p.serverLevel(),p,start,end,p.getBoundingBox().expandTowards(end.subtract(start)).inflate(1),
                e -> Spells.isEnemy(p.serverLevel(),p,e));
            if (hit != null && hit.getEntity() instanceof LivingEntity target) { end = hit.getLocation(); hit(p,target,el,el == Element.WIND ? 3 : 5); }
            if (el == Element.WIND) {
                Vec3 wisp = start.add(0,0.65,0);
                p.serverLevel().sendParticles(ParticleTypes.END_ROD,wisp.x,wisp.y,wisp.z,18,0.15,0.15,0.15,0.025);
                trace(p,el,wisp,end);
            } else trace(p,el,start,end);
        }
        p.setData(ModRegistry.MAGIC,data); ModNetwork.sync(p);
    }

    @SubscribeEvent
    public static void wisp(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.level().dimension() != Bellwake.SEA || p.tickCount % 4 != 0) return;
        long remaining = p.getPersistentData().getLong("arcaneguilds.harbor_wisp") - p.server.overworld().getGameTime();
        if (remaining <= 0 || remaining > 48) return;
        double angle = remaining * 0.12;
        Vec3 pos = p.getEyePosition().add(0.75*Math.cos(angle),0.5 + 0.15*Math.sin(angle*2),0.75*Math.sin(angle));
        p.serverLevel().sendParticles(ParticleTypes.END_ROD,pos.x,pos.y,pos.z,3,0.05,0.06,0.05,0.006);
    }

    private static void hit(ServerPlayer p, LivingEntity target, Element el, float raw) {
        if (intercept(p,target,el)) return;
        if (!target.hurt(p.damageSources().indirectMagic(p,p),p.getData(ModRegistry.MAGIC).mageLevel().spellDamage(raw))) return;
        if (el == Element.FIRE) target.igniteForSeconds(2);
        if (el == Element.ICE) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,35,0));
        if (el == Element.WIND) target.addEffect(new MobEffectInstance(MobEffects.GLOWING,80,0));
    }
    private static void trace(ServerPlayer p, Element el, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from), c = from.lerp(to,0.5);
        p.serverLevel().sendParticles(CastCircles.trailOf(el),c.x,c.y,c.z,0,d.x,d.y,d.z,1);
    }
}
