// Writes app/src/main/assets/{countries,map}.json from the desktop World Map repo.
// Usage: node scripts/export-assets.cjs <desktop WorldMap repo>
//
// Outlines are the 50m Natural Earth shapes the desktop repo already has in node_modules. They are
// written twice: `detail` for close-up views, and `overview`, simplified for when the whole world is
// on screen. Rings are lists of lon, lat in thousandths of a degree, each pair relative to the last.
const fs = require('fs'), path = require('path');
const repo = process.argv[2];
const topojson = require(path.resolve(repo, 'vendor/topojson-client.min.js'));
const world = JSON.parse(fs.readFileSync(path.join(repo, 'node_modules/world-atlas/countries-50m.json')));
const html = fs.readFileSync(path.join(repo, 'index.html'), 'utf8');
const countries = new Function('return ' + html.match(/const COUNTRIES = (\[[\s\S]*?\n\]);/)[1])();
const known = new Set(countries.map(c => c.id));

const FRANCE = 250, FRENCH_GUIANA = 254, ANTARCTICA = 10, BRAZIL = 76, SURINAME = 740;
const COLORS = 6;
const OVERVIEW_TOLERANCE = 0.12; // degrees

// Simplifying the arcs, which neighbours share, rather than each outline keeps borders gap-free.
function simplify(points, tolerance) {
  const keep = new Set([0, points.length - 1]);
  const split = (a, b) => {
    const [ax, ay] = points[a], dx = points[b][0] - ax, dy = points[b][1] - ay;
    const len2 = dx * dx + dy * dy;
    let far = -1, farDistance = tolerance;
    for (let i = a + 1; i < b; i++) {
      const px = points[i][0] - ax, py = points[i][1] - ay;
      const t = len2 ? Math.max(0, Math.min(1, (px * dx + py * dy) / len2)) : 0;
      const d = Math.hypot(px - t * dx, py - t * dy);
      if (d > farDistance) { farDistance = d; far = i; }
    }
    if (far > 0) { keep.add(far); split(a, far); split(far, b); }
  };
  split(0, points.length - 1);
  // An island smaller than the tolerance would vanish, so keep a triangle of it.
  if (keep.size < 4) for (const f of [1 / 3, 2 / 3]) keep.add(Math.round(f * (points.length - 1)));
  return [...keep].sort((a, b) => a - b).map(i => points[i]);
}

const { scale, translate } = world.transform;
const arcs = world.arcs.map(arc => {
  let x = 0, y = 0;
  return arc.map(([dx, dy]) => [(x += dx) * scale[0] + translate[0], (y += dy) * scale[1] + translate[1]]);
});
/** An island on the date line jumps from +180 to -180; carry on past 180 instead. */
const unwrap = ring => ring.some(([x], i) => i && Math.abs(x - ring[i - 1][0]) > 180)
  ? ring.map(([x, y]) => [x < 0 ? x + 360 : x, y]) : ring;
const withArcs = arcs => ({ ...world, transform: undefined, arcs });
const overviewArcs = arcs.map(a => a.length < 5 ? a : simplify(a, OVERVIEW_TOLERANCE));

const inGuiana = polygon => polygon[0].every(([x, y]) => x > -56 && x < -51 && y > 1 && y < 7);

const idOf = (f, i) => f.id === undefined ? `unnamed-${i}` : +f.id;

/** id -> polygons, with French Guiana split from France and repeated ids merged. */
function polygonsById(topology) {
  const result = new Map();
  topojson.feature(topology, topology.objects.countries).features.forEach((f, i) => {
    const polygons = (f.geometry.type === 'Polygon' ? [f.geometry.coordinates] : f.geometry.coordinates)
      .map(p => p.map(unwrap));
    const add = (key, list) => list.length && result.set(key, [...(result.get(key) || []), ...list]);
    const id = idOf(f, i);
    if (id === FRANCE) {
      add(FRANCE, polygons.filter(p => !inGuiana(p)));
      add(FRENCH_GUIANA, polygons.filter(inGuiana));
    } else add(id, polygons);
  });
  return result;
}

const DEG = Math.PI / 180;
const mercator = ([lon, lat]) => [lon * DEG, Math.log(Math.tan(Math.PI / 4 + Math.max(-85, Math.min(85, lat)) * DEG / 2))];
function area(ring, project) {
  const p = ring.map(project);
  let sum = 0;
  for (let i = 0, j = p.length - 1; i < p.length; j = i++) sum += p[j][0] * p[i][1] - p[i][0] * p[j][1];
  return Math.abs(sum / 2);
}
const equalArea = ([lon, lat]) => [lon * DEG, Math.sin(lat * DEG)];
const box = points => {
  const xs = points.map(p => p[0]), ys = points.map(p => p[1]);
  return [Math.min(...xs), Math.min(...ys), Math.max(...xs), Math.max(...ys)];
};

