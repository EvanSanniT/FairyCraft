package com.arcaneguilds.quest.client;

import java.util.List;
import java.util.ArrayList;

/** Paper, ink and leather are the mage menu's, so both read as one book; the map keeps its sea. Logical pixel layout shared by the client and offline art checks. North is negative Z. */
public final class AtlasPage {
    public static final int W=448, H=264;
    static final int PAPER=0xfff4e4c2, INK=0xff2a1d15, LIGHT=0xfff8edcf, BRASS=0xffdfa956,
            SEA=0xff254a50, GREEN=0xff387265, RED=0xff9c412c, MUTED=0xff695537;
    public record Place(String type,String name,int x,int y,int z,String detail) {}
    public record Beast(String id,String name,int kills,int bosses,String hint,String drops) {}
    public interface Pen {
        void rect(int x,int y,int width,int height,int colour);
        void text(String s,int x,int y,int width,int colour);
        void wrap(String s,int x,int y,int width,int lines,int colour);
        /** The creature itself, standing in a box; false where nothing can draw it. */
        default boolean creature(String id,int x,int y,int width,int height) { return false; }
    }
    public List<int[]> links=List.of();
    public List<Place> places=List.of();
    public List<Beast> beasts=List.of();
    public int found,total,seen,bosses,tab,selected,offset;
    private final List<int[]> pins=new ArrayList<>();
    private int rows() { return tab==1 ? beasts.size() : places.size(); }
    public void scroll(int steps) {
        offset=Math.clamp(offset+steps,0,Math.max(0,rows()-10));
    }
    public void select(int index) {
        selected=Math.clamp(index,0,Math.max(0,rows()-1));
        if(selected<offset || selected>=offset+10) offset=Math.max(0,selected-4);
        scroll(0);
    }
    public Place click(int x,int y) {
        if(x<0 || y<0 || x>=W || y>=H) return null;
        if(y<34 && x>=278) {
            tab=x<352?0:1;
            offset=selected=0;
        } else if(x>=296 && y>=66 && y<226 && offset+(y-66)/16<rows()) {
            select(offset+(y-66)/16);
        } else if(x>=296 && y>=230 && y<248) scroll(x<368?-10:10);
        else if(tab==0 && x>=198 && x<282 && y>=217 && y<240 && selected<places.size())
            return places.get(selected);
        else if(tab==0) {
            int closest=100, index=-1;
            for(int i=0;i<pins.size();i++){
                int[] a=pins.get(i);
                int d=(x-a[0])*(x-a[0])+(y-a[1])*(y-a[1]);
                if(d<closest){closest=d;index=i;}
            }
            if(index>=0)select(index);
        }
        return null;
    }
    static void line(Pen p,int x,int y,int u,int v,int c) {
        int length=Math.max(1,Math.max(Math.abs(x-u),Math.abs(y-v)));
        for(int i=0;i<=length;i+=3)p.rect(x+(u-x)*i/length,y+(v-y)*i/length,2,2,c);
    }
    private static int colour(String type) {
        return switch(type){
            case "Event" -> 0xffff754d;
            case "Rail" -> BRASS;
            case "Squad" -> 0xff82e3db;
            case "You" -> 0xffffffff;
            case "Region" -> 0xffadd680;
            default -> 0xffe8d0ac;
        };
    }
    public void draw(Pen p) {
        scroll(0);
        p.rect(0,0,W,H,INK);
        p.rect(3,3,W-6,H-6,BRASS);
        p.rect(4,4,W-8,H-8,PAPER);
        p.rect(5,5,438,31,INK);
        for(int i=0;i<7;i++)p.rect(21-i,12+i*2,2*i+1,2,BRASS);
        p.rect(20,20,3,6,INK);
        p.text("BRIGHTMARCH   /   FIELD JOURNAL",36,16,235,LIGHT);
        for(int i=0;i<2;i++){
            int x=280+i*74;
            if(tab==i)p.rect(x,10,72,21,BRASS);
            p.text(i==0?"ATLAS":"BESTIARY",x+10,17,61,tab==i?INK:LIGHT);
        }
        p.rect(13,44,272,163,INK);
        if(tab==0) map(p); else book(p);
        p.rect(293,45,1,201,0xffbd9e67);
        p.text(tab==0?"DISCOVERIES":"SPECIES",302,46,82,INK);
        int count=tab==0?found:seen, max=tab==0?total:beasts.size();
        p.text(count+"/"+max,391,46,48,RED);
        p.rect(302,58,132,3,0xffc5aa78);
        if(max>0)p.rect(302,58,132*count/max,3,GREEN);
        for(int i=offset;i<Math.min(offset+10,rows());i++){
            int y=66+16*(i-offset);
            boolean pick=i==selected;
            p.rect(300,y,136,15,pick?INK:(i%2==0?LIGHT:PAPER));
            int dot=tab==0?colour(places.get(i).type):beasts.get(i).kills>0?BRASS:0xffbd9e67;
            p.rect(304,y+5,6,6,GREEN);
            p.rect(305,y+6,4,4,dot);
            p.text(tab==0?places.get(i).name:beasts.get(i).name,314,y+4,119,pick?LIGHT:INK);
        }
        p.text("< Prev",302,234,44,INK);
        p.text(rows()==0?"0":(offset+1)+"-"+Math.min(rows(),offset+10),351,234,42,MUTED);
        p.text("Next >",396,234,43,INK);
        p.rect(5,248,438,11,INK);
        p.text(tab==0?"Scroll to browse   /   Select a pin or place   /   Esc to close":"Sight at 16 blocks   /   1 kill: tactics   /   3 kills: loot",14,250,420,LIGHT);
    }

