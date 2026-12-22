public class Check { public static void main(String[] args) {
 for(String name:CelestialModels.IDS){
 var root=CelestialModels.layer(name).bakeRoot();
 for(int i=0;i<=20;i++){root.getAllParts().forEach(p->p.resetPose());CelestialPose.apply(root,name,i,i/20f);}
 System.out.println(name+" "+root.getAllParts().filter(p->!p.isEmpty()).count()+" parts");
 }
}}