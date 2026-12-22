import net.minecraft.client.model.geom.ModelPart;

// Call after resetting poses and applying normal walk, before render. Age in ticks.
// cast is a normalized 0..1 one-shot supplied by client move synchronization.
public final class CelestialPose {
 public static void apply(ModelPart root,String id,float age,float cast){
  float pulse=(float)Math.sin(Math.PI*Math.clamp(cast,0f,1f));
  float wave=(float)Math.sin(age*.1);
  switch(id){
   case "leo" -> root.getChild("right_arm").xRot-=1.55f*pulse;
   case "aquarius" -> root.getChild("urn").xRot-=.9f*pulse;
   case "aries" -> root.getChild("bag").zRot=.1f*wave+.35f*pulse;
   case "taurus" -> {for(String p:new String[]{"hammer","right_arm"})root.getChild(p).xRot-=1.65f*pulse;}
   case "gemini" -> root.getChild("mirror").yRot=.25f*wave+6.283f*pulse;
   case "cancer" -> root.getChild("claw1").xRot-=.7f*pulse;
   case "virgo" -> root.getChild("seed").y-=.5f*wave+3*pulse;
   case "libra" -> {for(int i:new int[]{-1,1})root.getChild("scale"+i).y+=i*wave*(1-pulse);}
   case "scorpio" -> {root.getChild("stinger").zRot=.15f*wave;root.getChild("stinger").y+=2*pulse;}
   case "sagittarius" -> root.getChild("bow").y-=2*pulse;
   case "capricorn" -> root.getChild("sextant").zRot=.12f*wave+.4f*pulse;
   case "pisces" -> {for(int i:new int[]{-1,1}){var f=root.getChild("fish"+i);f.yRot=age*.04f;f.y+=i*wave;f.zRot=.18f*pulse;}}
   case "ophiuchus" -> root.getChild("snake").yRot=.18f*wave+.85f*pulse;
   case "lyra" -> root.getChild("lyre").zRot=.1f*wave+.24f*pulse;
   case "pyxis" -> root.getChild("needle").yRot=age*.05f+3.14f*pulse;
   case "horologium" -> root.getChild("pendulum").zRot=.32f*wave*(1-pulse);
  }
 }
}
