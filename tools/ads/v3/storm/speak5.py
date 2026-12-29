# speak5.py <reading.wav> <story>: one full reading by the voice2 narrator, cut into the lines of voice4/<short>.txt with every word timed. The performance isn't touched.
import sys,subprocess,os
W="D:/FairyCraft/workshop/"; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; J="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java.exe"
CHAIN="aresample=48000:filter_size=64:phase_shift=12,highpass=f=70,acompressor=threshold=-18dB:ratio=2:attack=12:release=160:makeup=1.3"
src,story,txt=sys.argv[1:4]; O=W+f"voices3/{story}-"; tmp=W+f"voice4/{story}.wav"
subprocess.run([F,"-v","error","-y","-i",src,"-ac","1","-c:a","pcm_s16le",tmp],check=True)
t=subprocess.run([J,"-cp",W+"edit3/bin","Align",tmp,W+"voice4/"+txt,O,"0"],capture_output=True,text=True); assert t.returncode==0,t.stderr; print(t.stdout)
for i in range(len([l for l in open(W+"voice4/"+txt,encoding="utf-8") if l.strip()])): subprocess.run([F,"-v","error","-y","-i",f"{O}{i}.raw.wav","-af",CHAIN,"-ac","1","-c:a","pcm_s16le",f"{O}{i}.wav"],check=True); os.remove(f"{O}{i}.raw.wav")
