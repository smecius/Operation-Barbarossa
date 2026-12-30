# Builds the scenario's own ruleset from Unciv's Gods & Kings rules.
# Usage: python3 ruleset.py <"jsons/Civ V - Gods & Kings" folder> <output jsons folder>
import json, json5, os, sys
src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
data = {f: json5.loads(open(os.path.join(src, f), encoding='utf-8').read()) for f in os.listdir(src) if f.endswith('.json')}

def add(o, *u): o['uniques'] = o.get('uniques', []) + list(u)
KEEP = "Never destroyed when the city is captured"

# ---- districts: each is a building that is placed by the scenario and can never be built
def district(name, **kw):
    u = ["Unbuildable", KEEP] + kw.pop('uniques', [])
    return dict(name=name, cost=1, maintenance=0, uniques=u, **kw)
districts = [
    district("Barracks District", production=14, gold=5),
    district("Tank Works", production=24, gold=5),
    district("Aircraft Works", production=24, gold=5),
    district("Arsenal", production=18, gold=5),
    district("Shipyard", production=20, gold=5),
    district("Airfield", gold=5, uniques=["Can carry [8] extra [Air] units"]),
    district("Oil Field", gold=8, uniques=["Provides [1] [Oil]"]),
    district("Town District", production=6, gold=28),
    district("Fortress District", gold=5, cityStrength=30, cityHealth=150),
    district("Laboratory", science=20, gold=1),
    district("Ammunition Works", gold=3, uniques=["Provides [3] [Ammunition]"]),
    district("Rail Station", gold=6, uniques=["[-100]% [" + s + "] [in this city]" for s in ("Food", "Production", "Science", "Culture", "Faith")]),
    district("Small Town", gold=2, uniques=["[-100]% [" + s + "] [in this city]" for s in ("Food", "Production", "Science", "Culture", "Faith")]),
    district("Bridge", cityHealth=50, uniques=["[-100]% [" + s + "] [in this city]" for s in ("Food", "Production", "Gold", "Science", "Culture", "Faith")]),
]
# research institutes exist only on the small map, next to its few laboratories
districts.append(district("Research Institute", science=20))
for d in districts:
    if d['name'] in ("Barracks District", "Tank Works", "Aircraft Works", "Arsenal", "Shipyard"): d['uniques'].append("War Industry")
for b in data['Buildings.json']:
    if b['name'] == 'Palace': continue
    if 'Unbuildable' not in b.get('uniques', []): add(b, "Unbuildable")
data['Buildings.json'] += districts
# the one structure the player can build: more production where units are made
data['Buildings.json'].append({"name": "War Factory", "cost": 200, "maintenance": 0, "production": 3,
    "uniques": ["[+50]% [Production] [in this city]", "Can only be built <in cities with a [War Industry]>", KEEP]})

# ---- infantry that supports tanks: lorries from the start, half-tracks after research
SUPPORT = "Infantry Support"
for u in data['Units.json']:
    if u['name'] == 'Mechanized Infantry':
        u.update(strength=80, movement=5, cost=500, uniques=[x for x in u['uniques'] if x != 'Unbuildable'] + [SUPPORT, "Costs [3] [Oil]"])
data['Units.json'].append({"name": "Motorized Infantry", "unitType": "Gunpowder", "movement": 4, "strength": 65, "cost": 400,
    "attackSound": "shot", "uniques": [SUPPORT, "Costs [2] [Oil]"]})

# ---- units: every kind of unit can only come from its own kind of district
FROM = {"Infantry": "Barracks District", "Great War Infantry": "Barracks District", "Machine Gun": "Barracks District",
        "Motorized Infantry": "Barracks District", "Mechanized Infantry": "Barracks District",
        "Tank": "Tank Works", "Panzer": "Tank Works", "Fighter": "Aircraft Works", "Bomber": "Aircraft Works",
        "Artillery": "Arsenal", "Anti-Tank Gun": "Arsenal", "Anti-Aircraft Gun": "Arsenal",
        "Destroyer": "Shipyard", "Submarine": "Shipyard", "Battleship": "Shipyard", "Worker": "Town District"}
