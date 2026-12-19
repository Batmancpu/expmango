"""Compare synchronized normalized landmarks. Python 3, no dependencies."""
import csv, math, sys
from bisect import bisect_left

def read(path):
    with open(path, newline='') as f:
        rows = list(csv.reader(f))
    keys = rows[0]
    if not (keys[0]=='ms' and len(keys)>1 and len(set(keys))==len(keys)): raise ValueError('Invalid header')
    data = [list(map(float,row)) for row in rows[1:]]
    if len(data)<3 or any(len(r)!=len(keys) or not all(map(math.isfinite,r)) for r in data):
        raise ValueError('Need at least three complete finite samples')
    times = [r[0] for r in data]
    if times[0]!=0 or any(b<=a for a,b in zip(times,times[1:])):
        raise ValueError('Start at trigger time zero and supply increasing times')
    return keys,times,data

def compare(a,b,gap,limits):
    keys,t,ref=read(a)
    other,u,test=read(b)
    if keys!=other or set(keys[1:])!=set(limits) or t[-1]!=u[-1]:
        raise ValueError('Match columns, tolerances and observation windows')
    if not all(math.isfinite(x) and x>0 for x in [gap,*limits.values()]):
        raise ValueError('Invalid tolerance')
    for times in (t,u):
        if max(y-x for x,y in zip(times,times[1:]))>gap:
            raise ValueError('Undersampled sequence')
    def at(xs,rows,x,i):
        j=max(1,bisect_left(xs,x))
        p=(x-xs[j-1])/(xs[j]-xs[j-1])
        return rows[j-1][i]*(1-p)+rows[j][i]*p
    failed=False
    for i,key in enumerate(keys[1:],1):
        errors=[(abs(at(t,ref,x,i)-at(u,test,x,i)),x) for x in sorted(set(t+u))]
        peak,when=max(errors)
        bad=peak>limits[key]
        print(key,'peak',round(peak,6),'at',when,'ms','FAIL' if bad else 'PASS')
        failed |= bad
    return int(failed)

if __name__=='__main__':
    if len(sys.argv)<5:
        sys.exit('compare.py reference.csv candidate.csv max_gap_ms x=0.02 width=0.03 ...')
    limits=dict(arg.split('=',1) for arg in sys.argv[4:])
    sys.exit(compare(sys.argv[1],sys.argv[2],float(sys.argv[3]),{k:float(v) for k,v in limits.items()}))
