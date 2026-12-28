import java.io.*; import java.util.*;
/** Flicker video.mp4 ... : whole-picture and local flicker. A part of the picture that jumps in brightness and jumps back within 3 frames counts; a cut or a moving thing doesn't jump back. */
public class Flicker {
  static final String F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe";
  public static void main(String[] a) throws Exception { for(String f:a){ int W=9,H=16,N=W*H; var p=new ProcessBuilder(F,"-hide_banner","-loglevel","error","-i",f,"-vf","fps=60,scale=9:16:flags=area,format=gray","-f","rawvideo","-").redirectError(ProcessBuilder.Redirect.DISCARD).start();
    var in=new BufferedInputStream(p.getInputStream(),1<<20); var fr=new ArrayList<int[]>(); byte[] b=new byte[N]; while(in.readNBytes(b,0,N)==N){ int[] x=new int[N+1]; for(int i=0;i<N;i++){ x[i]=b[i]&255; x[N]+=x[i]; } x[N]=x[N]*10/N; fr.add(x);} p.waitFor();
    int whole=0,local=0; var say=new StringBuilder(); double last=-1;
    for(int t=1;t+3<fr.size();t++){ int[] o=fr.get(t-1),n=fr.get(t); int d=n[N]-o[N]; boolean w=false; int cells=0;
      for(int k=1;k<=3;k++){ int[] q=fr.get(t+k); if(Math.abs(d)>=40&&Math.abs(q[N]-o[N])<Math.abs(d)*.35) w=true; }
      for(int i=0;i<N;i++){ int e=n[i]-o[i]; if(Math.abs(e)<22) continue; for(int k=1;k<=2;k++) if(Math.abs(fr.get(t+k)[i]-o[i])<Math.abs(e)*.3){ cells++; break; } }
      if(w) whole++; if(cells>=8) local++; if((w||cells>=8)&&t/60.0-last>.25){ last=t/60.0; say.append(String.format(Locale.ROOT," %.2fs(%s%d)",last,w?"whole ":"",cells)); } }
    System.out.println(new File(f).getName()+": "+fr.size()+" frames, whole-picture flickers "+whole+", local "+local+say); } } }
