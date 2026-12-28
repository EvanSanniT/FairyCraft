import sys,wave,numpy as np,onnxruntime as ort,espeakng_loader
from phonemizer.backend.espeak.wrapper import EspeakWrapper
EspeakWrapper.set_library(espeakng_loader.get_library_path()); EspeakWrapper.set_data_path(espeakng_loader.get_data_path())
from phonemizer.backend import EspeakBackend
B=EspeakBackend('en-us',preserve_punctuation=True,with_stress=True)
sym=['$']+list(';:,.!?¡¿—…"«»“” ')+list('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz')+list("ɑɐɒæɓʙβɔɕçɗɖðʤəɘɚɛɜɝɞɟʄɡɠɢʛɦɧħɥʜɨɪʝɭɬɫɮʟɱɯɰŋɳɲɴøɵɸθœɶʘɹɺɾɻʀʁɽʂʃʈʧʉʊʋⱱʌɣɤʍχʎʏʑʐʒʔʡʕʢǀǁǂǃˈˌːˑʼʴʰʱʲʷˠˤ˞↓↑→↗↘'̩'ᵻ")
V={c:i for i,c in enumerate(sym)}
S=ort.InferenceSession('/tmp/tts/k.onnx')
def ph(t):
    p=B.phonemize([t])[0].strip()
    for a,b in (('ʲ','j'),('r','ɹ'),('x','k'),('ɬ','l')): p=p.replace(a,b)
    return p
def say(t,voice='am_puck',speed=1.15):
    ids=[V[c] for c in ph(t) if c in V]
    v=np.fromfile(f'/tmp/tts/x_kokoro-js-1.2.1/package/voices/{voice}.bin',dtype=np.float32).reshape(-1,1,256)
    n=[i.name for i in S.get_inputs()]
    return S.run(None,{n[0]:np.array([[0]+ids+[0]],dtype=np.int64),n[1]:v[len(ids)],n[2]:np.array([speed],dtype=np.float32)})[0].ravel()
def save(a,f):
    w=wave.open(f,'wb');w.setnchannels(1);w.setsampwidth(2);w.setframerate(24000);w.writeframes((np.clip(a,-1,1)*32767).astype(np.int16).tobytes());w.close()
if __name__=='__main__':
    print([i.name for i in S.get_inputs()],len(V))
    for v in ('am_puck','am_fenrir','am_michael','am_adam'):
        a=say('This player wanted to become a Dragon Slayer on my Minecraft server!',v); save(a,f'/tmp/tts/{v}.wav'); print(v,len(a)/24000,abs(a).max())
