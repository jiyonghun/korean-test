import unittest,json,importlib.util,re
from pathlib import Path
class ContentTests(unittest.TestCase):
 def test_localized_content_is_complete_and_keeps_answer_ids(self):
  spec=importlib.util.spec_from_file_location('prepare',Path(__file__).with_name('prepare-android-content.py'));m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);m.prepare()
  b=json.loads((m.ROOT/'android/app/build/generated/signContent/assets/catalog.json').read_text())
  self.assertEqual(['en','ja'],sorted(b['locales']))
  for locale in ['en','ja']:
   for q in b['questions']:
    self.assertIn(q['correctChoiceId'],b['locales'][locale]['quiz'][q['id']]['choices'])
 def test_geometry_fixture_tracks_the_current_photo_catalog(self):
  root=Path(__file__).resolve().parent.parent
  cards=json.loads((root/'assets/photos/cards.json').read_text())
  sources={x['file']:x for x in json.loads((root/'assets/photos/sources.json').read_text())}
  rows=(root/'android/app/src/test/resources/photo-bounds.tsv').read_text().strip().splitlines()
  self.assertEqual(len(cards),len(rows))
  for c,line in zip(cards,rows):
   p=sources[c['photo']]
   self.assertEqual([float(p['width']),float(p['height']),*map(float,c['box']),float(len(c['korean']))],list(map(float,line.split('\t'))),c['id'])
 def test_numeric_formats_preserve_arguments_in_every_language(self):
  root=Path(__file__).resolve().parent.parent/'content/locales'
  packs={p.stem:json.loads(p.read_text())['ui'] for p in root.glob('*.json')}
  for key,value in packs['en'].items():
   args=sorted(re.findall(r'%([1-9]\d*)\$([ds])',value))
   for lang,pack in packs.items():
    self.assertEqual(args,sorted(re.findall(r'%([1-9]\d*)\$([ds])',pack[key])),(lang,key))
if __name__=='__main__':unittest.main()