for u in data['Units.json']:
    n = u['name']
    if n in FROM:
        u.pop('obsoleteTech', None); u.pop('upgradesTo', None)
        add(u, "Only available <in cities with a [%s]>" % FROM[n])
    elif 'Unbuildable' not in u.get('uniques', []):
        add(u, "Unbuildable")


# ---- ammunition: a stockpile filled by Ammunition Works; heavy guns use one per fight and cannot fire without it
data['TileResources.json'].append({"name": "Ammunition", "resourceType": "Strategic", "uniques": ["Stockpiled"]})
AMMO = ["Cannot attack <when below [1] [Ammunition]>", "Instantly consumes [1] [Ammunition] <upon entering combat>"]

units = {u['name']: u for u in data['Units.json']}
add(units['Artillery'], *AMMO)
# artillery breaks units that have dug in with Fortify (needs Unciv 5.0.10). Heavy Howitzers copy this.
add(units['Artillery'], "[+35]% Strength <vs [Fortified] units> <when attacking>")
# machine guns reach two tiles but have to be set up first
units['Machine Gun']['range'] = 2
add(units['Machine Gun'], "Must set up to ranged attack")

# ---- oil is stockpiled: fields add to the stock, machines take from it when built
for r in data['TileResources.json']:
    if r['name'] == 'Oil': r['uniques'] = r.get('uniques', []) + ["Stockpiled"]
for u in data['Units.json']:
    if u.get('requiredResource') == 'Oil':
        del u['requiredResource']; add(u, "Costs [%d] [Oil]" % (8 if u['name'] == 'Battleship' else 4))
for n in data['Nations.json']:
    if n['name'] == 'Germany': add(n, "[+20]% [Production] [in all cities]")

# ---- research: the old tree is already known; a short new one improves the armies
removed = set()
tree = []
for column in data['Techs.json']:
    if column['columnNumber'] <= 13: tree.append(column)
    else: removed |= {t['name'] for t in column['techs']}
NEW = [("Sloped Armour", 1), ("Heavy Howitzers", 3), ("Assault Weapons", 5), ("Aero Engines", 7), ("High Velocity Guns", 9), ("Half-Tracks", 11)]
tree.append({"columnNumber": 14, "era": "Atomic era", "techCost": 1500, "buildingCost": 300, "wonderCost": 1000,
             "techs": [{"name": n, "row": r, "prerequisites": ["Combined Arms"]} for n, r in NEW]})
# repeatable research. A timed unique is used (with a very long time) because it stacks and is kept in saves,
# while the plain bonus of a repeated tech falls back to one level after loading
tree.append({"columnNumber": 15, "era": "Atomic era", "techCost": 2500, "buildingCost": 300, "wonderCost": 1000,
             "techs": [{"name": "Veteran Cadres", "row": 5, "prerequisites": [n for n, r in NEW],
                        "uniques": ["Can be continually researched", "[+3]% Strength <for [All] units> <for [100000] turns>"]}]})
data['Techs.json'] = tree
def clean(o):
    if isinstance(o, list): return [clean(x) for x in o if not (isinstance(x, str) and any("[" + t + "]" in x for t in removed))]
    if isinstance(o, dict): return {k: clean(v) for k, v in o.items() if not (k in ('requiredTech', 'obsoleteTech', 'revealedBy') and v in removed)}
    return o
for f in data:
    if f != 'Techs.json': data[f] = clean(data[f])
units = {u['name']: u for u in data['Units.json']}

