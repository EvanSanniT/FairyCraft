package com.arcaneguilds.quest;

import com.arcaneguilds.magic.ArmourUpgrades.Family;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/**
 * The breakable parts of a boss (Evan, Dec 27: rematches should be "more entertaining but also engaging"). Every part
 * weakens its boss in its own way when it breaks and drops its own material, so what a mage aims at decides both how the
 * fight goes and what they take home.
 */
public final class BossParts {
    private BossParts() {}

    /** What the boss loses with a part. */
    public enum Effect {
        /** Its hits are a fifth lighter. */
        WEAKER("Its attacks are weaker now."),
        /** Its big attacks come more slowly. */
        SLOWER("Its big attacks come more slowly now."),
        /** Everything hurts it a fifth more. */
        EXPOSED("Everything hurts it more now."),
        /** It can't leap after anybody. */
        GROUNDED("It can't leap after you any more.");

        public final String tells;

        Effect(String tells) {
            this.tells = tells;
        }
    }

    /**
     * @param side  where the part sits, to the boss's right, as a share of its width
     * @param up    how high, as a share of its height
     * @param front how far forward, as a share of its width; negative is on its back, and only somebody behind it can hit that
     * @param reach how close to the part one has to aim, as a share of the boss's height
     * @param share the share of the boss's health the part stands
     * @param core  whether it holds the rare material
     */
    public record Part(String id, String title, double side, double up, double front, double reach, double share,
                       Effect effect, boolean core) {
        /** Where the part is now, given where the boss stands and faces. */
        public Vec3 at(Vec3 feet, double width, double height, float bodyYaw) {
            double a = Math.toRadians(bodyYaw), fx = -Math.sin(a), fz = Math.cos(a);
            return new Vec3(feet.x + (fx * front - fz * side) * width, feet.y + up * height, feet.z + (fz * front + fx * side) * width);
        }
    }

    /** One boss: the material family it feeds, the look of the foe that has the parts, and the parts. */
    public record Boss(Family family, String look, List<Part> parts) {}

    private static final Map<String, Boss> BOSSES = Map.of(
            "hakobe/the_ape_king", new Boss(Family.HIDE, "hakobe_ape_king", List.of(
                    new Part("fist", "Crushing Fist", .62, .42, .3, .24, .14, Effect.WEAKER, false),
                    new Part("crown", "Ice Crown", 0, 1.0, .25, .2, .16, Effect.EXPOSED, true))),
            "eisenwald/reaper_of_eisenwald", new Boss(Family.THREAD, "storm_reaper", List.of(
                    new Part("scythe", "Scythe Arm", .75, .55, .25, .24, .14, Effect.SLOWER, false),
                    new Part("cloak", "Storm Cloak", 0, .6, -.45, .3, .14, Effect.GROUNDED, true))),
            "phantom_lord/phantom_lord_master", new Boss(Family.STEEL, "phantom_lord_master", List.of(
                    new Part("staff", "Magic Staff", .75, .55, .25, .24, .14, Effect.SLOWER, false),
                    new Part("medal", "Wizard Saint Medal", 0, .7, .4, .17, .15, Effect.EXPOSED, true))));

    /** The boss of {@code questId}, or null when it has no parts yet. */
    public static Boss of(String questId) {
        return BOSSES.get(questId);
    }

    public static Map<String, Boss> all() {
        return BOSSES;
    }

    /** Which part somebody at {@code eye} looking along {@code look} aims at, or -1 for the body. */
    public static int aimed(Boss boss, boolean[] broken, LivingEntity foe, Vec3 eye, Vec3 look) {
        return aimed(boss, broken, foe.position(), foe.getBbWidth(), foe.getBbHeight(), foe.yBodyRot, eye, look);
    }

    static int aimed(Boss boss, boolean[] broken, Vec3 feet, double width, double height, float yaw, Vec3 eye, Vec3 look) {
        int best = -1;
        double closest = 1;
        Vec3 dir = look.normalize();
        for (int i = 0; i < boss.parts().size(); i++) {
            if (broken[i]) continue;
            var part = boss.parts().get(i);
            Vec3 at = part.at(feet, width, height, yaw), to = at.subtract(eye);
            double along = to.dot(dir);
            if (along <= 0) continue;
            // a part on the far side is hidden behind the body
            Vec3 middle = feet.add(0, part.up() * height, 0);
            if (part.front() < 0 && at.subtract(middle).multiply(1, 0, 1).dot(eye.subtract(middle).multiply(1, 0, 1)) <= 0) continue;
            double off = to.subtract(dir.scale(along)).length() / Math.max(.45, part.reach() * height);
            if (off < closest) {
                closest = off;
                best = i;
            }
        }
        return best;
    }
}
