"""소스에서 컴파일한 클래스와 리소스만 패키징한다."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

build = Path('.build')
for module, packages, path in [
    ('gate', ['gate'], 'server/plugins/CharacterGate-2.12.1-beta.1.jar'),
    ('enchants', ['dev','addon'], 'server/plugins/CustomEnchants-2.1.2-ko.12.jar'),
    ('client', ['cgmap','cafe'], 'client/mods/CharacterMap-Fabric-26.2-1.11.1-beta.1.jar')
]:
    target = build / 'dist' / path
    target.parent.mkdir(parents=True, exist_ok=True)
    classes = build / path.split('/')[0]
    resources = Path('resources') / module
    with ZipFile(target, 'w') as jar:
        for base, folder, pattern in [(resources, resources, '*')] + [(classes, classes/p, '*.class') for p in packages]:
            for f in sorted(folder.rglob(pattern)):
                if f.is_file():
                    jar.writestr(ZipInfo(f.relative_to(base).as_posix()), f.read_bytes(), ZIP_DEFLATED)
