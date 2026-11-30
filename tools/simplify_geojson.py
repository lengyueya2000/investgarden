import json, urllib.request, math
raw = json.load(urllib.request.urlopen(
    'https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json'))

def simp(ring):
    out=[]
    for p in ring:
        q=[round(p[0],4), round(p[1],4)]
        if not out or q!=out[-1]: out.append(q)
    return out

# Douglas-Peucker decimation: the brief's 4-decimal rounding alone leaves the
# file at ~470KB; the 150KB budget needs fewer vertices while keeping 4-decimal
# coordinates. Delta 0.05 deg keeps province outlines recognisable.
def decimate(ring, eps=0.05):
    if len(ring) <= 4:
        return ring
    stack = [(0, len(ring) - 1)]
    keep = {0, len(ring) - 1}
    while stack:
        start, end = stack.pop()
        if end - start < 2:
            continue
        ax, ay = ring[start]
        bx, by = ring[end]
        dx, dy = bx - ax, by - ay
        length2 = dx*dx + dy*dy
        index, maxdist = start, -1
        for i in range(start + 1, end):
            px, py = ring[i]
            if length2:
                t = max(0, min(1, ((px-ax)*dx + (py-ay)*dy) / length2))
                cx, cy = ax + t*dx, ay + t*dy
            else:
                cx, cy = ax, ay
            d = math.hypot(px-cx, py-cy)
            if d > maxdist:
                index, maxdist = i, d
        if maxdist > eps:
            keep.add(index)
            stack.append((start, index))
            stack.append((index, end))
    result = [ring[i] for i in sorted(keep)]
    if result[0] != result[-1]:
        result.append(result[0])
    return result if len(result) >= 4 else ring

# DataV labels the 南海诸岛 feature adcode '100000_JD' with an empty name;
# normalize it to the required adcode 100000 / name 南海诸岛.
for f in raw['features']:
    if str(f['properties'].get('adcode','')).startswith('100000'):
        f['properties']['adcode'] = 100000
        f['properties']['name'] = f['properties'].get('name') or '南海诸岛'
for f in raw['features']:
    g=f['geometry']
    polys = g['coordinates'] if g['type']=='MultiPolygon' else [g['coordinates']]
    g['coordinates']=[[decimate(simp(r)) for r in poly] for poly in polys]
    f['properties']={'adcode':f['properties']['adcode'],'name':f['properties']['name'],
                     'center':f['properties'].get('center',[105,36])}
codes={f['properties']['adcode'] for f in raw['features']}
required={110000,120000,130000,140000,150000,210000,220000,230000,310000,320000,
  330000,340000,350000,360000,370000,410000,420000,430000,440000,450000,460000,
  500000,510000,520000,530000,540000,610000,620000,630000,640000,650000,
  710000,810000,820000,100000}
assert required <= codes, f'缺失: {required-codes}'
with open('assets/geo/china_provinces.geojson', 'w', encoding='utf-8') as fp:
    json.dump(raw, fp, ensure_ascii=False, separators=(',',':'))
print('features=',len(raw['features']))
