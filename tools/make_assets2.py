import glob, numpy as np, cv2
from PIL import Image, ImageDraw
from scipy import ndimage as ndi
U='/mnt/user-data/uploads/'; O='/home/claude/creator-tecnologi/app/src/main/assets/img/'
def load(i): return cv2.cvtColor(cv2.imread(glob.glob(U+i+'*')[0]),cv2.COLOR_BGR2RGB)
def key(im,bg=(0,254,0),lo=50,hi=110):
    d=np.linalg.norm(im.astype(float)-np.array(bg),axis=2)
    a=np.clip((d-lo)/(hi-lo),0,1)
    out=np.dstack([im,(a*255).astype(np.uint8)]).astype(float)
    m=(a<1)&(a>0)
    g=out[...,1]; rb=np.maximum(out[...,0],out[...,2])
    out[...,1]=np.where(m,np.minimum(g,rb),g)
    return out.astype(np.uint8)
def trim(r,pad=2):
    ys,xs=np.where(r[...,3]>20)
    return r[max(ys.min()-pad,0):ys.max()+pad+1,max(xs.min()-pad,0):xs.max()+pad+1]
def fit(r,h=None,mx=None):
    im=Image.fromarray(r); W,H=im.size
    s=(h/H) if h else mx/max(W,H)
    return im.resize((max(1,int(W*s)),max(1,int(H*s))),Image.LANCZOS)
def cc(rgba,n,dil=6,sortkey='x'):
    a=ndi.binary_dilation(rgba[...,3]>40,iterations=dil)
    lab,k=ndi.label(a); sl=ndi.find_objects(lab)
    sz=ndi.sum(a,lab,range(1,k+1))
    idx=np.argsort(sz)[-n:]
    items=[(sl[i],i+1) for i in idx]
    # sort rows then x
    cy=np.mean([ (s[0].start+s[0].stop)/2 for s,_ in items]); 
    h=np.mean([s[0].stop-s[0].start for s,_ in items])
    items.sort(key=lambda t:(round(((t[0][0].start+t[0][0].stop)/2)/(h*0.8)),t[0][1].start))
    out=[]
    for s,l in items:
        sub=rgba[s].copy(); sub[...,3]=np.where(lab[s]==l,sub[...,3],0); out.append(trim(sub))
    return out
# backgrounds
for nm,i in (('bg_rakit','89b74006'),('bg_toko','c62262ee'),('bg_meja','23eb602e'),('bg_order','31edd9ad')):
    Image.fromarray(load(i)).resize((1600,900),Image.LANCZOS).save(O+nm+'.jpg',quality=82)
# shopkeeper
g=trim(key(load('8beb112e'),(2,253,0))); fit(g,h=620).save(O+'shop_girl.png')
# male clerk two poses -> halves
c=key(load('c1e5de46'),(5,251,0)); h=c.shape[1]//2
fit(trim(c[:,:h]),h=560).save(O+'shop_boy_a.png'); fit(trim(c[:,h:]),h=560).save(O+'shop_boy_b.png')
# clients c and d
for nm,i,bg in (('c','64dec0eb',(3,245,0)),('d','f0428262',(12,243,5))):
    im=load(i); k=key(im,bg,45,100)
    # flood: remove interior greens? only edges; fine
    a=k[...,3]>128; cs=a.sum(0); mid=im.shape[1]//2; g0=mid-120+int(np.argmin(cs[mid-120:mid+120]))
    for part,sl in (('happy',k[:,:g0]),('angry',k[:,g0:])):
        fit(trim(sl),h=420).save(O+'cl_%s_%s.png'%(nm,part))
# bottom-bar icons (green)
names=['rakit','toko','order','tas','set','trofi','kuas','pin','gear']
for n,t in zip(names,cc(key(load('8c21cb3d'),(2,253,0)),9,3)): fit(t,mx=128).save(O+'ib_%s.png'%n)
# slot hex icons
for j,t in enumerate(cc(key(load('d6495789'),(2,253,0)),8,3)): fit(t,mx=128).save(O+'slot_%d.png'%j)
# cards
for n,t in zip(['b','a','s'],cc(key(load('dcfc31b3'),(2,251,1),50,110),3,3)): fit(t,h=300).save(O+'card_%s.png'%n)
# fx
for nm,i,bgc in (('smoke','f1347b1f',(1,255,0)),('spark','d0bb826e',(0,254,0))):
    im=load(i).astype(float)
    r_=im[...,0]; b_=im[...,2]
    if nm=='smoke':
        al=np.clip(np.maximum(r_,b_)/190.0,0,1); al=np.where(al<0.04,0,al)
        col=np.dstack([np.full_like(al,205)]*3)
    else:
        al=np.clip(r_/235.0,0,1); al=np.where(al<0.05,0,al)
        col=np.dstack([np.full_like(al,255),np.full_like(al,228),np.full_like(al,150)])
    k=np.dstack([col,al*255]).astype(np.uint8)
    a=ndi.binary_dilation(al>0.12,iterations=8); lab,n=ndi.label(a); sl=ndi.find_objects(lab)
    sz=ndi.sum(a,lab,range(1,n+1)); idx=sorted(np.argsort(sz)[-6:],key=lambda i:sl[i][1].start)
    for j,i2 in enumerate(idx):
        sub=k[sl[i2]].copy(); fit(trim(sub),mx=200).save(O+'fx_%s_%d.png'%(nm,j))
# dark utility icons sheet: cells
d=load('efcc5495'); H,W=d.shape[:2]
xs=[235,570,905]; ys=[42,273,504]; cw=205; ch=210
names2=['play','refresh','power','restart','usb','exit','expand','search','filter']
for r in range(3):
    for c2 in range(3):
        x0=int(xs[c2]/1344*W); y0=int(ys[r]/756*H); x1=int((xs[c2]+cw)/1344*W); y1=int((ys[r]+ch)/756*H)
        cell=d[y0:y1,x0:x1]
        bgc=np.median(cell.reshape(-1,3),axis=0)
        dist=np.linalg.norm(cell.astype(float)-bgc,axis=2)
        a=np.clip((dist-35)/40,0,1)
        # drop thin grid lines: keep largest component
        m=a>0.3; lab,n=ndi.label(ndi.binary_dilation(m,iterations=3)); sz=ndi.sum(m,lab,range(1,n+1)); keep=np.isin(lab,[i+1 for i,v in enumerate(sz) if v>0.08*sz.max()])
        a=a*keep
        # leave cell number text bottom-right out
        rgba=np.dstack([cell,(a*255).astype(np.uint8)])
        rgba[int(0.82*rgba.shape[0]):,int(0.78*rgba.shape[1]):,3]=0
        fit(trim(rgba),mx=128).save(O+'u_%s.png'%names2[r*3+c2])
