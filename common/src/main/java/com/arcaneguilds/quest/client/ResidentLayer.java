package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestNpc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Pixel-sized pieces follow the head and jacket independently. Negative Z faces the viewer. */
final class ResidentLayer extends RenderLayer<QuestNpc, PlayerModel<QuestNpc>> {
    ResidentLayer(RenderLayerParent<QuestNpc, PlayerModel<QuestNpc>> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, QuestNpc npc,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (StorySkinPack.hideResidentLayer(npc.person())) return;
        var look = ResidentLooks.ALL.get(npc.person());
        if (look == null || npc.isInvisible()) return;
        var pen = new Pieces(pose, buffers.getBuffer(RenderType.entitySolid(StoryMageRenderer.WHITE)), light);
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        pen.head(look);
        pose.popPose();
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pen.outfit(look);
        pose.popPose();
    }

    private record Pieces(PoseStack pose, VertexConsumer vc, int light) {
        private static final int GOLD = 0xEDBB62, LINEN = 0xFFF0D7, INK = 0x302837;

        void box(int rgb, float x, float y, float z, float w, float h, float d) {
            StoryMageRenderer.ExtraLayer.box(pose, vc, light, x/16, y/16, z/16, (x+w)/16, (y+h)/16, (z+d)/16,
                    rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255);
        }

        static int shade(int c) { return (c & 0xFEFEFE) >> 1; }

        void head(ResidentLooks look) {
            int hair = look.colour(), low = shade(hair), fabric = look.cloth();
            box(hair, -4.3f,-8.4f,-4.35f, 8.6f,2,8.65f);
            box(low, -4.25f,-6.45f,3.6f, 8.5f,5.8f,.7f);
            for (int side : new int[]{-1,1}) {
                box(hair, side < 0 ? -4.35f : 3.75f,-6.5f,-4.15f, .6f,3.4f,8.35f);
            }
            switch (look.hair()) {
                case CROP, CREST -> {
                    box(hair,-3,-9,-3, 3,1,4);
                    box(hair,1,-6.5f,-4.4f, 2,1.1f,.7f);
                    if (look.hair() == ResidentLooks.Hair.CREST) {
                        box(low,-1.6f,-10,-3, 3.2f,2,7);
                        box(hair,-1,-11,-2, 2,1,4);
                    }
                }
                case SWEEP, BOB, MANE -> {
                    box(hair,-4,-6.6f,-4.55f, 5,1,.8f);
                    box(hair,-3,-5.6f,-4.5f, 1,1,.6f);
                    if (look.hair() != ResidentLooks.Hair.SWEEP) {
                        int length = look.hair() == ResidentLooks.Hair.MANE ? 10 : 6;
                        box(hair,-4.6f,-6,3.5f, 9.2f,length,1.3f);
                        box(hair,-4.6f,-6,-3.9f, 1,length,7.5f);
                        box(hair,3.6f,-6,-3.9f, 1,length,7.5f);
                    }
                }
                case BRAID, BUN -> {
                    box(hair,-2,-9,3, 4,3.5f,3);
                    box(GOLD,-2.1f,-6.8f,4.3f, 4.2f,.65f,1.9f);
                    if (look.hair() == ResidentLooks.Hair.BRAID) {
                        for (int i = 0; i < 5; i++)
                            box(i%2 == 0 ? hair : low, -1.4f + (i%2)*.6f,-5.5f+i*2,4.5f, 2.4f,2,2);
                        box(fabric,-1,4.5f,4.6f, 2,1,1.8f);
                    }
                }
                case BEARD -> {
                    box(hair,-3,-1.8f,-4.5f, 6,2.3f,1);
                    box(hair,-2,.5f,-4.4f, 4,1.7f,1.3f);
                    box(low,-1,2.2f,-4.2f, 2,1,1);
                }
                case CAP -> {
                    box(fabric,-4.6f,-9.5f,-4.55f, 9.2f,3,9.1f);
                    box(shade(fabric),-4.6f,-6.6f,-6, 9.2f,.7f,3);
                    box(GOLD,-.75f,-8.6f,-4.8f, 1.5f,1.5f,.4f);
                }
                case WRAP -> {
                    box(fabric,-4.6f,-7.6f,-4.55f, 9.2f,1.8f,9.1f);
                    box(shade(fabric),3.7f,-6.6f,2, 1.6f,5,2);
                }
                case SPECS, GOGGLES -> {
                    boolean goggles = look.hair() == ResidentLooks.Hair.GOGGLES;
                    if (goggles) {
                        float y = -7.6f;
                        box(INK, -4.3f, y + .85f, -4.45f, 8.6f, .4f, .5f);
                        for (int x : new int[]{-3, 1}) {
                            box(GOLD, x - .3f, y, -4.8f, 2.6f, 2.5f, 1);
                            box(0x40818C, x, y + .25f, -5, 2, 2, .5f);
                        }
                    } else {
                        // Crisp open frames around the eye row (-4..-3) so brows above and pupils inside read clearly.
                        float top = -4.25f, bot = -2.75f, t = .2f;
                        box(INK, -.85f, -3.7f, -4.65f, 1.7f, t, .45f);                 // nose bridge
                        box(INK, -4.35f, -3.95f, -4.35f, 1.25f, t, .45f);              // left temple
                        box(INK, 3.1f, -3.95f, -4.35f, 1.25f, t, .45f);                // right temple
                        for (float lx : new float[]{-3.15f, .85f}) {
                            box(INK, lx, top, -4.65f, 2.3f, t, .45f);                  // top rim
                            box(INK, lx, bot, -4.65f, 2.3f, t, .45f);                  // bottom rim
                            box(INK, lx, top, -4.65f, t, bot - top + t, .45f);         // outer rim
                            box(INK, lx + 2.1f, top, -4.65f, t, bot - top + t, .45f);  // inner rim
                        }
                    }
                }
            }
        }

