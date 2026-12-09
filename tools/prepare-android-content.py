"""Validate and package existing validated assets; never calls a network or TTS API."""
from pathlib import Path
import json,hashlib,shutil,re,subprocess
from xml.sax.saxutils import escape
ROOT=Path(__file__).resolve().parent.parent
SUPPORTED_LOCALES=('en','ja')

def prepare():
    cards=json.loads((ROOT/'assets/photos/cards.json').read_text())
    sources={p['file']:p for p in json.loads((ROOT/'assets/photos/sources.json').read_text())}
    quiz=json.loads((ROOT/'assets/quiz/situation-quiz.json').read_text())['questions']
    manifest=json.loads((ROOT/'assets/audio/manifest.json').read_text())
    assert len(cards)==180 and len(quiz)==50
    out=ROOT/'android/app/build/generated/signContent/assets';out.mkdir(parents=True,exist_ok=True)
    hashes=set()
    for c in cards:
        assert re.fullmatch(r'assets/photos/photo-\d{2,3}\.jpg',c['photo'])
        p=sources[c['photo']];b=(ROOT/c['photo']).read_bytes();h=hashlib.sha256(b).hexdigest()
        assert h==p['sha256'] and h not in hashes;hashes.add(h)
        assert p.get('contentOrigin')=='ai-generated'
        x,y,w,h=c['box'];assert x>=0 and y>=0 and w>0 and h>0 and x+w<=1.000001 and y+h<=1.000001
        c.update(width=p['width'],height=p['height'])
        dest=out/c['photo'];dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(ROOT/c['photo'],dest)
    audio={}
    for e in manifest['entries']:
        assert re.fullmatch(r'assets/audio/[a-f0-9]{24}\.mp3',e['file'])
        b=(ROOT/e['file']).read_bytes();assert hashlib.sha256(b).hexdigest()==e['sha256']
        audio[e['text']]=e['file'];dest=out/e['file'];dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(ROOT/e['file'],dest)
    listed_audio={e['file'] for e in manifest['entries']}
    for generated_audio in (out/'assets/audio').glob('*.mp3'):
        if generated_audio.relative_to(out).as_posix() not in listed_audio:
            generated_audio.unlink()
    locales={}
    for locale in SUPPORTED_LOCALES:
        pack=ROOT/f'content/locales/{locale}.json'
        locale=pack.stem
        assert re.fullmatch(r'[a-z]{2,3}(?:-[A-Za-z0-9]{2,8})*',locale)
        data=json.loads((ROOT/f'content/locales/{locale}.json').read_text())
        assert set(data['cards'])=={c['id'] for c in cards},locale
        assert set(data['quiz'])=={q['id'] for q in quiz},locale
        for q in quiz:
            t=data['quiz'][q['id']];assert set(t['choices'])=={a['id'] for a in q['choices']}
            assert t['prompt'].strip() and t['explanation'].strip() and len(set(t['choices'].values()))==4
        for t in data['cards'].values():assert t['gloss'].strip() and t['tip'].strip()
        locales[locale]=data
    assert tuple(locales)==SUPPORTED_LOCALES
    resources=ROOT/'android/app/build/generated/signContent/res'
    if resources.exists():shutil.rmtree(resources)
    for locale,data in locales.items():
        folder=resources/('values' if locale=='en' else ('values-'+locale if '-' not in locale else 'values-b+'+locale.replace('-','+')));folder.mkdir(parents=True,exist_ok=True)
        def xml_text(value):return escape(value).replace("'", "\\'").replace('"','\\"')
        entries='\n'.join(f'<string name="ui_{key}" formatted="false">{xml_text(value)}</string>' for key,value in sorted(data['ui'].items()))
        (folder/'strings.xml').write_text('<resources>\n'+entries+'\n</resources>\n')
    assert all(set(data['ui'])==set(locales['en']['ui']) for data in locales.values())
    xml=resources/'xml';xml.mkdir(exist_ok=True)
    (xml/'locales_config.xml').write_text('<locale-config xmlns:android="http://schemas.android.com/apk/res/android">'+''.join(f'<locale android:name="{locale}"/>' for locale in locales)+'</locale-config>')
    bundle={'cards':cards,'questions':quiz,'audio':audio,'locales':locales,'attribution':{k:manifest.get(k) for k in ['source','generated_by','voice_name','model']}}
    (out/'catalog.json').write_text(json.dumps(bundle,ensure_ascii=False,separators=(',',':')))
    print(f'PASS: 180 photos, 50 quizzes, {len(audio)} audio files, en/ja packs; no regeneration')
if __name__=='__main__':prepare()