def upgrade(old, name, tech, strength=15, move=0, extra=(), **kw):
    o = units[old]
    n = json.loads(json.dumps(o))
    n.update(name=name, requiredTech=tech, strength=o['strength'] + strength, cost=int(o.get('cost', 300) * 1.2), **kw)
    if 'rangedStrength' in o: n['rangedStrength'] = o['rangedStrength'] + strength
    if move: n['movement'] = o['movement'] + move
    n['uniques'] = n.get('uniques', []) + list(extra)
    n.pop('uniqueTo', None); n.pop('upgradesTo', None); n.pop('replaces', None)
    data['Units.json'].append(n); units[name] = n
    o['upgradesTo'] = name; o['obsoleteTech'] = tech
    return n
upgrade('Tank', 'Medium Tank', 'Sloped Armour', move=1)
upgrade('Panzer', 'Panther Tank', 'Sloped Armour', move=1)
units['Panther Tank']['uniqueTo'] = 'Germany'; units['Panther Tank']['replaces'] = 'Medium Tank'
upgrade('Artillery', 'Heavy Howitzer', 'Heavy Howitzers', extra=["[+1] Range"])
upgrade('Infantry', 'Assault Infantry', 'Assault Weapons')
upgrade('Fighter', 'Advanced Fighter', 'Aero Engines')
upgrade('Bomber', 'Heavy Bomber', 'Aero Engines')
upgrade('Anti-Tank Gun', 'Heavy Anti-Tank Gun', 'High Velocity Guns')
units['Great War Infantry']['upgradesTo'] = 'Infantry'
units['Mechanized Infantry']['requiredTech'] = 'Half-Tracks'
units['Motorized Infantry'].update(upgradesTo='Mechanized Infantry', obsoleteTech='Half-Tracks')

# ---- medical truck: nearby units heal faster
data['Units.json'].append({"name": "Medical Truck", "unitType": "Civilian", "movement": 4, "cost": 150,
    "uniques": ["All adjacent units heal [15] HP when healing", "Can only be built <in cities with a [Town District]>"]})

# ---- field marshals: a weaker but much wider general's aura; only those the scenario starts with
data['Units.json'].append({"name": "Field Marshal", "unitType": "Civilian", "movement": 3,
    "uniques": ["[+10]% Strength bonus for [Military] units within [7] tiles", "Unbuildable", "Uncapturable"]})

# "Can only be built" (unlike "Only available") still lets units in the field upgrade
for u in data['Units.json']:
    n = u['name']
    base = {'Medium Tank': 'Tank', 'Panther Tank': 'Panzer', 'Heavy Howitzer': 'Artillery', 'Assault Infantry': 'Infantry',
            'Advanced Fighter': 'Fighter', 'Heavy Bomber': 'Bomber', 'Heavy Anti-Tank Gun': 'Anti-Tank Gun'}.get(n, n)
    if base in FROM:
        u['uniques'] = [x for x in u['uniques'] if not x.startswith('Only available')]
        add(u, "Can only be built <in cities with a [%s]>" % FROM[base])

# ---- doctrines: culture comes only from fighting, and only one of the three paths can be taken
for b in data['Buildings.json']:
    b.pop('culture', None)
# each path: an opening bonus, four shared steps, then one of two branches of four steps.
# Unciv needs a last "Complete" entry; with exclusive branches it can never be reached, so it gives nothing
def doctrine(name, opener, shared, branches):
    others = [x for x in ("Mobile Warfare", "Mass Assault", "Superior Firepower", "Grand Battleplan") if x != name]
    policies = []
    def chain(steps, row, column, first, lock=None):
        prev = first
        for i, (n, u) in enumerate(steps):
            p = {"name": n, "row": row + i, "column": column, "uniques": list(u)}
            if prev: p["requires"] = [prev]
            if i == 0 and lock: p["uniques"].append("Only available <before adopting [%s]>" % lock)
            policies.append(p); prev = n
        return prev
    end = chain(shared, 1, 3, None)
    (a, b) = branches
    chain(a, 5, 2, end, b[0][0]); chain(b, 5, 4, end, a[0][0])
    policies.append({"name": name + " Complete", "uniques": []})
    return {"name": name, "era": "Ancient era", "priorities": {"Domination": 5},
            "uniques": opener + ["Only available <before adopting [%s]> <before adopting [%s]> <before adopting [%s]>" % tuple(others)],
            "policies": policies}
