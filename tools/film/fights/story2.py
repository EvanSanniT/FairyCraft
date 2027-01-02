LINES='/tmp/ed/s2.txt'; DIR='/home/user/FairyCraft/neoforge/run-film/film/out'; EV='/tmp'; IP='fairycraft.apexmc.co'; COLOR=1.15; CONTRAST=1.07
SAY=[('hook',.08),('max',.35),('list',.25),('open',.3),('before',.35),('tank',.3),('feel',.45),('first',1.5),('join',.7)]
g=lambda t:2+t/20
def shots(A,E):
    return [(0,'w1',g(1738),1,.5,.5),(1.15,'w3',45.3,1,.5,.5),(2.2,'w4',79.9,1,.5,.5),(3.3,'w5',86.3,1,.5,.5),
     (A['max']-.12,'b1',.25,1,.5,.5),(A['list']+.1,'b1',1.25,1,.5,.5),(A['list']+1.3,'b1',g(262),1,.5,.5),(A['list']+2.35,'b1',g(640),1,.5,.5),
     (A['open']-.1,'b1',1.75,1,.5,.5),(A['before']-.1,'w1',g(122),1,.5,.5),
     (A['tank']-.1,'b1',g(108),1,.5,.5),(A['tank']+1.5,'b1',g(146),1.9,.16,.3),(A['feel']-.15,'b1',g(440),1,.5,.5),
     (E['feel']+.25,'b1',g(606),1,.5,.5),(E['feel']+.85,'b1',g(670),1,.5,.5),
     (A['first']-.2,'b1',g(727),1,.5,.5),(A['join']-.2,'/tmp/clips/a2/dragon1.mp4',0,1,.5,.5),(A['join']+1.1,'/tmp/clips/a2/dragon2.mp4',.05,1,.5,.5),(A['join']+2.45,'/tmp/clips/a2/join.mp4',0,1,.5,.5)]
def tags(A,E): return [(.1,A['max']-.12,'PART 1',95,10,(255,255,255)),(A['open']+.75,A['before']-.1,'-978',1130,17,(255,214,70)),(A['before']+.35,A['tank']-.1,'-250',1130,13,(200,200,200)),(A['first']+.3,A['join']-.2,'37 SECONDS',760,13,(255,214,70))]
def freeze(A,E): return {}
def end(A,E): return (A['join']+2.6,E['join']+1.0)
def cues(A,E): return [('boom',A['max']-.05,.6),('fire',A['max'],.5),('pop',A['first']+.3,.5),('roar',A['join']+1.1,.35),('pop',A['join']+2.6,.5)]
def quiet(A,E): return [(0,A['max']-.12),(A['before']-.1,A['tank']-.1),(A['first']-.1,A['join']-.2)]
