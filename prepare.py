"""외부 라이브러리 폴더에서 검증된 의존성만 골라 복사한다."""
import hashlib
import sys
from pathlib import Path
import shutil

def sha(file):
    with file.open('rb') as f:
        return hashlib.file_digest(f,'sha256').hexdigest()

root = Path(__file__).resolve().parent
wanted = [line.split(' ', 2) for line in (root/'dependencies.lock').read_text().splitlines()]
missing = {h for _, h, _ in wanted}
found = {}
for folder in map(Path, sys.argv[1:]):
    for file in folder.rglob('*.jar'):
        h = sha(file)
        if h in missing:
            found[h] = file
            missing.remove(h)
if missing:
    sys.exit('필요한 라이브러리 없음 '+', '.join(n for _,h,n in wanted if h in missing))
for side,h,name in wanted:
    dest = root/'.deps'/side/name
    dest.parent.mkdir(parents=True,exist_ok=True)
    if dest.exists() and sha(dest) != h:
        sys.exit('기존 의존성 충돌 '+name)
    if not dest.exists():
        shutil.copyfile(found[h], dest)
