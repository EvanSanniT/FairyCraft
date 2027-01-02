package com.arcaneguilds.world.edolas.lacrima;

import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;

/**
 * E2.3: the black market dealer, paid in Lacrima Shards. Once the Royal City is built, one stands in its undercity
 * vault (E2.1 Phase C, {@code RoyalCityResidents}); staff can still place one anywhere with {@code /edolas dealer}.
 * He deals only with players who have finished the Capital Parkour ({@code Factions.interact}).
 * Stock grows as later steps add forbidden
 * weapons, engine blueprints and overclocked engines (E2.4, E3).
 */
public final class BlackMarket {
    public static final String DEALER = "arcaneguilds.black_market";
    public static final int X_BALL_PRICE = 4, CORE_PRICE = 12;
    public static final int OVERCLOCK_PRICE = 40;
    /** E3.3: the forbidden weapons. */
    public static final int FLAME_BLADE_PRICE = 32, AIR_CANNON_PRICE = 36;

    private BlackMarket() {}

    public static WanderingTrader spawnDealer(ServerLevel level, Vec3 at, float yaw) {
        var t = EntityType.WANDERING_TRADER.create(level);
        if (t == null) return null;
        t.moveTo(at.x, at.y, at.z, yaw, 0);
        t.setCustomName(Component.literal("Black Market Dealer"));
        t.setCustomNameVisible(true);
        t.setInvulnerable(true);
        t.setNoAi(true);
        t.setPersistenceRequired();
        t.setDespawnDelay(0); // never leaves
        t.addTag(DEALER);
        stock(t);
        level.addFreshEntity(t);
        return t;
    }

    public static void stock(WanderingTrader t) {
        stock(t, 0);
    }

    /** Fills the dealer's offers with prices cut by {@code discount} percent (E3.1: Edolas Fairy Tail standing). */
    public static void stock(WanderingTrader t, int discount) {
        java.util.function.IntUnaryOperator price = p -> com.arcaneguilds.world.edolas.faction.Reputation.discounted(p, discount);
        var offers = t.getOffers();
        offers.clear();
        offers.add(new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), price.applyAsInt(X_BALL_PRICE)),
                new ItemStack(ModRegistry.X_BALL.get()), 8, 4, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), price.applyAsInt(CORE_PRICE)),
                new ItemStack(EdolasRegistry.REFINED_CORE.get()), 4, 6, 0.05f));
        // E2.4: engine blueprints (Louen's workshops will sell them legally once Louen is built) and the illegal overclock.
        int[] blueprintPrice = {8, 24, 48};
        for (var tier : com.arcaneguilds.world.edolas.vehicle.EngineTier.values())
            offers.add(new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), price.applyAsInt(blueprintPrice[tier.ordinal()])),
                    new ItemStack(com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.blueprint(tier).get()), 2, 10, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), price.applyAsInt(OVERCLOCK_PRICE)),
                java.util.Optional.of(new ItemCost(EdolasRegistry.REFINED_CORE.get(), 1)),
                com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem.overclock(new ItemStack(
                        com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.engine(com.arcaneguilds.world.edolas.vehicle.EngineTier.FLAME).get())),
                1, 20, 0.05f));
        // E3.3: forbidden weapons, sold fully charged. Illegal: a soldier who sees one makes you Wanted.
        for (var k : new com.arcaneguilds.world.edolas.arms.ArmRules.Kind[] {
                com.arcaneguilds.world.edolas.arms.ArmRules.Kind.SEALED_FLAME_BLADE, com.arcaneguilds.world.edolas.arms.ArmRules.Kind.AIR_SHATTER_CANNON}) {
            var arm = new ItemStack(com.arcaneguilds.world.edolas.arms.ArmsRegistry.item(k).get());
            Charges.set(arm, k.maxCharges, k.maxCharges);
            int cost = k == com.arcaneguilds.world.edolas.arms.ArmRules.Kind.SEALED_FLAME_BLADE ? FLAME_BLADE_PRICE : AIR_CANNON_PRICE;
            offers.add(new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), price.applyAsInt(cost)),
                    java.util.Optional.of(new ItemCost(EdolasRegistry.REFINED_CORE.get(), 1)), arm, 1, 20, 0.05f));
        }
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("dealer").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            spawnDealer(p.serverLevel(), p.position(), p.getYRot() + 180);
            c.getSource().sendSuccess(() -> Component.literal("A Black Market Dealer sets up here."), true);
            return 1;
        });
    }
}
