LINES='/tmp/ed/s1.txt'; DIR='/home/user/FairyCraft/neoforge/run-film/film/out'; EV='/tmp'; IP='fairycraft.apexmc.co'
SAY=[('hook',.08),('dmg',.2),('hp',.16),('luck',.3),('crack',.5),('dodge',.2),('four',.6),('no',.3),('two',.9),('try2',.4),('try3',.3),('try4b',.3),('five2',.4),('yes',.55),('left',.35),('join3',.45)]
g=lambda t:2+t/20
def shots(A,E):
    return [(0,'w1',.3,1,.5,.5),(A['hook']+2.5,'w1',.7,2.0,.5,.34,.12),
     (A['dmg']-.1,'w1',g(122),1,.5,.5),(A['hp']-.08,'w1',-18.0,1.5,.62,.3,.1),(A['luck']-.12,'w2',.5,1.3,.5,.45),
     (E['luck']+.08,'w1',g(165),1,.5,.5),(A['crack']+.9,'w1',g(520),1,.5,.5),
     (A['dodge']-.1,'w1',g(600),1,.5,.5),(A['dodge']+.8,'w1',g(760),1,.5,.5),(A['dodge']+1.5,'w1',g(930),1,.5,.5),
     (A['four']-.45,'w1',g(1744)-(A['no']-A['four']+.45),1,.5,.5),
     (A['two']-.35,'w1',-88.33,1.25,.55,.35,.12),
     (A['try2']-.1,'w2',49.75,1,.5,.5),(A['try3']-.1,'w3',45.25,1,.5,.5),(A['try4b']-.1,'w4',79.45,1,.5,.5),
     (A['five2']-.12,'w5',86.5-(A['yes']-A['five2']+.12),1,.5,.5),
     (A['left']-.08,'w5',88.0,1.9,.2,.3),(A['join3']-.15,'w5',88.9,1,.5,.5),(A['join3']+1.75,'/tmp/clips/a2/join.mp4',0.2,1,.5,.5)]
def tags(A,E):
    return [(A['hp']+.45,A['luck']-.12,'10,240 HP',760,13,(255,214,70)),(A['two']-.1,A['try2']-.1,'445 HP LEFT',860,11,(255,80,70)),
     (A['try2']-.1,A['try3']-.1,'TRY 2',95,10,(255,255,255)),(A['try3']-.1,A['try4b']-.1,'TRY 3',95,10,(255,255,255)),
     (A['try4b']-.1,A['five2']-.12,'TRY 4',95,10,(255,255,255)),(A['five2']-.12,A['yes'],'TRY 5',95,10,(255,255,255))]
def freeze(A,E): return dict(rings=[(A['two']-.1,A['try2']-.1,RX,RY,350,80)])
RX,RY=470,462
def end(A,E): return (A['join3']+2.35,E['join3']+1.1)
def cues(A,E): return [('pop',A['hp']+.45,.4),('boom',A['two']-.35,.5)]+[('pop',A[k]-.1,.35) for k in ('try2','try3','try4b','five2')]+[('levelup',A['yes']+.25,.5),('pop',A['join3']+2.35,.5)]
def quiet(A,E): return [(A['luck']-.12,A['crack']-.3),(A['no'],A['try2']-.1),(A['try4b']+1.1,A['five2']-.12)]
