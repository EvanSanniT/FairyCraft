import java.io.*; import java.nio.*; import java.nio.file.*; import java.util.*;
/** Align passage.wav lines.txt outPrefix firstNumber: cuts a passage read in one breath into its lines at the real pauses, and times every word.
 *  Word starts are guessed from how long words take to say, then pinned to the pauses found at commas and full stops. The sound itself isn't touched. */
public class Align {
  static double weight(String w){ String s=w.toLowerCase().replaceAll("[^a-z0-9]","").replaceAll("(.)\\1","$1").replaceAll("e$","").replaceAll("th|sh|ch|ck|ph|gh|wh|ng","x"); double n=.9; for(char c:s.toCharArray()) n+="aeiouy".indexOf(c)>=0?1.25:.85; return n; }
  public static void main(String[] a) throws Exception {
    byte[] b=Files.readAllBytes(Path.of(a[0])); var bb=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN); int sr=bb.getInt(24),at=12; while(bb.getInt(at)!=0x61746164) at+=8+bb.getInt(at+4); int n=Math.min(bb.getInt(at+4),b.length-at-8)/2; double[] x=new double[n]; double top=0; for(int i=0;i<n;i++){ x[i]=bb.getShort(at+8+2*i)/32768.0; top=Math.max(top,Math.abs(x[i])); }
    int hop=sr/100,m=n/hop; double[] e=new double[m]; for(int t=0;t<m;t++){ double s=0; for(int i=t*hop;i<(t+1)*hop;i++) s+=x[i]*x[i]; e[t]=Math.sqrt(s/hop); }
    // pauses: runs quieter than 2 % of the peak, at least 40 ms
    var P=new ArrayList<int[]>(); for(int t=0;t<m;){ if(e[t]<top*.02){ int u=t; while(u<m&&e[u]<top*.02) u++; if(u-t>=4) P.add(new int[]{t,u}); t=u; } else t++; }
    int first=P.isEmpty()||P.get(0)[0]>0?0:P.get(0)[1], last=!P.isEmpty()&&P.getLast()[1]>=m-1?P.getLast()[0]:m; P.removeIf(q->q[0]==0||q[1]>=m-1);
    var L=Files.readAllLines(Path.of(a[1])).stream().filter(s->!s.isBlank()).toList(); var words=new ArrayList<String>(); var line=new ArrayList<Integer>(); for(int i=0;i<L.size();i++) for(String w:L.get(i).trim().split("\\s+")){ words.add(w); line.add(i); }
    int W=words.size(); double[] c=new double[W+1]; for(int i=0;i<W;i++) c[i+1]=c[i]+weight(words.get(i));
    // choose for each break after a word one pause (or none), in order: least mismatch between spoken length and expected length
    var br=new ArrayList<Integer>(); for(int i=0;i<W-1;i++) if(line.get(i)!=line.get(i+1).intValue()||words.get(i).matches(".*[,.!?;]\"?$")) br.add(i+1);
    double silent=0; for(int[] q:P) silent+=q[1]-q[0]; double rate=(last-first-silent)/c[W]; int B=br.size(),K=P.size();
    double[][] D=new double[B+1][K+1]; int[][] F=new int[B+1][K+1]; int[][] G=new int[B+1][K+1]; for(double[] r:D) Arrays.fill(r,1e9);
    // state: break i sits on pause k (1-based); 0,0 = start
    D[0][0]=0; double bestV=1e9; int bi=0,bk=0;
    for(int i=0;i<=B;i++) for(int k=0;k<=K;k++) if(D[i][k]<1e8){ int w0=i==0?0:br.get(i-1),t0=k==0?first:P.get(k-1)[1]; double skip=0;
      for(int j=i+1;j<=B+1;j++){ int w1=j<=B?br.get(j-1):W; double want=(c[w1]-c[w0])*rate;
        for(int q=k+1;q<=K+1;q++){ if((j<=B)!=(q<=K)) continue; int t1=j<=B?P.get(q-1)[0]:last; double in=0; for(int z=k+1;z<q;z++) in+=P.get(z-1)[1]-P.get(z-1)[0]; double have=t1-t0-in; double v=D[i][k]+skip+Math.pow((have-want)/(12+.25*want),2)+(q-k-1)*.15-(j<=B?Math.min(.6,(P.get(q-1)[1]-P.get(q-1)[0])*.02):0);
          if(j<=B){ if(v<D[j][q]){ D[j][q]=v; F[j][q]=i; G[j][q]=k; } } else if(v<bestV){ bestV=v; bi=i; bk=k; } }
        if(j<=B) skip+=line.get(w1-1)!=line.get(w1).intValue()?3:.5; } }
    double[] s=new double[W],f=new double[W]; int w1=W,t1=last; int i=bi,k=bk; while(true){ int w0=i==0?0:br.get(i-1),t0=k==0?first:P.get(k-1)[1]; for(int w=w0;w<w1;w++){ s[w]=t0+(t1-t0)*(c[w]-c[w0])/(c[w1]-c[w0]); f[w]=t0+(t1-t0)*(c[w+1]-c[w0])/(c[w1]-c[w0]); } if(i==0) break; w1=w0; t1=P.get(k-1)[0]; int ni=F[i][k],nk=G[i][k]; i=ni; k=nk; }
    int no=Integer.parseInt(a[3]); for(int l=0;l<L.size();l++){ int p=line.indexOf(l),q=line.lastIndexOf(l); double before=p==0?0:(f[p-1]+s[p])/2, after=q==W-1?m:(f[q]+s[q+1])/2; int from=(int)Math.max(before,s[p]-6)*hop, to=(int)Math.min(after,f[q]+14)*hop; to=Math.min(n,to); var o=ByteBuffer.allocate(44+(to-from)*2).order(ByteOrder.LITTLE_ENDIAN);
      o.put("RIFF".getBytes()).putInt(36+(to-from)*2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1).putInt(sr).putInt(sr*2).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt((to-from)*2); int fade=sr/200; for(int z=from;z<to;z++) o.putShort((short)Math.round(x[z]*32767*Math.min(1,Math.min((z-from)/(double)fade,(to-1-z)/(double)fade)))); Files.write(Path.of(a[2]+(no+l)+".raw.wav"),o.array());
      var sb=new StringBuilder(); for(int w=p;w<=q;w++) sb.append(String.format(Locale.ROOT,"%s\t%.3f\t%.3f%n",words.get(w),s[w]/100-from/(double)sr,f[w]/100-from/(double)sr)); Files.writeString(Path.of(a[2]+(no+l)+".words"),sb); double gap=q==W-1?0:(s[q+1]-f[q])/100; System.out.printf(Locale.ROOT,"%2d %.2f s, pause after %.2f  %s%n",no+l,(to-from)/(double)sr,gap,L.get(l)); } } }
