# say5.py <out prefix> <text file> <voice key> <seed...>: reads a text in one go with a voice described in words. Runs offline.
import os,sys,time; os.environ.update(HF_HUB_OFFLINE="1",TRANSFORMERS_OFFLINE="1",HF_HUB_DISABLE_TELEMETRY="1")
sys.path.insert(0,"D:/FairyCraft/voice2/stub")
import torch,soundfile as sf
from qwen_tts import Qwen3TTSModel
V=dict(
 friend="A real American man in his late twenties telling his friends a true story across the table. Warm, slightly husky voice, relaxed and amused, with natural breaths, small pauses to think, and a smile you can hear. He speeds up when it gets exciting and slows down before a punchline. Not an announcer, not an advert.",
 dry="An American man around thirty-five with a low, textured, lived-in voice and dry humour, like a favourite podcast host telling a story late at night. Close to the microphone, unhurried, conversational, audible breaths, uneven human rhythm. He underplays the jokes and lets the tense moments hang.",
 woman="A young American woman in her twenties telling a wild story to a friend. Bright, natural, slightly raspy voice, expressive and playful, with real breaths, little laughs held back and changing speed. Completely conversational, never like an advert or an audiobook.",
 brit="A British man in his thirties with a soft northern accent, telling a pub story he loves. Warm, cheeky, grounded, with natural breaths, half-swallowed words and well-timed pauses. Never theatrical.")
if __name__=="__main__":
    out,txt,keys=sys.argv[1],open(sys.argv[2],encoding="utf-8").read().strip(),sys.argv[3].split(","); seeds=[int(x) for x in sys.argv[4:]] or [1]
    t=time.time(); m=Qwen3TTSModel.from_pretrained("D:/FairyCraft/voice2/model",device_map="cuda:0",dtype=torch.bfloat16,attn_implementation="sdpa"); print("loaded",round(time.time()-t),"s")
    for k in keys:
        for s in seeds:
            torch.manual_seed(s); t=time.time(); w,sr=m.generate_voice_design(text=txt,language="English",instruct=V[k],max_new_tokens=4096); n=f"{out}-{k}-{s}.wav"; sf.write(n,w[0],sr); d=len(w[0])/sr
            print(n,round(d,1),"s of speech,",round(len(txt.split())/d,2),"words a second, made in",round(time.time()-t),"s",flush=True)
