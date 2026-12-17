package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.Set;

/**
 * E3.4: the Royal Army's own shape, built in {@code tools/art/edolas/make_mobs.py} (see {@link EdolasMobMeshes#army}):
 * the humanoid frame plus a crested helm with cheek guards and a nose guard, a gorget, breast and back plates, a
 * belt with a pouch, a tabard, a cape, two-tier pauldrons, vambraces and greaves. Each rank shows its own pieces:
 * soldiers a blue crest, lancers a tall white plume, riflemen a field cap with goggles, Fairy Hunters a closed
 * visor and horns. Riflemen raise the rifle to the shoulder and lancers couch the lance while they have a target.
 */
public class ArmyModel extends HumanoidModel<RoyalSoldier> {
    /** Parts each rank hides; make_mobs.py's HIDDEN table hides the same ones in its previews. */
    static final Map<RoyalSoldier.Rank, Set<String>> HIDDEN = Map.of(
            RoyalSoldier.Rank.SOLDIER, Set.of("visor", "brim", "goggles", "crest_lancer", "horn_l", "horn_r"),
            RoyalSoldier.Rank.LANCER, Set.of("visor", "brim", "goggles", "crest_soldier", "horn_l", "horn_r", "pouch"),
            RoyalSoldier.Rank.RIFLEMAN, Set.of("visor", "nose", "cheek_l", "cheek_r", "crest_soldier", "crest_lancer", "horn_l", "horn_r"),
            RoyalSoldier.Rank.HUNTER, Set.of("brim", "goggles", "nose", "crest_lancer", "pouch"),
            RoyalSoldier.Rank.ROSE_CAPTAIN, Set.of("visor", "brim", "goggles", "nose", "crest_soldier", "horn_l", "horn_r"),
            RoyalSoldier.Rank.CONDUCTOR, Set.of("visor", "goggles", "nose", "cheek_l", "cheek_r", "crest_soldier", "crest_lancer", "horn_l", "horn_r", "pouch"),
            RoyalSoldier.Rank.CHIEF_OF_STAFF, Set.of("visor", "brim", "nose", "crest_lancer", "horn_l", "horn_r"),
            RoyalSoldier.Rank.PANTHER_CAPTAIN, Set.of("visor", "brim", "goggles", "nose", "crest_soldier", "crest_lancer", "pouch"),
            RoyalSoldier.Rank.LEGION_HUNTER, Set.of("brim", "goggles", "nose", "crest_lancer", "pouch"));

    private final ModelPart cape;
    private final Map<String, ModelPart> optional;

    public ArmyModel(ModelPart root) {
        super(root);
        cape = body.getChild("cape");
        optional = Map.ofEntries(
                Map.entry("visor", head.getChild("visor")), Map.entry("brim", head.getChild("brim")),
                Map.entry("goggles", head.getChild("goggles")), Map.entry("nose", head.getChild("nose")),
                Map.entry("cheek_l", head.getChild("cheek_l")), Map.entry("cheek_r", head.getChild("cheek_r")),
                Map.entry("crest_soldier", head.getChild("crest_soldier")), Map.entry("crest_lancer", head.getChild("crest_lancer")),
                Map.entry("horn_l", head.getChild("horn_l")), Map.entry("horn_r", head.getChild("horn_r")),
                Map.entry("pouch", body.getChild("pouch")));
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.army();
    }

    @Override
    public void setupAnim(RoyalSoldier e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbAmount, age, headYaw, headPitch);
        Set<String> hidden = HIDDEN.get(e.rank());
        optional.forEach((name, part) -> part.visible = !hidden.contains(name));
        cape.xRot = 0.06f + Math.min(1, limbAmount) * 0.55f + Mth.sin(age * 0.09f) * 0.03f;
        if (!e.isAggressive()) return;
        switch (e.rank()) {
            case RIFLEMAN -> {
                rightArm.xRot = -Mth.HALF_PI + head.xRot;
                rightArm.yRot = -0.1f + head.yRot;
                leftArm.xRot = -Mth.HALF_PI + head.xRot;
                leftArm.yRot = 0.55f + head.yRot;
            }
            case LANCER, LEGION_HUNTER -> {
                rightArm.xRot = -1.1f + Mth.sin(attackTime * Mth.PI) * -0.6f;
                rightArm.yRot = 0.2f;
            }
            default -> {}
        }
    }
}
