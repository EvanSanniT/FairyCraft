import com.mojang.blaze3d.vertex.*;
public final class AuraCheck implements VertexConsumer {
 int vertices;
 public VertexConsumer addVertex(float x,float y,float z){if(!Float.isFinite(x+y+z))throw new AssertionError();vertices++;return this;}
 public VertexConsumer setColor(int r,int g,int b,int a){if(a<0||a>255)throw new AssertionError();return this;}
 public VertexConsumer setUv(float u,float v){if(u<0||u>1||v<0||v>1)throw new AssertionError();return this;}
 public VertexConsumer setUv1(int i,int j){return this;}
 public VertexConsumer setUv2(int i,int j){return this;}
 public VertexConsumer setNormal(float x,float y,float z){return this;}
 public static void main(String[] args){
 int samples=0;
 for(String name:CelestialModels.IDS){
 int id=CelestialAura.id(name);if(id<0)throw new AssertionError();
 for(int t=0;t<120;t++)for(int d:new int[]{0,324,625,1024})for(boolean reduced:new boolean[]{true,false}){
 var ps=new PoseStack();var out=new AuraCheck();
 CelestialAura.emit(ps,out,id,t,id,t*3,t-60,d,t==30?1:0,reduced);
 int max=d==1024?0:reduced||d>=324?12:48;
 if(!ps.clear()||out.vertices>max||out.vertices%4!=0||(d<1024&&out.vertices==0))throw new AssertionError(name);
 samples++;
 }
 }
 System.out.println("Aura samples OK "+samples);
 }
}