    private void map(Pen p) {
        p.rect(15,46,268,159,SEA);
        for(int x=29;x<280;x+=24)p.rect(x,46,1,159,0xff31575a);
        for(int y=56;y<205;y+=24)p.rect(15,y,268,1,0xff31575a);
        p.text("N",25,52,12,LIGHT);
        for(int i=0;i<6;i++)p.rect(28-i,63+i*2,1+i*2,2,BRASS);
        p.rect(28,71,1,8,LIGHT);
        pins.clear();
        if(places.isEmpty()){p.text("Explore Brightmarch to chart it",44,119,224,LIGHT);return;}
        int x0=Integer.MAX_VALUE,x1=Integer.MIN_VALUE,z0=x0,z1=x1;
        for(var a:places){
            x0=Math.min(x0,a.x);x1=Math.max(x1,a.x);z0=Math.min(z0,a.z);z1=Math.max(z1,a.z);
        }
        double scale=Math.min(225.0/Math.max(100,x1-x0),121.0/Math.max(100,z1-z0));
        for(var a:places){
            int x=151+(int)Math.round((a.x-(x0+x1)*.5)*scale), y=121+(int)Math.round((a.z-(z0+z1)*.5)*scale);
            pins.add(new int[]{x,y});
            if(a.type.equals("Region")){
                for(int i=-6;i<=6;i++){
                    int w=17-i*i/3;
                    p.rect(x-w,y+2*i,2*w,2,0xff477465);
                }
            }
        }
        for(int i=0;i<Math.min(links.size(),pins.size());i++){
            var b=pins.get(i);
            for(int other:links.get(i)){
                if(other<0 || other>=pins.size()) continue;
                var a=pins.get(other);
                line(p,a[0],a[1],b[0],b[1],BRASS);
            }
        }
        for(int i=0;i<places.size();i++)if(i!=selected)marker(p,i,false);
        if(selected>=places.size())select(0);
        marker(p,selected,true);
        Place a=places.get(selected);
        int[] pin=pins.get(selected);
        int label=Math.clamp(pin[0]-44,17,174);
        int y=pin[1]<80?pin[1]+10:pin[1]-22;
        p.rect(label,y,106,14,INK);
        p.text(a.name,label+4,y+3,99,LIGHT);
        p.text("Rail",23,193,33,BRASS);
        p.text("Event",67,193,37,colour("Event"));
        p.text("Squad",115,193,44,colour("Squad"));
        p.text("Survey",165,193,48,colour("Region"));
        p.text("You",244,193,26,LIGHT);
        p.rect(13,214,272,29,LIGHT);
        p.text(a.type+"  /  "+a.x+", "+a.z,19,219,167,INK);
        p.text(a.detail.replace("|","  "),19,231,173,MUTED);
        p.rect(198,217,84,23,GREEN);
        p.text("Pin on map",210,225,70,LIGHT);
    }
    private void marker(Pen p,int i,boolean pick) {
        int[] b=pins.get(i);
        int x=b[0],y=b[1],r=pick?6:3;
        if(pick)p.rect(x-8,y-8,17,17,INK);
        for(int k=-r;k<=r;k++){
            int w=r-Math.abs(k);
            p.rect(x-w,y+k,2*w+1,1,colour(places.get(i).type));
        }
        if(pick)p.rect(x-2,y-2,5,5,INK);
    }
    private void book(Pen p) {
        p.rect(15,46,268,159,LIGHT);
        if(beasts.isEmpty())return;
        Beast b=beasts.get(selected);
        p.rect(15,46,268,35,SEA);
        for(int i=-9;i<=9;i++)p.rect(34-9+Math.abs(i),63+i,19-2*Math.abs(i),1,BRASS);
        p.text("#"+(selected+1)+"   "+b.name,53,59,218,LIGHT);
        p.text("DEFEATED   "+b.kills+"      /      LORDS   "+b.bosses,25,90,180,RED);
        p.rect(207,86,70,112,PAPER);
        if(b.id.isBlank()||!p.creature(b.id,207,86,70,112)){
            p.text("?",239,138,20,MUTED);
        }
        p.text("TACTICS",25,111,230,GREEN);
        p.wrap(b.hint.isBlank()?"Defeat this creature to learn its tactics.":b.hint,25,124,176,3,INK);
        p.text("DROPS",25,158,230,GREEN);
        p.wrap(b.drops.isBlank()?"Defeat three to reveal drops.":b.drops,25,171,176,3,INK);
        p.text("Wild Lords defeated   /   "+bosses,17,216,260,INK);
        p.text("Master every species for Master Tracker",17,232,265,MUTED);
    }
}
