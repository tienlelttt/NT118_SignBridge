"""Fetch the 46 pinned source videos into an ignored data directory.

python tools/fingerspelling/fetch.py --data ._submission/fingerspelling
Then run train.py using the commands in SOURCE.txt. Requires network; no login.
"""
import argparse
import hashlib
import json
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BASE = 'https://www.kaggle.com/api/v1/datasets/download/aresusayhi/vsl-vietnamese-sign-languages/'


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--data', type=Path, required=True)
    args = parser.parse_args()
    rows = json.loads((ROOT / 'alphabet_manifest.json').read_text(encoding='utf-8'))
    videos = args.data / 'videos'
    videos.mkdir(parents=True, exist_ok=True)
    for row in rows:
        target = videos / row['VIDEO']
        if target.name != row['VIDEO'] or '/' in row['VIDEO'] or '\\' in row['VIDEO']:
            raise ValueError('Invalid source filename')
        if not target.exists():
            request = urllib.request.Request(BASE + urllib.parse.quote('Dataset/Videos/' + row['VIDEO'], safe=''),
                                             headers={'User-Agent': 'SignBridge-data-fetch/1.0'})
            with urllib.request.urlopen(request, timeout=120) as response:
                content = response.read(row['bytes'] + 1)
            if len(content) != row['bytes'] or hashlib.sha256(content).hexdigest() != row['sha256']:
                raise ValueError('Source changed: ' + row['VIDEO'])
            target.write_bytes(content)
        if hashlib.sha256(target.read_bytes()).hexdigest() != row['sha256']:
            raise ValueError('Corrupt cached source: ' + row['VIDEO'])
        print(row['VIDEO'], 'verified')
    (args.data / 'alphabet_manifest.json').write_text(json.dumps(rows, ensure_ascii=False, indent=2), encoding='utf-8')


if __name__ == '__main__':
    main()
