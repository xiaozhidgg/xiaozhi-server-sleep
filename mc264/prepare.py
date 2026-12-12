"""Fetch 26.4 compile-time dependencies (unobfuscated; no remap required)."""
from pathlib import Path
from urllib.request import urlopen, Request

def download(url):
    step = 1024*1024
    def part(i):
        from http.client import IncompleteRead
        prefix=b''
        for attempt in range(12):
            try:
                headers={'User-Agent':'Gradle/9.3.1','Range':f'bytes={i+len(prefix)}-{i+step-1}'}
                with urlopen(Request(url,headers=headers),timeout=25) as r:
                    cr=r.headers.get('Content-Range')
                    if r.status==200 and i==0: return r.read(),0
                    if not cr or not cr.startswith(f'bytes {i+len(prefix)}-'): raise ValueError(cr)
                    try: return prefix+r.read(),int(cr.split('/')[-1])
                    except IncompleteRead as ex: prefix+=ex.partial
            except Exception:
                if attempt==11: raise
                time.sleep(1)
    first,total=part(0)
    if len(first)>=total: return first
    with ThreadPoolExecutor(7) as p:
        return first+b''.join(data for data,_ in p.map(part,range(step,total,step)))
from zipfile import ZipFile
from concurrent.futures import ThreadPoolExecutor
import json, hashlib, time

base = Path(__file__).resolve().parent
build = base/'build'
lib = build/'libs'
lib.mkdir(parents=True,exist_ok=True)
mc = '61082a6d523bb729ae1e775a0c3c74bdee576c27'
neo = '26.4.0.23-beta'
forge = '26.4-67.0.4'
neoRepo = 'https://neoforged.forgecdn.net/releases/'
forgeRepo = 'https://maven.minecraftforge.net/'
fabRepo = 'https://maven.fabricmc.net/'

def fetch(url, f, sha=None):
    f.parent.mkdir(exist_ok=True,parents=True)
    if f.is_file() and (not sha or hashlib.sha1(f.read_bytes()).hexdigest()==sha): return f
    for n in range(3):
        try:
            data=download(url)
            if sha and hashlib.sha1(data).hexdigest()!=sha: raise ValueError(('sha1',len(data)))
            tmp=f.with_suffix(f.suffix+'.part')
            tmp.write_bytes(data)
            if f.suffix=='.jar':
                with ZipFile(tmp): pass
            tmp.replace(f)
            print(f.name,len(data),flush=True)
            return f
        except Exception as e:
            print(url,e,flush=True)
            if n==2: raise
            time.sleep(n+1)

def server():
    with ZipFile(fetch('https://piston-data.mojang.com/v1/objects/'+mc+'/server.jar',build/'server.jar',mc)) as z:
        for file in z.namelist():
            if file.endswith('.jar') and file.startswith(('META-INF/libraries/','META-INF/versions/')):
                (lib/Path(file).name).write_bytes(z.read(file))

def prepare():
    tasks=[server]
    for repo,group,artifact,version,classifier in [
        (neoRepo,'net.neoforged','neoforge',neo,'-universal.jar'),
        (neoRepo,'net.neoforged','neoforge',neo,'.pom'),
        (forgeRepo,'net.minecraftforge','forge',forge,'-universal.jar'),
        (forgeRepo,'net.minecraftforge','forge',forge,'-installer.jar'),
        (fabRepo,'net.fabricmc.fabric-api','fabric-api','0.169.3+26.4','.jar')]:
        file=artifact+'-'+version+classifier
        url=repo+group.replace('.','/')+'/'+artifact+'/'+version+'/'+file
        tasks.append(lambda u=url,f=file:fetch(u,build/f))
    tasks.append(lambda:fetch('https://meta.fabricmc.net/v2/versions/loader/26.4',build/'loader.json'))
    with ThreadPoolExecutor(8) as pool: list(pool.map(lambda fn:fn(),tasks))
if __name__=='__main__': prepare()
