"""Build an owner-only handoff from two reviewed revisions, never a directory dump."""
import argparse
import hashlib
import io
import json
import re
import subprocess
import zipfile
from pathlib import Path, PurePosixPath

OLD = 'd8f75ce150d9d681d31261307826e5cc4c75a678'
APK = 'Mori-0.3.11-arm64-unconfigured.apk'
SPEECH = [
    'jna-5.13.0.aar', 'vosk-android-0.3.47.aar', 'sherpa-onnx-1.12.14.aar',
    *('vits-icefall-zh-aishell3/' + n for n in
      'date.fst lexicon.txt model.onnx number.fst phone.fst tokens.txt'.split()),
    *('vosk-model-small-cn-0.22/' + n for n in
      ('README am/final.mdl conf/mfcc.conf conf/model.conf graph/disambig_tid.int graph/Gr.fst '
       'graph/HCLr.fst graph/phones/word_boundary.int ivector/final.dubm ivector/final.ie '
       'ivector/final.mat ivector/global_cmvn.stats ivector/online_cmvn.conf ivector/splice.conf').split()),
]
DENY = re.compile(rb'(?:\b(?:ghp_|github_pat_|sk-[a-zA-Z0-9]|xox[bap]-|xapp-)[\w-]{15,}|-----BEGIN [A-Z ]*PRIVATE KEY-----|https?://(?!(?:127\.|0\.0\.0\.0|192\.168\.|10\.))\d+\.\d+\.\d+\.\d+|[?&](?:sig|access_token)=\w{16,})')

def digest(data):
    return hashlib.sha256(data).hexdigest()

def git(root, *args):
    return subprocess.check_output(['git', '-C', str(root), *args])

def audit(name, data):
    path = PurePosixPath(name)
    if path.is_absolute() or '..' in path.parts or '\\' in name or ':' in name:
        raise ValueError(name)
    if path.suffix in {'.db', '.sqlite3', '.pem', '.log', '.jks', '.keystore'} or path.name in {'.env', 'local.properties'}:
        raise ValueError('local artifact: ' + name)
    if path.suffix not in {'.png','.webp','.jar','.aar','.apk','.fst','.onnx','.mdl','.dubm','.ie','.mat'} and DENY.search(data):
        raise ValueError('check content of ' + name)

def make(old, folder, rev):
    root = Path(__file__).resolve().parents[1]
    new = git(root, 'rev-parse', '--verify', rev+'^{commit}').decode().strip()
    apk = (folder / APK).read_bytes()
    with zipfile.ZipFile(io.BytesIO(apk)) as f:
        for item in f.namelist():
            if re.fullmatch(r'classes\d*\.dex',item) and DENY.search(f.read(item)):
                raise ValueError('review network defaults in compiled APK')
    hashes = {}
    archive = folder / 'WhaleIsle-handoff-20261223.zip'
    with zipfile.ZipFile(archive, 'w', zipfile.ZIP_DEFLATED, compresslevel=4) as out:
        def put(name, data):
            audit(name, data)
            if name in hashes:
                raise ValueError('duplicate path ' + name)
            hashes[name] = digest(data)
            out.writestr(name, data)
        for name, path, sha in [('Mori',old,OLD),('WhaleIsle',root,new)]:
            with zipfile.ZipFile(io.BytesIO(git(path, 'archive', '--format=zip', sha))) as src:
                for item in src.infolist():
                    if not item.is_dir():
                        put(name + '/' + item.filename, src.read(item))
        for n in SPEECH:
            p = old/'work'/'asr'/n
            if not p.resolve().is_relative_to((old/'work'/'asr').resolve()):
                raise ValueError(n)
            put('Mori/work/asr/'+n,p.read_bytes())
        put('Android/'+APK, apk)
        put('README.md',git(root,'show',new+':docs/handoff.md'))
        put('sources.json',json.dumps({'Mori':OLD, 'WhaleIsle':new},indent=2).encode())
        out.writestr('SHA256SUMS.txt', ''.join(f'{h}  {n}\n' for n,h in sorted(hashes.items())))
    with zipfile.ZipFile(archive) as f:
        if f.testzip() or any(digest(f.read(n))!=h for n,h in hashes.items()):
            raise ValueError('archive damaged')
    (folder/'SHA256SUMS.txt').write_text(
        f'{digest(apk)}  {APK}\n{digest(archive.read_bytes())}  {archive.name}\n',encoding='ascii')
    print('verified files',len(hashes),'bytes',archive.stat().st_size)

if __name__=='__main__':
    cli=argparse.ArgumentParser()
    cli.add_argument('mori',type=Path)
    cli.add_argument('folder',type=Path)
    cli.add_argument('--rev',default='handoff-20261223')
    cfg=cli.parse_args()
    make(cfg.mori,cfg.folder,cfg.rev)
