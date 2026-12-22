"""종료한 전용 서버 또는 게임 인스턴스의 설치·백업·복원 도구."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import tempfile
from zipfile import ZipFile


def digest(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def index(root):
    result = {}
    for base, dirs, files in os.walk(root, onerror=fail):
        for name in dirs + files:
            p = Path(base) / name
            if p.is_symlink() or getattr(p, 'is_junction', lambda: False)() or p.is_mount():
                raise ValueError(f'연결된 경로 발견 {p}')
            if not p.is_dir() and not p.is_file():
                raise ValueError(f'특수 파일 발견 {p}')
            result[p.relative_to(root).as_posix()] = None if p.is_dir() else digest(p)
    return result


def fail(error):
    raise error


def install(stage, package, side):
    folder, names = ('plugins', ['CharacterGate', 'CustomEnchants']) if side == 'server' else ('mods', ['CharacterMap-Fabric'])
    dest = stage / folder
    dest.mkdir(exist_ok=True)
    with ZipFile(package) as z:
        for name in names:
            pattern = re.escape(name) + r'-[0-9][0-9A-Za-z.+_-]*\.jar'
            matches = [n for n in z.namelist() if re.fullmatch(side + '/' + folder + '/' + pattern, n)]
            if len(matches) != 1 or z.getinfo(matches[0]).file_size > 64 * 1024**2:
                raise ValueError(f'설치 파일 확인 필요 {name}')
            for old in dest.iterdir():
                if re.fullmatch(pattern, old.name):
                    # 잘못된 이름으로 저장된 다른 플러그인은 지우지 않는다.
                    validate(old, name)
                    old.unlink()
            path = dest / Path(matches[0]).name
            path.write_bytes(z.read(matches[0]))
            validate(path, name)


def validate(path, name):
    entry = {'CharacterGate': 'gate/Gate.class', 'CharacterMap-Fabric': 'cgmap/Bridge.class',
             'CustomEnchants': 'dev/timca/customenchants/CustomEnchantsPlugin.class'}[name]
    with ZipFile(path) as jar:
        if entry not in jar.namelist() or jar.testzip():
            raise ValueError(f'JAR 검증 실패 {name}')


def apply(root, action, source=None):
    if root.is_symlink() or getattr(root, 'is_junction', lambda: False)():
        raise ValueError('실제 폴더를 지정하세요')
    root = root.resolve(strict=True)
    if root in (Path.home(), root.parent) or root in (Path.cwd(), *Path.cwd().parents):
        raise ValueError('설치 대상 밖에서 실행하세요')
    if not root.is_dir() or root.is_mount():
        raise ValueError('일반 전용 폴더가 필요합니다')
    lock = root.with_name('.' + root.name + '.cg-lock')
    lock.mkdir()
    try:
        base = root.with_name('.' + root.name + '.cg-backups')
        if base.is_symlink() or getattr(base, 'is_junction', lambda: False)():
            raise ValueError('백업 위치 오류')
        base.mkdir(mode=0o700, exist_ok=True)
        before = index(root)
        original, expected = root, before
        if action == 'restore':
            snap = source.resolve(strict=True)
            if snap.parent != base or (snap / 'data').is_symlink():
                raise ValueError('다른 인스턴스의 백업')
            original = snap / 'data'
            expected = json.loads((snap / 'sha256.json').read_text(encoding='utf8'))
            if index(original) != expected:
                raise ValueError('백업 손상')
        with tempfile.TemporaryDirectory(dir=base) as temp:
            stage = Path(temp) / 'data'
            shutil.copytree(original, stage, symlinks=True)
            if index(stage) != expected:
                raise ValueError('복사 검증 실패')
            if action in ('server','client'):
                install(stage, source, action)
            after = index(stage)
            if index(root) != before:
                raise RuntimeError('원본 변경 감지. 게임과 서버를 종료하세요')
            backup = Path(tempfile.mkdtemp(prefix='snapshot-', dir=base))
            (backup / 'sha256.json').write_text(json.dumps(before), encoding='utf8')
            if action == 'backup':
                stage.rename(backup / 'data')
            else:
                print('복구 위치', backup, flush=True)
                root.rename(backup / 'data')
                try:
                    stage.rename(root)
                    if index(root) != after:
                        raise RuntimeError('설치 검증 실패')
                except BaseException:
                    if root.exists():
                        root.rename(stage)
                    (backup / 'data').rename(root)
                    raise
            return backup
    finally:
        lock.rmdir()


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=['server','client','backup','restore'])
    parser.add_argument('root', type=Path)
    parser.add_argument('source', type=Path, nargs='?')
    parser.add_argument('--stopped', action='store_true', required=True, help='게임과 서버 종료 확인')
    args = parser.parse_args()
    if (args.action == 'backup') != (args.source is None):
        parser.error('설치 ZIP 또는 복원할 백업 폴더를 지정하세요')
    print('작업 완료. 백업', apply(args.root, args.action, args.source))
