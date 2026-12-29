# sayall.py <takes> <seed> <story...>: say6 for many stories, loading the model once: night/<story>.txt -> night/w/<story>-<paragraph>-<take>.wav. Skips what is made already.
import os,sys,time; os.environ.update(HF_HUB_OFFLINE="1",TRANSFORMERS_OFFLINE="1",HF_HUB_DISABLE_TELEMETRY="1")
sys.path.insert(0,"D:/FairyCraft/voice2/stub")
import torch,soundfile as sf
from qwen_tts import Qwen3TTSModel
from say5 import V
takes=int(sys.argv[1]); seed=int(sys.argv[2]); wav="test/a-friend-1.wav"; rt=" ".join(open("test/a.txt",encoding="utf-8").read().split()); os.makedirs("night/w",exist_ok=True)
t=time.time(); q=Qwen3TTSModel.from_pretrained("D:/FairyCraft/voice2/model",device_map="cuda:0",dtype=torch.bfloat16,attn_implementation="sdpa"); m=q.model
m.generate_speaker_prompt=lambda p:[None]*len(p["ref_code"]) # the voice comes from the sample's own sound, not from a separate voice print
a,sr=sf.read(wav); code=m.speech_tokenizer.encode([a.astype("float32")],sr=sr).audio_codes[0]; print("loaded",round(time.time()-t),"s, sample",tuple(code.shape),flush=True)
kw=q._merge_generate_kwargs(max_new_tokens=900)
with torch.inference_mode():
  for st in sys.argv[3:]:
    name,_,only=st.partition(':'); out='night/w/'+name; paras=[' '.join(p.split()) for p in open(f'night/{name}.txt',encoding='utf-8').read().split('\n\n') if p.strip()]
    for i,p in enumerate(paras):
        if only and str(i) not in only.split(',') or os.path.exists(f'{out}-{i}-{seed*10}.wav'): continue
        torch.manual_seed(seed*100+i); t=time.time(); n=takes
        ids=q._tokenize_texts([q._build_assistant_text(" "+p)]*n); ref=[q._tokenize_texts([q._build_ref_text(rt)])[0]]*n; ins=[q._tokenize_texts([q._build_instruct_text(V["friend"])])[0]]*n
        c,_=m.generate(input_ids=ids,instruct_ids=ins,ref_ids=ref,voice_clone_prompt=dict(ref_code=[code]*n,icl_mode=[True]*n,x_vector_only_mode=[False]*n),languages=["English"]*n,non_streaming_mode=True,**kw)
        for k,x in enumerate(c):
            w,fs=m.speech_tokenizer.decode([{"audio_codes":torch.cat([code.to(x.device),x])}]); w=w[0]; w=w[int(len(code)/(len(code)+len(x))*len(w)):]; f=f"{out}-{i}-{seed*10+k}.wav"; sf.write(f,w,fs); d=len(w)/fs
            print(f,round(d,1),"s,",round(len(p.split())/d,2),"words a second",flush=True)
        print("  scene",i,"made in",round(time.time()-t),"s",flush=True)
