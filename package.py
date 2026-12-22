from pathlib import Path
import zipfile as z,json,sys
base=Path(sys.argv[1]);build=Path('.build')
for file in base.rglob('*.jar'):
 c='CharacterMap' in file.name;g='CharacterGate' in file.name
 if not(c or g or 'CustomEnchants' in file.name):continue
 old,new=('1.6.5','1.7.0') if c else ('2.7.8','2.8.0') if g else ('ko.9','ko.10')
 dest=build/'dist'/('client/mods' if c else 'server/plugins')/file.name.replace(old,new)
 dest.parent.mkdir(parents=True,exist_ok=True)
 with z.ZipFile(file) as jar:d={k:jar.read(k) for k in jar.namelist()}
 folder=build/('client' if c else 'server')
 for f in folder.rglob('*.class'):
  k=f.relative_to(folder).as_posix()
  if c or k.startswith('gate/')==g:d[k]=f.read_bytes()
 for k in ['plugin.yml','paper-plugin.yml','fabric.mod.json']:
  if k in d:d[k]=d[k].replace(old.encode(),new.encode())
 if g:d['plugin.yml']=d['plugin.yml'].replace(b'commands:\n','commands:\n  게이트진단:\n    description: 관리자 진단 내보내기\n'.encode())
 if c:
  d.pop("cgmap/InputSupport$Imm.class",None)
  for p in Path('assets').rglob('*.png'):d[p.as_posix()]=p.read_bytes()
 with z.ZipFile(dest,'w',z.ZIP_DEFLATED) as jar:
  for k,v in d.items():jar.writestr(k,v)
