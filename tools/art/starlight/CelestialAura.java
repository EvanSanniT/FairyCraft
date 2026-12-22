import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

// Client only. Call once per visible spirit at world-oriented feet, outside model transforms.
public final class CelestialAura {
 static final String[] IDS={"leo","aquarius","aries","taurus","gemini","cancer","virgo","libra","scorpio","sagittarius","capricorn","pisces","ophiuchus","lyra","pyxis","horologium"};
 static final float[] HEIGHT={2.129f,2.002f,1.438f,2.191f,2.191f,1.065f,2.191f,2.002f,1.377f,2.191f,2.191f,1.502f,2.128f,2.002f,0.752f,1.876f},SPAN={2.129f,2.002f,1.438f,2.191f,2.191f,1.350f,2.191f,2.002f,1.377f,2.191f,2.191f,1.502f,2.128f,2.002f,0.798f,1.876f};
 static int id(String name){
   return switch(name){
      case "leo" -> 0;
      case "aquarius" -> 1;
      case "aries" -> 2;
      case "taurus" -> 3;
      case "gemini" -> 4;
      case "cancer" -> 5;
      case "virgo" -> 6;
      case "libra" -> 7;
      case "scorpio" -> 8;
      case "sagittarius" -> 9;
      case "capricorn" -> 10;
      case "pisces" -> 11;
      case "ophiuchus" -> 12;
      case "lyra" -> 13;
      case "pyxis" -> 14;
      case "horologium" -> 15;
      default -> -1;
   };
 }
 private static final class Textures {
   static final RenderType[] layers=new RenderType[IDS.length];
   static RenderType get(int i){
     if(layers[i]==null)layers[i]=RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath("arcaneguilds","textures/spirit_aura/"+IDS[i]+".png"),false);
     return layers[i];
   }
 }
 public static void draw(PoseStack poses,MultiBufferSource buffers,String name,float age,int seed,float yaw,float pitch,double distanceSquared,float flash,boolean reduced){
   if(name==null||distanceSquared>=1024)return;
   int i=id(name);if(i<0)return;
   emit(poses,buffers.getBuffer(Textures.get(i)),i,age,seed,yaw,pitch,distanceSquared,flash,reduced);
 }
 static void emit(PoseStack ps,VertexConsumer v,int i,float age,int seed,float yaw,float pitch,double d2,float flash,boolean reduced){
   if(d2>=1024)return;
   float h=HEIGHT[i],r=SPAN[i],t=age*.05f+(seed&255)*.43f;
   float fade=Math.clamp((float)((1024-d2)/448),0f,1f);
   float pulse=Math.clamp(flash,0f,1f),wave=(float)Math.sin(t*2);
   boolean near=!reduced&&d2<324;
   ps.pushPose();
   ps.mulPose(Axis.YP.rotationDegrees(-yaw));
   ps.pushPose();
   ps.translate(0,.024,0);
   ps.mulPose(Axis.XP.rotationDegrees(90));
   ps.mulPose(Axis.ZP.rotationDegrees(16*t));
   if(near)quad(ps,v,r*(1.12f+.14f*pulse),fade*(.69f+.21f*pulse),256,0,256);
   ps.popPose();
   ps.pushPose();
   ps.translate(0,h*.555f+.018f*wave,-r*.42f);
   ps.mulPose(Axis.XP.rotationDegrees(pitch));
   quad(ps,v,r*(1.51f+.09f*pulse),fade*(.72f+.09f*wave+.18f*pulse),0,0,256);
   ps.popPose();
   int count=near?10:2;
   for(int j=0;j<count;j++){
     double phase=t*.95+j*2.39996;
     double f=t*.22+j*.381966;f-=Math.floor(f);
     double x=Math.cos(phase)*r*(.57+.04*Math.sin(phase*2));
     double z=Math.sin(phase)*r*.41;
     if(Math.abs(x)<r*.36&&z>0&&f>.4)continue;
     ps.pushPose();ps.translate(x,h*(.06+f*1.1),z);
     ps.mulPose(Axis.XP.rotationDegrees(pitch));
     quad(ps,v,r*(.105f+.048f*(float)Math.sin(phase*3)+.07f*pulse),fade*(float)Math.sin(f*Math.PI),j%3==0?128:0,256,128);
     ps.popPose();
   }
   ps.popPose();
 }
 static void quad(PoseStack ps,VertexConsumer v,float size,float alpha,int u,int w,int length){
   int a=Math.clamp(Math.round(alpha*255),0,255);float b=size*.5f;
   if(a<3)return;
   var p=ps.last();
   vertex(v,p,-b,b,u,w,a);vertex(v,p,-b,-b,u,w+length,a);
   vertex(v,p,b,-b,u+length,w+length,a);vertex(v,p,b,b,u+length,w,a);
 }
 static void vertex(VertexConsumer v,PoseStack.Pose p,float x,float y,int u,int w,int a){
   v.addVertex(p,x,y,0).setColor(255,255,255,a).setUv(u/512f,w/512f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(p,0,0,1);
 }
}
