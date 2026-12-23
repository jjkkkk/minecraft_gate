from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase, main
from unittest.mock import patch
from zipfile import BadZipFile
import manage

package = Path('.build/CharacterGate-2.12.1-beta.1-Paper26.2.zip')
old = Path('releases/CharacterGate-2.7.8-Paper26.2.zip')


class UpdateTests(TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name) / '테스트'
        self.root.mkdir()
        for name in ('world/level.dat','plugins/CharacterGate/backpacks/sample.yml',
                     'plugins/CustomEnchants/config.yml','config/options.txt','mods/unrelated.jar'):
            file = self.root / name
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_bytes(bytes(range(256)))

    def roundtrip(self, side, folder, count):
        initial = manage.index(self.root)
        first = manage.apply(self.root, side, old)
        previous = manage.index(self.root)
        backup = manage.apply(self.root, side, package)
        current = manage.index(self.root)
        self.assertNotEqual(previous, current)
        self.assertEqual(len(current), len(initial) + count)
        for path, value in initial.items():
            self.assertEqual(value, current[path])
        self.assertEqual(len(list((self.root/folder).glob('Character*.jar'))), 1)
        reverse = manage.apply(self.root,'restore',backup)
        self.assertEqual(manage.index(self.root),previous)
        self.assertEqual(manage.index(reverse/'data'),current)
        manage.apply(self.root,'restore',first)
        self.assertEqual(manage.index(self.root),initial)

    def test_server(self):
        self.roundtrip('server','plugins',2)

    def test_client(self):
        self.roundtrip('client','mods',1)

    def test_corrupt_snapshot(self):
        before = manage.index(self.root)
        snap = manage.apply(self.root,'backup')
        (snap/'data/world/level.dat').write_bytes(b'broken')
        with self.assertRaises(ValueError):
            manage.apply(self.root,'restore',snap)
        self.assertEqual(before,manage.index(self.root))

    def test_invalid_package(self):
        before = manage.index(self.root)
        with self.assertRaises(BadZipFile):
            manage.apply(self.root,'server',self.root/'world/level.dat')
        self.assertEqual(before,manage.index(self.root))

    def test_rollback(self):
        before = manage.index(self.root)
        rename = Path.rename
        def fail_once(src,dst):
            if dst == self.root and not src.parent.name.startswith('snapshot-'):
                raise OSError('교체 실패')
            return rename(src,dst)
        with patch.object(Path,'rename',fail_once), self.assertRaises(OSError):
            manage.apply(self.root,'server',package)
        self.assertEqual(before,manage.index(self.root))

    def test_link(self):
        (self.root/'alias').symlink_to(self.root/'world',target_is_directory=True)
        with self.assertRaises(ValueError):
            manage.apply(self.root,'backup')


if __name__ == '__main__':
    main()