def F(u): return "<for [%s] units>" % u
ARM, INF, SUP, GUN, AIR, ALL = F("Armored"), F("Gunpowder"), F("Infantry Support"), F("Siege"), F("Air"), F("All")
ATT, DEF, OPEN, ROUGH = "<when attacking>", "<when defending>", "<when fighting in [Open terrain] tiles>", "<when fighting in [Rough terrain] tiles>"
def S(n, *c): return " ".join(("[+%d]%% Strength" % n,) + c)
def heal(n, who): return "[+%d] HP when healing %s" % (n, who)
def move(who): return "[+1] Movement " + who
def sight(who): return "[+1] Sight " + who
def build(n, who): return "[+%d]%% Production when constructing [%s] units [in all cities]" % (n, who)
def flank(n, who): return "[+%d]%% to Flank Attack bonuses %s" % (n, who)
AMMO_UP = "[+50]% [Ammunition] resource production"
data['Policies.json'] = [
    doctrine("Mobile Warfare", [S(10, ARM, ATT)],
        [("Spearheads", [move(ARM)]), ("Field Workshops", [heal(10, ARM)]),
         ("Motor Pool", [build(25, "Infantry Support")]), ("Combined Columns", [S(10, SUP, ATT)])],
        ([("Deep Penetration", [S(15, ARM, ATT)]), ("Lightning Advance", [move(ARM)]),
          ("Close Air Support", [S(20, AIR, "<vs [Land] units>")]), ("Encirclement", [flank(50, ARM), flank(50, SUP)])],
         [("Panzergrenadiers", [move(SUP)]), ("Open Country Drill", [S(15, ARM, OPEN), S(15, SUP, OPEN)]),
          ("Recovery Teams", [heal(10, ARM), heal(10, SUP)]), ("Battle Groups", [S(15, SUP, "<when adjacent to a [Armored] unit>")])])),
    doctrine("Mass Assault", [build(25, "Gunpowder")],
        [("Human Wave", [S(10, INF, ATT)]), ("Deep Reserves", ["[-25]% maintenance costs"]),
         ("Truck Columns", [build(25, "Infantry Support")]), ("Dig In", [S(15, INF, DEF)])],
        ([("Deep Battle", [flank(25, ALL)]), ("Tank Production", [build(25, "Armored")]),
          ("Mobile Groups", [move(SUP)]), ("Exploitation", ["Can move after attacking " + SUP])],
         [("People's War", [S(20, INF, ROUGH)]), ("Home Ground", [heal(10, INF)]),
          ("Militia Spirit", [build(25, "Gunpowder")]), ("Not One Step Back", [S(15, INF, DEF)])])),
    doctrine("Superior Firepower", [S(10, GUN)],
        [("Massed Batteries", [S(15, GUN)]), ("Supply Columns", [AMMO_UP]),
         ("Gun Tractors", [move(GUN)]), ("Fire Support Teams", [S(10, SUP)])],
        ([("Grand Barrage", [S(25, GUN, "<vs cities>")]), ("Forward Observers", [sight(GUN)]),
          ("Ammunition Drive", [AMMO_UP]), ("Creeping Barrage", [S(15, GUN, ATT)])],
         [("Air-Land Battle", [S(15, AIR)]), ("Aircraft Programme", [build(25, "Air")]),
          ("Air Liaison", [S(15, SUP, ATT), S(10, ARM, ATT)]), ("Air Superiority", [S(15, AIR)])])),
    doctrine("Grand Battleplan", [S(10, ALL, DEF)],
        [("Staff Planning", [S(10, ALL, "<vs [Wounded] units>")]), ("Engineers", [heal(5, ALL)]),
         ("Reserve Transport", [move(SUP)]), ("Field Intelligence", [sight(ALL)])],
        ([("Defence in Depth", [S(25, INF, DEF, "<vs [Armored] units>")]), ("Strongpoints", [S(20, F("Machine Gun"), DEF), S(15, INF, DEF)]),
          ("Field Hospitals", [heal(10, INF)]), ("Counterattack", [S(20, SUP, ATT), S(10, ARM, ATT)])],
         [("Set-Piece Offensive", [S(15, ALL, "<vs cities>", ATT)]), ("Fire Plan", [S(15, GUN, ATT), S(10, INF, ATT)]),
          ("Assault Transport", [S(15, SUP, ATT)]), ("Breakout", [flank(25, ALL)])])),
]

