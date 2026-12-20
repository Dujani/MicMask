#!/usr/bin/env python3
"""SSIM/PSNR/DeltaE/MAE/RMSE + superposición referencia vs captura CI."""
import sys, math
from PIL import Image
import numpy as np
ref=Image.open(sys.argv[1]).convert('RGB'); cap=Image.open(sys.argv[2]).convert('RGB').resize(ref.size)
a=np.asarray(ref,dtype=np.float64); b=np.asarray(cap,dtype=np.float64)
diff=a-b; mae=np.abs(diff).mean(); rmse=math.sqrt((diff**2).mean())
psnr=99.0 if rmse==0 else 20*math.log10(255/rmse)
def lab(x):
    x=x/255.0; x=np.where(x<=0.04045,x/12.92,((x+0.055)/1.055)**2.4)
    m=np.array([[0.4124,0.3576,0.1805],[0.2126,0.7152,0.0722],[0.0193,0.1192,0.9505]])
    xyz=x@m.T/np.array([0.95047,1.0,1.08883])
    f=np.where(xyz>0.008856,np.cbrt(xyz),7.787*xyz+16/116)
    return np.stack([116*f[...,1]-16,500*(f[...,0]-f[...,1]),200*(f[...,1]-f[...,2])],axis=-1)
deltae=np.sqrt(((lab(a)-lab(b))**2).sum(-1)).mean()
def ssim(x,y):
    x=x.mean(-1); y=y.mean(-1); c1,c2=(0.01*255)**2,(0.03*255)**2
    mx,my=x.mean(),y.mean(); vx,vy=x.var(),y.var(); cov=((x-mx)*(y-my)).mean()
    return ((2*mx*my+c1)*(2*cov+c2))/((mx*mx+my*my+c1)*(vx+vy+c2))
print(f"SSIM={ssim(a,b):.4f} PSNR={psnr:.2f} DeltaE={deltae:.2f} MAE={mae:.2f} RMSE={rmse:.2f}")
Image.blend(ref,cap,0.5).save(sys.argv[3] if len(sys.argv)>3 else 'overlay.png')