        void outfit(ResidentLooks look) {
            int c = look.cloth(), trim = shade(c);
            switch (look.dress()) {
                case COAT, VEST -> {
                    int length = look.dress() == ResidentLooks.Dress.COAT ? 14 : 9;
                    box(c,-4.35f,0,-2.65f, 3.2f,length,5.3f);
                    box(c,1.15f,0,-2.65f, 3.2f,length,5.3f);
                    for (int i=0;i<3;i++) box(GOLD,1.4f,2+i*2,-2.9f, .65f,.65f,.35f);
                }
                case SCARF -> {
                    box(c,-4.6f,-.2f,-3, 9.2f,2.5f,6);
                    box(c,1,2,-3.15f, 2.4f,6,1);
                    box(LINEN,.9f,6.6f,-3.3f, 2.6f,.7f,1.2f);
                }
                case APRON -> {
                    box(c,-2.5f,1,-2.4f, 5,6,.5f);
                    box(c,-4.1f,7,-2.8f, 8.2f,7,.6f);
                    box(trim,-2,9,-3, 4,2.5f,.4f);
                }
                case MANTLE, LEAVES -> {
                    box(c,-5.5f,-.5f,-2.85f, 11,3,5.7f);
                    for (int x=-4;x<=4;x+=2) box(x%4==0 ? trim : c,x-.8f,2,-2.9f, 1.6f,3-Math.abs(x)*.4f,.75f);
                    box(look.dress()==ResidentLooks.Dress.LEAVES ? 0xA9CA64 : GOLD,-.75f,1,-3.2f, 1.5f,1.5f,.5f);
                }
                case STOLE -> {
                    for (int x : new int[]{-4,2}) {
                        box(c,x,0,-2.8f, 2,14,.7f);
                        box(GOLD,x,12,-3, 2,.8f,1);
                    }
                }
                case STRAP, MEDAL -> {
                    for (int i=0;i<7;i++) box(c,-4+i,i,-2.7f, 2,1.1f,.65f);
                    if (look.dress()==ResidentLooks.Dress.MEDAL) box(GOLD,1,5,-3, 2,2,.55f);
                    else box(trim,1.5f,6,-3.6f, 3,3,1.5f);
                }
                case KEY, CLOCK -> {
                    box(c,-3,0,-2.45f, 6,7,.5f);
                    box(GOLD,-1.5f,1,-2.85f, 3,3,.55f);
                    box(INK,-.9f,1.6f,-3, 1.8f,1.8f,.25f);
                    if (look.dress()==ResidentLooks.Dress.KEY) {
                        box(GOLD,-.4f,4,-2.9f, .8f,3,.55f);
                        box(GOLD,.4f,6,-2.9f, 1,1,.55f);
                    } else {
                        box(LINEN,-.2f,1.7f,-3.2f, .4f,1,.25f);
                        box(LINEN,0,2.5f,-3.2f, .8f,.35f,.25f);
                    }
                }
                case RAGS -> {
                    box(c,-4,0,-2.6f, 8,3,.6f);
                    box(c,-4,3,-2.6f, 3,4,.6f);
                    box(trim,1,3,-2.6f, 1.5f,2,.6f);
                }
            }
        }
    }
}
