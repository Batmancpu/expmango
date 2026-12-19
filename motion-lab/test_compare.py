from compare import compare
from tempfile import TemporaryDirectory
from pathlib import Path
with TemporaryDirectory() as folder:
    a,b=[Path(folder)/p for p in ('a','b')]
    a.write_text('ms,width\n0,1\n40,0.6\n80,1.2\n120,1\n')
    for mid,expected in [('40,0.6\n80,1.2',0),('40,1\n80,1',1),('50,0.6\n80,1.2',1),('40,0.6\n80,1.5',1),('60,0.6\n80,1.2',2)]:
        b.write_text('ms,width\n0,1\n'+mid+'\n120,1\n')
        try: result=compare(a,b,51,{'width':.05})
        except ValueError: result=2
        if result!=expected: raise RuntimeError(mid)
    print('5 cases passed')
