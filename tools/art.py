# Gives the new units, districts and doctrines pictures by copying Unciv's own ones under new names.
# Usage: python3 art.py <folder with the .atlas and .png files from Unciv.jar> <mod folder>
import sys, os, glob
from PIL import Image
src, mod = sys.argv[1], sys.argv[2]
regions = {}
for a in glob.glob(os.path.join(src, '*.atlas')):
    page = name = None
    for line in open(a, encoding='utf-8').read().split('\n'):
        if not line.strip(): page = None; continue
        if page is None: page = line.strip(); continue
        if line.startswith('  '):
            k, v = line.strip().split(':', 1)
            if name: regions[name][k] = v.strip()
        elif ':' not in line:
            name = line; regions[name] = {'page': os.path.join(src, page)}
UNITS = {'Medium Tank': 'Tank', 'Panther Tank': 'Panzer', 'Heavy Howitzer': 'Artillery', 'Assault Infantry': 'Infantry',
         'Advanced Fighter': 'Fighter', 'Heavy Bomber': 'Bomber', 'Heavy Anti-Tank Gun': 'Anti-Tank Gun', 'Motorized Infantry': 'Marine', 'Medical Truck': 'Worker', 'Field Marshal': 'Great General'}
BUILDINGS = {'Barracks District': 'Barracks', 'Tank Works': 'Factory', 'Aircraft Works': 'Workshop', 'Arsenal': 'Arsenal', 'Shipyard': 'Seaport',
             'Airfield': 'Military Base', 'Oil Field': 'Forge', 'Town District': 'Market', 'Fortress District': 'Castle', 'Laboratory': 'Research Lab',
             'Ammunition Works': 'Armory', 'Rail Station': 'Stock Exchange', 'Bridge': 'Harbor', 'Small Town': 'Monument', 'War Factory': 'Factory', 'Research Institute': 'Public School'}
want = []
for new, old in UNITS.items():
    for name in list(regions):
        folder, _, base = name.rpartition('/')
        if base == old or (base.startswith(old + '-') and folder.endswith('Units')):
            want.append((folder + '/' + new + base[len(old):], name))
for new, old in BUILDINGS.items(): want.append(('BuildingIcons/' + new, 'BuildingIcons/' + old))
PROMOTIONS = {'Urban Warfare': 'Volley', 'River Training': 'Amphibious', 'Fortification': 'Cover I', 'Flanking': 'Charge',
              'Open Field': 'Shock I', 'Rough Terrain': 'Drill I', 'Tank Hunter': 'Ambush I', 'Breakthrough': 'Blitz', 'Field Medic': 'Medic',
              'Gunnery': 'Accuracy I', 'Interceptor': 'Interception I', 'Dogfighter': 'Dogfighting I', 'Ground Support': 'Bombardment I',
              'Strategic Bombing': 'Siege I', 'Fleet Action': 'Targeting I', 'Shore Raiding': 'Coastal Raider I'}
for new, old in PROMOTIONS.items():
    want.append(('UnitPromotionIcons/' + new, 'UnitPromotionIcons/' + old.removesuffix(' I')))  # one picture for all levels
print('promotion icons missing:', [o for o in PROMOTIONS.values() if 'UnitPromotionIcons/' + o.removesuffix(' I') not in regions])
want.append(('ResourceIcons/Ammunition', 'ResourceIcons/Iron'))
want = [(n, o) for n, o in want if o in regions]
pages, crops = {}, {}
def crop(o):
    r = regions[o]
    pages.setdefault(r['page'], Image.open(r['page']).convert('RGBA'))
    x, y = map(int, r['xy'].split(',')); w, h = map(int, r['size'].split(','))
    return pages[r['page']].crop((x, y, x + w, y + h))
for _, o in want: crops.setdefault(o, crop(o))
W, x, y, row, pos = 2048, 2, 2, 0, {}
for o, im in sorted(crops.items(), key=lambda c: -c[1].height):
    if x + im.width + 2 > W: x, y, row = 2, y + row + 4, 0
    pos[o] = (x, y); x += im.width + 4; row = max(row, im.height)
H = 1
while H < y + row + 2: H *= 2
sheet = Image.new('RGBA', (W, H))
for o, (px, py) in pos.items(): sheet.paste(crops[o], (px, py))
sheet.save(os.path.join(mod, 'game.png'))
out = ['', 'game.png', 'size: %d, %d' % (W, H), 'format: RGBA8888', 'filter: MipMapLinearLinear, Linear', 'repeat: none']
for new, o in want:
    r, (px, py) = regions[o], pos[o]
    out += [new, '  rotate: false', '  xy: %d, %d' % (px, py)] + ['  %s: %s' % (k, r[k]) for k in ('size', 'orig', 'offset', 'index')]
open(os.path.join(mod, 'game.atlas'), 'w', encoding='utf-8').write('\n'.join(out) + '\n')
missing = [n for n in list(UNITS) if not any(w[0].endswith('UnitIcons/' + n) for w in want)]
print('pictures:', len(want), 'missing unit icons:', missing, 'missing buildings:', [b for b, o in BUILDINGS.items() if 'BuildingIcons/' + o not in regions])
