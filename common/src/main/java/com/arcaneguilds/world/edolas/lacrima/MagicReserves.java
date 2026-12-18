package com.arcaneguilds.world.edolas.lacrima;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Locale;

/**
 * E2.3: Edolas's Magic Reserves, one value per server (0–100%). Spending charges, burning engine fuel and
 * swallowing X-Balls drain it; mining Lacrima Ore restores it. It shows as a boss bar to players in Edolas.
 * At 0% staff are told the finale (E4) can be run; nothing happens on its own.
 */
public final class MagicReserves extends SavedData {
    private static final String FILE = "arcaneguilds_edolas_reserves";
    private static final Factory<MagicReserves> FACTORY = new Factory<>(MagicReserves::new, MagicReserves::load, null);
    public static final ResourceLocation RATES_FILE = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/reserves.json");

    private static ReserveRates rates = ReserveRates.DEFAULT;
    private static ServerBossEvent bar;

    private double percent = 100;
    private boolean emptyNotified;
    /** The reserves sign at the Anima Gate, placed by staff with /edolas reserves sign. */
    private net.minecraft.core.GlobalPos sign;

    public static MagicReserves get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public static ReserveRates rates() {
        return rates;
    }

    /** Reads the rates file (called when the server starts). */
    public static void loadRates(MinecraftServer server) {
        rates = server.getResourceManager().getResource(RATES_FILE).map(r -> {
            try (var in = r.open()) {
                return ReserveRates.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException e) {
                return ReserveRates.DEFAULT;
            }
        }).orElse(ReserveRates.DEFAULT);
    }

    public double percent() {
        return percent;
    }

    public void set(MinecraftServer server, double value) {
        change(server, value - percent);
    }

    public void change(MinecraftServer server, double delta) {
        double before = percent;
        percent = ReserveRates.apply(percent, delta);
        if (percent != before) setDirty();
        if (percent > 0) emptyNotified = false;
        else if (!emptyNotified && server != null) {
            emptyNotified = true;
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                if (p.hasPermissions(2))
                    p.sendSystemMessage(Component.literal("[Edolas] The Magic Reserves are empty. Run the finale when you're ready; it never starts on its own."));
        }
    }

    public void chargesSpent(MinecraftServer server, int n) {
        change(server, -rates.chargeSpent() * n);
    }

    public void shardsBurned(MinecraftServer server, int n) {
        change(server, -rates.engineShard() * n);
    }

    public void xBallUsed(MinecraftServer server) {
        change(server, -rates.xBall());
    }

    public void oreMined(MinecraftServer server) {
        change(server, rates.oreMined());
    }

    public String label() {
        return String.format(Locale.ROOT, "Magic Reserves %.2f%%", percent);
    }

    /** Once a second: show the boss bar to players in Edolas, and only them. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        var reserves = get(server);
        if (server.getTickCount() % 200 == 0) reserves.refreshSign(server);
        if (bar == null) bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setName(Component.literal(reserves.label()));
        bar.setProgress((float) (reserves.percent / 100));
        bar.setColor(reserves.percent > 50 ? BossEvent.BossBarColor.GREEN : reserves.percent > 15 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean show = Edolas.contains(p);
            if (show && !bar.getPlayers().contains(p)) bar.addPlayer(p);
            else if (!show && bar.getPlayers().contains(p)) bar.removePlayer(p);
        }
    }

    /** Places the reserves sign here (staff only, from the command) and fills it in. */
    public void placeSign(MinecraftServer server, net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, float yaw) {
        int rotation = net.minecraft.util.Mth.floor((180 + yaw) * 16 / 360 + .5) & 15;
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.DARK_OAK_SIGN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, rotation));
        sign = net.minecraft.core.GlobalPos.of(level.dimension(), pos.immutable());
        setDirty();
        refreshSign(server);
    }

    /** Rewrites the sign's text. Forgets the sign if someone broke it. Only touches loaded chunks. */
    public boolean refreshSign(MinecraftServer server) {
        if (sign == null) return false;
        var level = server.getLevel(sign.dimension());
        if (level == null || !level.isLoaded(sign.pos())) return false;
        if (!(level.getBlockEntity(sign.pos()) instanceof net.minecraft.world.level.block.entity.SignBlockEntity be)) {
            sign = null;
            setDirty();
            return false;
        }
        var text = new net.minecraft.world.level.block.entity.SignText()
                .setMessage(0, Component.literal("Edolas"))
                .setMessage(1, Component.literal("Magic Reserves"))
                .setMessage(2, Component.literal(String.format(Locale.ROOT, "%.2f%%", percent)))
                .setColor(net.minecraft.world.item.DyeColor.LIME).setHasGlowingText(true);
        be.setText(text, true);
        be.setWaxed(true);
        be.setChanged();
        level.sendBlockUpdated(sign.pos(), be.getBlockState(), be.getBlockState(), 3);
        return true;
    }

    public net.minecraft.core.GlobalPos sign() {
        return sign;
    }

    public static boolean showing(ServerPlayer p) {
        return bar != null && bar.getPlayers().contains(p);
    }

    public static void reset() {
        if (bar != null) bar.removeAllPlayers();
        bar = null;
        rates = ReserveRates.DEFAULT;
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        tag.putDouble("percent", percent);
        tag.putBoolean("empty_notified", emptyNotified);
        if (sign != null) net.minecraft.core.GlobalPos.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, sign)
                .result().ifPresent(t -> tag.put("sign", t));
        return tag;
    }

    public static MagicReserves load(CompoundTag tag, Provider registries) {
        var r = new MagicReserves();
        if (tag.contains("percent")) r.percent = ReserveRates.apply(tag.getDouble("percent"), 0);
        r.emptyNotified = tag.getBoolean("empty_notified");
        if (tag.contains("sign")) r.sign = net.minecraft.core.GlobalPos.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("sign"))
                .result().orElse(null);
        return r;
    }
}
