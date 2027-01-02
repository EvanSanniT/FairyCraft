import sys,pickle; sys.path.insert(0,'/tmp/ed')
import take
from concurrent.futures import ThreadPoolExecutor
L=[l.rstrip('\n').split('|') for l in open(sys.argv[1]) if l.strip()]
try: C=pickle.load(open('/tmp/ed/lines.pkl','rb'))
except Exception: C={}
for k,sp,t in L:
    if (t,sp) not in C: C[t,sp]=take.line(t,float(sp)); pickle.dump(C,open('/tmp/ed/lines.pkl','wb'))
