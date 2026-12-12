from prepare import *

def deps():
    tasks=[]
    def dep(target,repo,gav,sha=None):
        g,a,v=gav.split(':')
        f=f'{a}-{v}.jar'
        url=repo+g.replace('.','/')+'/'+a+'/'+v+'/'+f
        tasks.append(lambda:fetch(url,build/target/f,sha))
    loader=json.loads((build/'loader.json').read_bytes())[0]
    dep('fabric',fabRepo,loader['loader']['maven'])
    for a in loader['launcherMeta']['libraries']['common']:
        dep('fabric',a['url'],a['name'],a['sha1'])
    with ZipFile(build/'fabric-api-0.169.3+26.4.jar') as z:
        for item in z.namelist():
            if item.startswith(('META-INF/jars/fabric-command-api-v2-', 'META-INF/jars/fabric-api-base-')):
                (build/'fabricapi').mkdir(exist_ok=True)
                (build/'fabricapi'/Path(item).name).write_bytes(z.read(item))
    with ZipFile(build/f'forge-{forge}-installer.jar') as z:
        for a in json.loads(z.read('version.json'))['libraries']:
            if a['name'].split(':')[1] in ('fmlcore','fmlloader','javafmllanguage','eventbus','forgespi','core','toml','mixin'):
                dep('forge',forgeRepo,a['name'],a['downloads']['artifact'].get('sha1'))
    api='mergetool-2.0.7-api.jar'
    tasks.append(lambda:fetch(neoRepo+'net/neoforged/mergetool/2.0.7/'+api,build/'neoforge'/api))
    for gav in ('net.neoforged.fancymodloader:loader:13.0.0','net.neoforged:bus:8.0.5','com.electronwill.night-config:core:3.9.0','com.electronwill.night-config:toml:3.9.0'):
        dep('neoforge',neoRepo,gav)
    with ThreadPoolExecutor(6) as pool: list(pool.map(lambda fn: fn(),tasks))
if __name__=='__main__': deps()
