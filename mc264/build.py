"""Build with Python 3.11+ and JDK 25 on PATH. Minecraft 26.4 ships named classes."""
from deps import deps
from prepare import base,build,lib,prepare,forge,neo,ZipFile,json
import os,subprocess,tempfile,sys,zipfile,tomllib

props=dict(line.split('=',1) for line in (base/'gradle.properties').read_text().splitlines() if '=' in line)
mod=props['mod_id']
mc=props['minecraft_version']
assert mc=='26.4'
res=base.parent/'src/main/resources'
dist=base.parent/'dist-264'
mix=mod+'.mixins.json'

def package(loader):
    version=f"{props['mod_version']}-{loader}-{mc}"
    target=dist/f'{mod}-{version}.jar'
    jars=list(lib.glob('*.jar')) + list((build/loader).glob('*.jar'))
    if loader=='fabric': jars+=list((build/'fabricapi').glob('*.jar'))
    else:
        # Forge uses the upstream single-At ABI, not Fabric's At array.
        if loader=='neoforge': jars+=list((build/'fabric').glob('sponge-mixin*.jar'))
        jars.append(build/f"{loader}-{neo if loader=='neoforge' else forge}-universal.jar")
    sources=[str(p) for d in ['common',loader] for p in (base/d).rglob('*.java')]
    with tempfile.TemporaryDirectory(dir=build) as tmp:
        subprocess.run(['javac','-encoding','UTF-8','--release','25','-proc:none','-cp',os.pathsep.join(map(str,jars)),'-d',tmp,*sources],check=True)
        from pathlib import Path
        manifest=['Manifest-Version: 1.0','Implementation-Version: '+version]
        if loader=='forge': manifest.append('MixinConfigs: '+mix)
        mixin=json.loads((res/'serversleep.mixins.json').read_text())
        mixin['compatibilityLevel']='JAVA_21' if loader=='forge' else 'JAVA_25'
        with ZipFile(Path(tmp)/target.name,'w',zipfile.ZIP_DEFLATED) as z:
            z.writestr('META-INF/MANIFEST.MF',(chr(13)+chr(10)).join(manifest+['','']))
            for p in sorted(Path(tmp).rglob('*.class')): z.write(p,p.relative_to(tmp).as_posix())
            z.write(base.parent/'LICENSE','LICENSE')
            icon=f'assets/{mod}/icon.png'
            z.write(res/icon,icon)
            z.writestr(mix,json.dumps(mixin,indent=2))
            if loader=='fabric':
                meta=json.loads((base.parent/'fabric/src/main/resources/fabric.mod.json').read_text())
                meta.update(version=version,mixins=[mix],depends={'fabricloader':'>=0.20.1','fabric-api':'*','minecraft':mc,'java':'>=25'})
                z.writestr('fabric.mod.json',json.dumps(meta,indent=2))
            else:
                isneo=loader=='neoforge'
                src=res if isneo else base.parent/'forge/src/main/resources'
                name='META-INF/'+('neoforge.mods.toml' if isneo else 'mods.toml')
                meta=(src/name).read_text().split('[[mixins]]')[0]
                meta=meta.replace('$'+'{mod_id}',mod).replace('$'+'{version}',version).replace('$'+'{mod_version}',version).replace('1.21.1',mc)
                meta=meta.replace('[21.1.0,)','[26.4.0.1-beta,)').replace('[52,)','[67,)')
                if isneo: meta+=f'''
[[mixins]]
config = "{mix}"
'''
                assert tomllib.loads(meta)['mods'][0]['modId']==mod
                z.writestr(name,meta)
        dist.mkdir(exist_ok=True)
        with ZipFile(Path(tmp)/target.name) as z:
            assert z.testzip() is None and sum(n.endswith('.class') for n in z.namelist())>=6
        os.replace(Path(tmp)/target.name,target)
    print(target.name,target.stat().st_size,flush=True)

if __name__=='__main__':
    prepare();deps()
    for loader in (sys.argv[1:] or ['fabric','neoforge','forge']): package(loader)