# ---- promotions: every one gives +10% strength; each specialization has three levels, the third the best
MELEE = ["Gunpowder", "Ranged Gunpowder", "Armored"]
LAND = MELEE + ["Siege"]
NAVY = ["Melee Water", "Ranged Water", "Submarine"]
def S(n, cond=""): return "[+%d]%% Strength%s" % (n, " " + cond if cond else "")
CITY, RIVER, WATER = "<within [2] tiles of a [City center]>", "<when fighting in [River] tiles>", "<within [1] tiles of a [Coast]>"
OPEN, ROUGH = "<when fighting in [Open terrain] tiles>", "<when fighting in [Rough terrain] tiles>"
ATT, DEF = "<when attacking>", "<when defending>"
#  name, unit types, levels I and II, level III
SPECS = [
    ("Urban Warfare", LAND, [S(10, CITY)], [S(25, CITY), S(15, "<vs cities> " + ATT)]),
    ("River Training", MELEE, [S(10, RIVER), S(10, WATER)],
        [S(20, RIVER), S(20, WATER), "Eliminates combat penalty for attacking over a river", "Eliminates combat penalty for attacking across a coast"]),
    ("Fortification", LAND, [S(10, DEF)], [S(25, DEF), "Unit will heal every turn, even if it performs an action"]),
    ("Flanking", ["Gunpowder", "Armored"], ["[+25]% to Flank Attack bonuses"], ["[+50]% to Flank Attack bonuses", "Can move after attacking"]),
    ("Open Field", MELEE, [S(10, OPEN)], [S(25, OPEN), "[+1] Sight"]),
    ("Rough Terrain", MELEE, [S(10, ROUGH)], [S(25, ROUGH), "Double movement in [Forest]", "Double movement in [Marsh]"]),
    ("Tank Hunter", ["Gunpowder", "Armored", "Siege"], [S(15, "<vs [Armored] units>")], [S(35, "<vs [Armored] units>")]),
    ("Breakthrough", ["Armored"], [S(10, ATT)], [S(15, ATT), "[+1] Movement", "[1] additional attacks per turn"]),
    ("Field Medic", ["Gunpowder", "Armored"], ["[+5] HP when healing", "All adjacent units heal [+5] HP when healing"],
        ["[+10] HP when healing", "All adjacent units heal [+10] HP when healing", "Unit will heal every turn, even if it performs an action"]),
    ("Gunnery", ["Siege"], [S(10, ATT)], [S(20, ATT), "[+1] Range"]),
    ("Interceptor", ["Fighter"], ["[+20]% Damage when intercepting"], ["[+40]% Damage when intercepting", "[1] extra interceptions may be made per turn"]),
    ("Dogfighter", ["Fighter"], ["[+20]% Strength when performing Air Sweep"], ["[+40]% Strength when performing Air Sweep", "[+2] Range"]),
    ("Ground Support", ["Fighter", "Bomber"], [S(15, "<vs [Land] units>")], [S(30, "<vs [Land] units>"), "Unit will heal every turn, even if it performs an action"]),
    ("Strategic Bombing", ["Bomber"], [S(20, "<vs cities>")], [S(40, "<vs cities>"), "Damage taken from interception reduced by [50]%"]),
    ("Fleet Action", NAVY, [S(15, "<vs [Water] units>")], [S(35, "<vs [Water] units>"), "[+1] Sight"]),
    ("Shore Raiding", NAVY, [S(15, "<vs [Land] units>")], [S(30, "<vs [Land] units>"), "[+1] Movement"]),
]
# keep only the built-in abilities of particular units (they are never offered as a choice)
INNATE = ["Indirect Fire", "Evasion", "Amphibious"]
keep = []
for p in data['UnitPromotions.json']:
    if p['name'] in INNATE: [p.pop(k, None) for k in ('unitTypes', 'prerequisites', 'row', 'column')]
    if not p.get('unitTypes'): keep.append(p)