/** The point deepest inside a polygon as drawn on the map: where a label has the most room. */
function deepestPoint(polygon) {
  const rings = polygon.map(r => r.map(mercator));
  const depth = (x, y) => {
    let inside = false, best = Infinity;
    for (const r of rings) for (let i = 0, j = r.length - 1; i < r.length; j = i++) {
      const [ax, ay] = r[j], [bx, by] = r[i];
      if ((ay > y) !== (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) inside = !inside;
      const dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy;
      const t = l ? Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / l)) : 0;
      best = Math.min(best, Math.hypot(x - ax - t * dx, y - ay - t * dy));
    }
    return inside ? best : -best;
  };
  let [x0, y0, x1, y1] = box(rings[0]), best = [-Infinity];
  for (let round = 0; round < 6; round++) {
    const n = 24, w = (x1 - x0) / n, h = (y1 - y0) / n;
    for (let i = 0; i <= n; i++) for (let j = 0; j <= n; j++) {
      const x = x0 + i * w, y = y0 + j * h, d = depth(x, y);
      if (d > best[0]) best = [d, x, y];
    }
    [x0, y0, x1, y1] = [best[1] - 2 * w, best[2] - 2 * h, best[1] + 2 * w, best[2] + 2 * h];
  }
  return [best[1] / DEG, (2 * Math.atan(Math.exp(best[2])) - Math.PI / 2) / DEG];
}

const thousandths = n => Math.round(n * 1000);
/** The main landmass and anything comparable to it, so overseas specks don't widen the view. */
function frame(polygons) {
  const sized = polygons.map(p => ({ p, a: area(p[0], equalArea) })).sort((m, n) => n.a - m.a);
  const all = box(sized.filter(s => s.a >= sized[0].a / 4).flatMap(s => s.p[0]));
  return { main: sized[0].p, bounds: all[2] - all[0] > 180 ? box(sized[0].p[0]) : all };
}
const encode = polygons => polygons.flat().map(ring => {
  let px = 0, py = 0;
  const crosses = ring.some(([lon]) => Math.abs(lon) > 180.01);
  // The last point repeats the first. Points on the date line go slightly past it, so that the two
  // sides overlap instead of showing a hairline gap.
  return ring.slice(0, -1).flatMap(([lon, lat]) => {
    const x = Math.abs(lon) > 179.99 && Math.abs(lon) < 180.01 && !crosses ? Math.sign(lon) * 180020 : thousandths(lon);
    const y = thousandths(Math.max(lat, -85));
    const out = [x - px, y - py];
    [px, py] = [x, y];
    return out;
  });
});

/** id -> colour number, never shared by two countries with a common border. */
function colorsById(ids) {
  const geometries = world.objects.countries.geometries;
  const borders = new Map(ids.map(id => [id, new Set()]));
  const join = (a, b) => { borders.get(a).add(b); borders.get(b).add(a); };
  topojson.neighbors(geometries).forEach((list, i) => list.forEach(j => {
    const a = idOf(geometries[i], i), b = idOf(geometries[j], j);
    const viaGuiana = [a, b].includes(FRANCE) && [a, b].some(id => id === BRAZIL || id === SURINAME);
    if (a !== b && !viaGuiana) join(a, b);
  }));
  join(FRENCH_GUIANA, BRAZIL);
  join(FRENCH_GUIANA, SURINAME);
  const colors = new Map(), used = Array(COLORS).fill(0);
  [...ids].sort((a, b) => borders.get(b).size - borders.get(a).size).forEach(id => {
    const taken = new Set([...borders.get(id)].map(n => colors.get(n)));
    const free = used.map((n, c) => [n, c]).filter(([, c]) => !taken.has(c)).sort((a, b) => a[0] - b[0]);
    if (!free.length) throw new Error(`No colour left for ${id}`);
    colors.set(id, free[0][1]);
    used[free[0][1]]++;
  });
  return colors;
}

const detail = polygonsById(withArcs(arcs)), overview = polygonsById(withArcs(overviewArcs));
const colors = colorsById([...detail.keys()]);
const shapes = [...detail].map(([id, polygons]) => {
  const { main, bounds } = frame(polygons);
  return {
    id: known.has(id) ? id : null, // null = drawn grey, not tappable
    color: id === ANTARCTICA ? -1 : colors.get(id), // -1 = ice
    label: deepestPoint(main).map(thousandths),
    bounds: bounds.map(thousandths), // west, south, east, north
    overview: encode(overview.get(id)),
    detail: encode(polygons),
  };
});

const out = path.join(__dirname, '../app/src/main/assets');
fs.mkdirSync(out, { recursive: true });
fs.writeFileSync(path.join(out, 'countries.json'), JSON.stringify(countries));
fs.writeFileSync(path.join(out, 'map.json'), JSON.stringify({ shapes }));

const points = key => shapes.flatMap(s => s[key]).reduce((n, r) => n + r.length / 2, 0);
const drawn = new Set(shapes.map(s => s.id));
console.log(`${countries.length} countries, ${shapes.length} shapes, ${shapes.filter(s => s.id === null).length} grey`);
console.log(`points: ${points('overview')} overview, ${points('detail')} detail`);
console.log(`no shape: ${countries.filter(c => !drawn.has(c.id)).map(c => c.name)}`);
