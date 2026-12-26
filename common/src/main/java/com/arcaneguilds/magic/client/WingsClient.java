package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Wings;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.phys.Vec3;

/**
 * The local player's side of winged flight (see {@link Wings}). Jump again in the air to spread
 * the wings and glide lying flat. With Satan Soul, hold forward to beat them towards where you look
 * and hold jump to climb; Animal Soul: Bird (a movement form) only glides. The game's own glide
 * handles steering, turning and landing.
 */
final class WingsClient {
    private WingsClient() {}

    /** Top wing-driven speed in blocks a tick (a firework-boosted elytra reaches about 1.5). */
    static final double CRUISE = 1.1;
    /** How hard each beat pulls towards cruise speed, and the lift of a climbing beat. */
    static final double PULL = .06, CLIMB = .05;
    /** The same while an Exceed rushes: it is at full speed within half a second. */
    static final double RUSH_PULL = .3;

    private static boolean jumpWas;

    static void init() {
        // Step 2.18: Animal Soul: Bird (a movement form) flies on the same wings, for the local player.
        Wings.client(p -> LedgerEffects.hasWings(p.getId())
                || LedgerEffects.hasBird(p.getId())
                || LedgerEffects.hasExceedFlight(p.getId())
                || (p == Minecraft.getInstance().player
                        && ("glide".equals(ClientPayloads.state.getString("travel"))
                                || ClientPayloads.state.getString("travel").startsWith("exceed:"))));
    }

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        boolean jump = mc.options.keyJump.isDown();
        if (jump && !jumpWas && mc.screen == null && Wings.canTakeOff(p) && p.tryToStartFallFlying())
            p.connection.send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        jumpWas = jump;
        if (!p.isFallFlying() || !Wings.active(p)) return;
        // Evan (Dec 11): movement forms glide, they don't fly. The bird's wings only open a glide: no
        // wing-beat thrust and no climbing. Partial forms glide too; only full transformations fly (Evan, Dec 11).
        if (!LedgerEffects.hasFlight(p.getId()) && !LedgerEffects.hasExceedFlight(p.getId())
                && !(p == mc.player && ClientPayloads.state.getString("travel").startsWith("exceed:"))) return;
        Vec3 v = p.getDeltaMovement();
        boolean exceed = LedgerEffects.hasExceedFlight(p.getId())
                || (p == mc.player && ClientPayloads.state.getString("travel").startsWith("exceed:"));
        double cruise = exceed && p == mc.player ? com.arcaneguilds.magic.Exceeds.cruise(
                ClientPayloads.state.getInt("level"), ClientPayloads.state.getInt("prestige")) : CRUISE;
        boolean rush = exceed && p == mc.player && ClientPayloads.state.getInt("exceed_rush") > 0;
        if (rush) cruise = com.arcaneguilds.magic.Exceeds.RUSH_SPEED;
        if (rush || p.input.forwardImpulse > 0) {
            Vec3 look = p.getLookAngle();
            v = v.add(look.scale(cruise).subtract(v).scale(rush ? RUSH_PULL : PULL)).add(look.scale(PULL * .5 * cruise / CRUISE));
        }
        // An Exceed never outruns its cruise speed for long, dives included; after a rush it slows down softly.
        if (exceed && v.length() > cruise * 1.15) v = v.scale(Math.max(cruise * 1.15 / v.length(), .93));
        if (jump) v = v.add(0, CLIMB, 0);
        p.setDeltaMovement(v);
    }

    /** Whether a player is flying on wings now: the form layer beats them hard while it is. */
    static boolean flying(net.minecraft.world.entity.player.Player p) {
        return p.isFallFlying();
    }
}
