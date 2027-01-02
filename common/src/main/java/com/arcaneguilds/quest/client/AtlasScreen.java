package com.arcaneguilds.quest.client;

import com.arcaneguilds.magic.client.ClientPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;

public final class AtlasScreen extends Screen {
    private final AtlasPage page = new AtlasPage();
    private int ticks;
    private AtlasScreen() { super(Component.literal("Brightmarch Field Journal")); }

    public static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (t.getBoolean("open")) mc.setScreen(new AtlasScreen());
        if (!(mc.screen instanceof AtlasScreen screen)) return;
        var page = screen.page;
        page.found = t.getInt("found");
        page.total = t.getInt("total");
        var list = new ArrayList<AtlasPage.Place>();
        page.links = new ArrayList<>();
        for (var tag : t.getList("points", 10)) {
            var row = (CompoundTag) tag;
            page.links.add(row.getIntArray("links"));
            var at = BlockPos.of(row.getLong("pos"));
            list.add(new AtlasPage.Place(row.getString("kind"), row.getString("name"),
                    at.getX(), at.getY(), at.getZ(), row.getString("detail")));
        }
        if (page.tab == 0 && page.selected < page.places.size()) {
            var prior = page.places.get(page.selected);
            page.selected = 0;
            for (int i = 0; i < list.size(); i++)
                if (list.get(i).type().equals(prior.type()) && list.get(i).name().equals(prior.name())) {
                    page.selected = i;
                    break;
                }
        }
        page.places = list;
        if (t.contains("book")) {
            var book = t.getCompound("book");
            page.seen = book.getInt("seen");
            page.bosses = book.getInt("bosses");
            var entries = new ArrayList<AtlasPage.Beast>();
            for (var tag : book.getList("entries", 10)) {
                var row = (CompoundTag) tag;
                entries.add(new AtlasPage.Beast(row.getString("id"), row.getString("name"), row.getInt("kills"), row.getInt("bosses"),
                        row.getString("hint"), row.getString("drops")));
            }
            page.beasts = entries;
        }
    }

    private String shownId = "";
    private net.minecraft.world.entity.LivingEntity shown;

    /** A creature for the page, never added to the world. */
    private net.minecraft.world.entity.LivingEntity creature(String id) {
        if (id.equals(shownId)) return shown;
        shownId = id;
        shown = net.minecraft.world.entity.EntityType.byString("arcaneguilds:" + id)
                .map(t -> t.create(minecraft.level) instanceof net.minecraft.world.entity.LivingEntity e ? e : null).orElse(null);
        return shown;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() {
        if (++ticks % 40 == 0 && page.tab == 0) ClientPayloads.intent("atlas_refresh", "");
    }
    private float scale() { return Math.min((width-6f)/AtlasPage.W, (height-6f)/AtlasPage.H); }
    @Override public void render(GuiGraphics g, int mx, int my, float dt) {
        float s = scale();
        g.fill(0,0,width,height,0x8809161c);
        g.pose().pushPose();
        g.pose().translate((width-AtlasPage.W*s)/2,(height-AtlasPage.H*s)/2,0);
        g.pose().scale(s,s,1);
        page.draw(new AtlasPage.Pen() {
            public void rect(int x,int y,int w,int h,int c) { g.fill(x,y,x+w,y+h,c); }
            public void text(String str,int x,int y,int w,int c) {
                g.drawString(font,font.plainSubstrByWidth(str,w),x,y,c,false);
            }
            public boolean creature(String id,int x,int y,int w,int h) {
                var beast = AtlasScreen.this.creature(id);
                if (beast == null) return false;
                float fit = Math.min((w - 10) / Math.max(.4f, beast.getBbWidth() * (beast.getBbWidth() > 1.2f ? 1.5f : 2.2f)), (h - 14) / Math.max(.4f, beast.getBbHeight() * 1.15f));
                beast.yBodyRot = beast.yBodyRotO = beast.yHeadRot = beast.yHeadRotO = 180 + 28 + 12 * (float) Math.sin(ticks * .05);
                beast.setXRot(0);
                beast.tickCount = ticks;
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, x + w / 2f, y + h - 8, Math.min(fit, 40),
                        new org.joml.Vector3f(), new org.joml.Quaternionf().rotateZ((float) Math.PI), null, beast);
                return true;
            }
            public void wrap(String str,int x,int y,int w,int lines,int c) {
                for (var line : font.split(Component.literal(str),w)) {
                    if (lines-- == 0) break;
                    g.drawString(font,line,x,y,c,false);
                    y+=10;
                }
            }
        });
        g.pose().popPose();
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        page.scroll(-(int)Math.signum(dy));
        return true;
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (button != 0) return false;
        var a = page.click((int)((x-width*.5)/scale()+AtlasPage.W*.5),(int)((y-height*.5)/scale()+AtlasPage.H*.5));
        if (a != null) {
            String name = a.name().replace(':',' ').trim();
            minecraft.gui.getChat().addMessage(Component.literal("xaero-waypoint:"+name+":"+
                    (name.isEmpty()?"A":name.substring(0,1))+":"+a.x()+":"+a.y()+":"+a.z()+":6:false:0:Internal-overworld-waypoints"));
            minecraft.gui.getChat().addMessage(Component.literal(name+"  /  "+a.x()+" "+a.y()+" "+a.z()));
            onClose();
        }
        return true;
    }
}