gone = {p['name'] for p in data['UnitPromotions.json']} - {p['name'] for p in keep}
for row, (name, types, low, top) in enumerate(SPECS):
    prev = None
    for level, roman in enumerate(("I", "II", "III")):
        p = {"name": name + " " + roman, "row": row, "column": level + 1, "unitTypes": types,
             "uniques": [S(10)] + (top if level == 2 else low)}
        if prev: p["prerequisites"] = [prev]
        keep.append(p); prev = p["name"]
data['UnitPromotions.json'] = keep
for u in data['Units.json']:
    if 'promotions' in u: u['promotions'] = [x for x in u['promotions'] if x not in gone]
for f in ('Buildings.json', 'Nations.json', 'Terrains.json', 'Policies.json', 'Units.json'):
    for o in data[f]:
        if 'uniques' in o: o['uniques'] = [x for x in o['uniques'] if not any("[" + g + "]" in x for g in gone)]

# ---- no land unit may cross water: bridges are the only way over a river
for column in data['Techs.json']:
    for t in column['techs']:
        t['uniques'] = [x for x in t.get('uniques', []) if not x.startswith('Enables embarkation')]
for n in data['Nations.json']:
    n['uniques'] = [x for x in n.get('uniques', []) if not x.startswith('Enables embarkation')]

# ---- hundreds of small cities must not cause unhappiness, supply limits or growth
for d in data['Difficulties.json']:
    d['unhappinessModifier'] = 0.0
    d['unitSupplyBase'] = 10000
    d['unitSupplyPerCity'] = 2
g = data['GlobalUniques.json']
g['uniques'] = [x for x in g['uniques'] if 'Science cost of' not in x and 'cost of policies' not in x and 'unhappiness from' not in x]
add(g, "[-100]% growth [in all cities]", "[+1000 Happiness]", "[-100]% Golden Age length",
    "Each city founded increases Science cost of Technologies [100]% less than normal",
    "Each city founded increases culture cost of policies [100]% less than normal",
    "Earn [10]% of the damage done to [All] units as [Culture]",
    "Earn [25]% of killed [All] unit's [Strength] as [Culture]", "[+50]% Culture cost of adopting new Policies",
    "[+15]% Strength <for [Armored] units> <when adjacent to a [Infantry Support] unit>",
    # tanks are weak to being surrounded: every flanking unit counts double against them
    "[+100]% to Flank Attack bonuses <vs [Armored] units>")

m = data['ModOptions.json']
m['isBaseRuleset'] = True
m['constants'] = dict(m.get('constants', {}), cityStrengthBase=38.0, cityStrengthPerPop=0.2,
    cityStrengthFromTechsMultiplier=1.5, cityWorkRange=1, cityExpandRange=1,
    minimalCityDistance=1, minimalCityDistanceOnDifferentContinents=1, cityAirUnitCapacity=2)

for f, d in data.items():
    json.dump(d, open(os.path.join(out, f), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
