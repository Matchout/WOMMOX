import zipfile,struct,hashlib,sys,json
def manifest(d):
 result={}
 u=lambda p:struct.unpack_from('<I',d,p)[0];h=lambda p:struct.unpack_from('<H',d,p)[0];p=8
 while p<len(d):
  typ=h(p)
  if typ==1:
   def s(i):
    k=p+u(p+20)+u(p+h(p+2)+i*4)
    if u(p+16)&256:
     k+=2 if d[k]&128 else 1
     k+=2 if d[k]&128 else 1
     return d[k:d.index(b'\0',k)].decode(errors='ignore')
    return d[k+2:k+2+h(k)*2].decode('utf-16le',errors='ignore')
   ss=[s(i) for i in range(u(p+8))]
  if typ==258:
   name=ss[u(p+20)]
   if name in ['manifest','uses-sdk']:
    attrs={}
    for i in range(h(p+28)):
     k=p+16+h(p+24)+h(p+26)*i
     attrs[ss[u(k+4)]]=ss[u(k+16)] if d[k+15]==3 else u(k+16)
    result.update(attrs)
  p+=u(p+4)
 return result
def classes(d):
 u=lambda p:struct.unpack_from('<I',d,p)[0]
 def name(i):
  p=u(u(60)+4*u(u(68)+4*i))
  while d[p]&128:p+=1
  return d[p+1:d.index(b'\0',p+1)].decode(errors='ignore')
 return {name(u(u(100)+32*i)) for i in range(u(96))}

def inspect(fn):
 with zipfile.ZipFile(fn) as z:
  info=manifest(z.read('AndroidManifest.xml'))
  classes_all=set().union(*(classes(z.read(n)) for n in z.namelist() if n.endswith('.dex')))
  return dict(manifest={k:v for k,v in info.items() if k not in ('versionName','versionCode')},
   hooks=sorted(i for i in classes_all if i.startswith('Lcom/yifeplayte/wommo/hook/hooks/') and '$' not in i),
   files={n:hashlib.sha256(z.read(n)).hexdigest() for n in sorted(z.namelist()) if n.startswith('META-INF/xposed/') or n.endswith('.so') or n=='resources.arsc'},
   scope=sorted(z.read('META-INF/xposed/scope.list').decode().split()))

if __name__=='__main__':
 if len(sys.argv)!=2:
  sys.exit('Usage: python3 ci/check_apk.py APK')
 with open('ci/2.0.26.json') as f:
  expected=json.load(f)
 current=inspect(sys.argv[1])
 for key in expected:
  if expected[key]!=current[key]:
   print(key,'expected',expected[key],'actual',current[key])
 if current!=expected:
  sys.exit('APK differs from 2.0.26. Review changes before updating the reference.')
 print('Matched 2.0.26 manifest (excluding version), hook classes, scope, Xposed metadata, resources.arsc and native libraries.')
