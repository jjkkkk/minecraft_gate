from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path('.build/dist')
files = {
    'server/plugins/CharacterGate-2.12.1-beta.1.jar': 'gate/Diagnostics.class',
    'server/plugins/CustomEnchants-2.1.2-ko.12.jar': 'dev/timca/customenchants/listener/LumberjackListener.class',
    'client/mods/CharacterMap-Fabric-26.2-1.11.1-beta.1.jar': 'cgmap/InputSupport$KeyboardState.class',
}
with ZipFile('.build/CharacterGate-2.12.1-beta.1-Paper26.2.zip', 'w', ZIP_DEFLATED) as out:
    for name, required in files.items():
        with ZipFile(root / name) as jar:
            if jar.testzip() or required not in jar.namelist():
                raise ValueError(name)
        out.write(root / name, name)
    out.write('INSTALL.md')
    out.write('manage.py')
