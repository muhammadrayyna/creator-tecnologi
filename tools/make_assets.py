import glob, numpy as np, cv2
from PIL import Image
from scipy import ndimage as ndi
U='/mnt/user-data/uploads/'; O='/home/claude/creator-tecnologi/app/src/main/assets/img/'
def load(i): return cv2.cvtColor(cv2.imread(glob.glob(U+i+'*')[0]),cv2.COLOR_BGR2RGB)
def key(im,bg=(0,254,0),lo=38,hi=95):
    d=np.linalg.norm(im.astype(float)-np.array(bg),axis=2)
    a=np.clip((d-lo)/(hi-lo),0,1)
    out=np.dstack([im,(a*255).astype(np.uint8)]).astype(float)
    m=(a<1)&(a>0)
    # despill on edges
    g=out[...,1]; rb=np.maximum(out[...,0],out[...,2])
    out[...,1]=np.where(m,np.minimum(g,rb),g)
    return out.astype(np.uint8)
def trim(rgba,pad=2):
    ys,xs=np.where(rgba[...,3]>20)
    return rgba[max(ys.min()-pad,0):ys.max()+pad+1,max(xs.min()-pad,0):xs.max()+pad+1]
def fit(rgba,h=None,w=None,mx=None):
    im=Image.fromarray(rgba); W,H=im.size
    s=(h/H) if h else (w/W) if w else mx/max(W,H)
    return im.resize((max(1,int(W*s)),max(1,int(H*s))),Image.LANCZOS)
def cc(rgba,n):
    a=ndi.binary_dilation(rgba[...,3]>40,iterations=4)
    lab,k=ndi.label(a); sl=ndi.find_objects(lab)
    sz=ndi.sum(a,lab,range(1,k+1))
    idx=sorted(np.argsort(sz)[-n:],key=lambda i:sl[i][1].start)
    out=[]
    for i in idx:
        sub=rgba[sl[i]].copy(); sub[...,3]=np.where(lab[sl[i]]==i+1,sub[...,3],0); out.append(trim(sub))
    print('  cc',[o.shape for o in out]); return out
def split(rgba,n,ax=0):
    a=rgba[...,3]>40
    cnt=a.sum(ax); 
    for thr in (0,3,8,20,40):
        p=cnt>thr; runs=[];st=None
        for i,v in enumerate(p):
            if v and st is None: st=i
            if not v and st is not None:
                if i-st>40: runs.append((st,i))
                st=None
        if st is not None: runs.append((st,len(p)))
        if len(runs)==n: break
    print('  runs',thr,runs)
    if len(runs)!=n: return cc(rgba,n)
    return [trim(rgba[:,x0:x1] if ax==0 else rgba[x0:x1]) for x0,x1 in runs]
sheets=[('f881ca56',3,0,0),('3a395f77',3,3,1),('6642c0c5',4,6,0),('7d5a8b59',4,10,0),('de2bcfad',3,14,1),('8564fbfc',4,17,0),('20af0822',4,21,1),('7710b50b',3,25,0)]
for sid,n,first,ax in sheets:
    r=split(key(load(sid)),n,ax)
    print(sid,len(r))
    for j,p in enumerate(r): fit(p,mx=256).save(O+'part_%d.png'%(first+j))
tw=key(load('6293ca25'),bg=(0,254,0),lo=60,hi=110); g=tw[...,1].astype(int);gm=(g-np.maximum(tw[...,0],tw[...,2]).astype(int))>45;gm=ndi.binary_dilation(gm,iterations=1);tw[...,3]=np.where(gm,0,tw[...,3]);t=trim(tw); fit(t,h=520).save(O+'tower.png')
mo=trim(key(load('91b6706c'))); fit(mo,h=300).save(O+'monitor.png')
for k,i in enumerate(['f8d29372','7f966557','3826bd2f']):
    Image.fromarray(load(i)).resize((1280,720),Image.LANCZOS).save(O+'room_%d.jpg'%(k+1),quality=88)
def client(i,name):
    im=load(i); bg=np.median(np.concatenate([im[:10].reshape(-1,3),im[-10:].reshape(-1,3)]),axis=0)
    d=np.linalg.norm(im.astype(float)-bg,axis=2)
    cand=d<45
    lab,_=ndi.label(cand)
    border=set(np.unique(np.concatenate([lab[0],lab[-1],lab[:,0],lab[:,-1]])))-{0}
    bgm=np.isin(lab,list(border))
    a=(~bgm).astype(float); a=ndi.binary_opening(a>0,iterations=2)
    a=cv2.GaussianBlur(a.astype(np.float32),(0,0),1.2)
    rgba=np.dstack([im,(a*255).astype(np.uint8)])
    h=rgba[...,3]>128; cols=np.where(h.any(0))[0]
    # find the widest gap in middle
    cs=h.sum(0); mid=im.shape[1]//2
    lo_,hi_=mid-300,mid+300; g=lo_+int(np.argmin(cs[lo_:hi_]))
    for nm,part in (('happy',rgba[:,:g]),('angry',rgba[:,g:])):
        fit(trim(part),h=420).save(O+'cl_%s_%s.png'%(name,nm))
client('030d9fce','a'); client('bdf6d50e','b')
ic=load('dc5c23bd'); xs=[323,848,1371,1896]; ys=[96,546,997]
names=['coin','star','xp','power','fan','dust','lock','cart','clip','brush','temp','bolt']
for r in range(3):
    for c in range(4):
        t=Image.fromarray(ic[ys[r]:ys[r]+358,xs[c]:xs[c]+358]).resize((128,128),Image.LANCZOS).convert('RGBA')
        m=Image.new('L',(128,128),0)
        from PIL import ImageDraw
        ImageDraw.Draw(m).rounded_rectangle((0,0,127,127),24,fill=255); t.putalpha(m)
        t.save(O+'ic_%s.png'%names[r*4+c])
