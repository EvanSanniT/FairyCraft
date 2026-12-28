import java.awt.image.BufferedImage; import java.io.File; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** Paints the ad hero's skin: an original mage of the Ember Fox Hall. */
public class Skin {
 static BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB); static Random rnd = new Random(7);
 static final int SKIN=0xE8B48C, SKIN2=0xD49A72, HAIR=0x1E1A24, HAIR2=0x2E2838, EMB=0xFF7A1E, EMB2=0xFFB03A, COAT=0x2B2D38, COAT2=0x363947, GOLD=0xE8B53A, RED=0xA62A24, SASH=0x1FA39A, SASH2=0x17807A, WHITE=0xF3EDE0, BOOT=0x4A2E20, BOOT2=0x5E3B29, PANT=0x23222B;
 static void p(int x,int y,int c){ im.setRGB(x,y,0xFF000000|c); }
 static void r(int x,int y,int w,int h,int a,int b){ for(int j=0;j<h;j++)for(int i=0;i<w;i++)p(x+i,y+j,rnd.nextInt(4)==0?b:a); }
 static int shade(int c,double k){ int r=(int)Math.min(255,(c>>16&255)*k),g=(int)Math.min(255,(c>>8&255)*k),b=(int)Math.min(255,(c&255)*k); return r<<16|g<<8|b; }
 public static void main(String[] a) throws Exception {
  // head: base
  r(8,0,8,8,HAIR,HAIR2); r(16,0,8,8,SKIN2,SKIN2); r(0,8,32,8,HAIR,HAIR2);
  r(8,8,8,8,SKIN,SKIN); for(int i=8;i<16;i++){p(i,8,HAIR);p(i,9,HAIR2);} for(int x: new int[]{8,10,11,13,15}) p(x,10,HAIR); p(12,10,EMB);
  p(9,12,0xFFFFFF);p(10,12,0xF0901C);p(13,12,0xF0901C);p(14,12,0xFFFFFF);p(9,11,HAIR);p(10,11,HAIR);p(13,11,HAIR);p(14,11,HAIR); p(11,14,SKIN2);p(12,14,0xB06A50);p(13,14,0xB06A50); p(8,13,SKIN2);p(15,13,SKIN2);
  for(int y=11;y<16;y++){ p(6,y,SKIN);p(7,y,SKIN);p(16,y,SKIN);p(17,y,SKIN);} p(6,12,SKIN2);p(17,12,SKIN2); p(17,13,GOLD);p(6,13,GOLD);
  // hair layer: spikes with ember tips
  for(int y=0;y<8;y++)for(int x=40;x<48;x++) if((x*3+y*5)%4!=0) p(x,y,(x+y)%5==0?EMB:HAIR);
  for(int x=32;x<64;x++){ int n=new int[]{3,5,2,4,6,3,5,4}[(x*5+x/8)%8]; if(x>=40&&x<48) n=new int[]{4,2,3,1,2,3,2,5}[x-40]; for(int y=0;y<n;y++) p(x,8+y,y==n-1?EMB2:y==n-2?EMB:HAIR2); }
  // body: coat open over a white shirt with a red under-collar, sash
  r(16,16,24,16,COAT,COAT2); for(int y=20;y<32;y++){ p(23,y,WHITE);p(24,y,WHITE); p(22,y,GOLD);p(25,y,GOLD);} p(23,20,SKIN);p(24,20,SKIN);p(23,21,SKIN2);
  for(int x=16;x<40;x++){ p(x,20,x>=20&&x<28&&(x==23||x==24)?SKIN:RED); p(x,27,SASH);p(x,28,SASH2);} p(21,29,SASH);p(21,30,SASH2);p(21,31,SASH);
  int[] fox={0,0,1,0,0,1,0,0, 0,0,1,1,1,1,0,0, 0,1,1,2,2,1,1,0, 0,0,1,1,1,1,0,0, 0,0,0,1,1,0,0,0}; for(int i=0;i<40;i++) if(fox[i]>0) p(32+i%8,21+i/8,fox[i]==2?GOLD:EMB);
  // coat tails over the legs
  for(int x=0;x<16;x++) for(int y=36;y<42;y++) if(!(x>=4&&x<8&&x>5)) p(x,y,y==41?GOLD:COAT2);
  // arms
  for(int[] o: new int[][]{{40,16},{32,48}}){ r(o[0],o[1],16,16,COAT,COAT2); r(o[0]+4,o[1],4,4,COAT2,COAT); r(o[0]+8,o[1],4,4,SKIN,SKIN2); for(int x=0;x<16;x++){ p(o[0]+x,o[1]+4,RED); p(o[0]+x,o[1]+11,GOLD); p(o[0]+x,o[1]+12,RED); for(int y=13;y<16;y++) p(o[0]+x,o[1]+y,y==15?SKIN2:SKIN);} }
  int[] m={1,0,0,1, 1,1,1,1, 0,1,1,0}; for(int i=0;i<12;i++) if(m[i]>0){ p(40+i%4,22+i/4,EMB); p(40+i%4,54+i/4,EMB);}
  // legs
  for(int[] o: new int[][]{{0,16},{16,48}}){ r(o[0],o[1],16,16,PANT,0x2B2A35); r(o[0],o[1]+11,16,5,BOOT,BOOT2); for(int x=0;x<16;x++) p(o[0]+x,o[1]+11,GOLD); r(o[0]+8,o[1],4,4,BOOT,BOOT); }
  Path pack=Path.of(a[0]); for(String k:new String[]{"wide","slim"}) for(String n:"alex ari efe kai makena noor steve sunny zuri".split(" ")){ Path f=pack.resolve("assets/minecraft/textures/entity/player/"+k+"/"+n+".png"); Files.createDirectories(f.getParent()); ImageIO.write(im,"png",f.toFile()); }
  Files.writeString(pack.resolve("pack.mcmeta"),"{\"pack\":{\"pack_format\":34,\"description\":\"The hero of the ads\"}}"); ImageIO.write(im,"png",new File(a[1])); } }
