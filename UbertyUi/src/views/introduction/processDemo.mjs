// Educational fixture only. No requests, database writes, or production ranking changes.
// Rules follow EnvironmentTopsis, SynComNsga2 and MetabolicRankingService.
export const membership = (target, center, width) =>
  Math.exp(-0.5 * ((target - center) / (width / 6)) ** 2);
export function topsis(matrix) {
  const columns = [0, 1].map((j) => {
    const norm = Math.hypot(...matrix.map((row) => row[j]));
    const z = matrix.map((row) => (norm ? row[j] / norm : 0));
    const sum = z.reduce((a, b) => a + b, 0);
    const entropy =
      matrix.length > 1 && sum > 0
        ? -z.reduce((s, value) => {
            const p = value / sum;
            return (
              s + (p > 0 ? (p * Math.log(p)) / Math.log(matrix.length) : 0)
            );
          }, 0)
        : 1;
    return { z, entropy, d: 1 - entropy < 1e-12 ? 0 : 1 - entropy };
  });
  const total = columns.reduce((sum, col) => sum + col.d, 0);
  const weights = columns.map((col) => (total ? col.d / total : 0.5));
  const weighted = matrix.map((_, i) =>
    columns.map((col, j) => col.z[i] * weights[j])
  );
  const best = [0, 1].map((j) => Math.max(...weighted.map((row) => row[j])));
  const worst = [0, 1].map((j) => Math.min(...weighted.map((row) => row[j])));
  return {
    columns,
    weights,
    rows: weighted.map((row) => {
      const positive = Math.hypot(...row.map((v, j) => v - best[j]));
      const negative = Math.hypot(...row.map((v, j) => v - worst[j]));
      return {
        weighted: row,
        positive,
        negative,
        ci: positive + negative ? negative / (positive + negative) : 0.5,
      };
    }),
  };
}
export const dominates = (a, b) =>
  a.f.every((v, i) => v >= b.f[i]) && a.f.some((v, i) => v > b.f[i]);
export function rankPopulation(population) {
  let remaining = population.map((item) => ({ ...item, crowding: 0 }));
  const result = [];
  for (let front = 1; remaining.length; front++) {
    const layer = remaining.filter(
      (a) => !remaining.some((b) => dominates(b, a))
    );
    for (const item of layer) item.front = front;
    for (let axis = 0; axis < 3; axis++) {
      const ordered = [...layer].sort(
        (a, b) => a.f[axis] - b.f[axis] || a.mask - b.mask
      );
      const range = ordered.at(-1).f[axis] - ordered[0].f[axis];
      if (!range) continue;
      ordered[0].crowding = ordered.at(-1).crowding = Infinity;
      for (let i = 1; i < ordered.length - 1; i++)
        ordered[i].crowding +=
          (ordered[i + 1].f[axis] - ordered[i - 1].f[axis]) / range;
    }
    result.push(...layer);
    remaining = remaining.filter((item) => !layer.includes(item));
  }
  return result;
}
export function tournament(a, b, tieDraw = 0.25) {
  if (a.front !== b.front)
    return {
      winner: a.front < b.front ? a : b,
      reason: "Lower Pareto front wins.",
    };
  if (a.crowding !== b.crowding)
    return {
      winner: a.crowding > b.crowding ? a : b,
      reason: "Same front: larger crowding distance wins.",
    };
  return {
    winner: tieDraw < 0.5 ? a : b,
    reason: "Same front and crowding distance: random tie-break.",
  };
}
export const bits = (mask, n = 10) =>
  Array.from({ length: n }, (_, i) => (mask >> i) & 1);
export const count = (mask) => bits(mask, 20).reduce((a, b) => a + b, 0);
export const maskOf = (indices) =>
  indices.reduce((mask, i) => mask | (1 << i), 0);
export function cross(a, b, lo, hi) {
  const segment = ((1 << hi) - 1) ^ ((1 << lo) - 1);
  return [(a & ~segment) | (b & segment), (b & ~segment) | (a & segment)];
}
export function repair(mask, n, random) {
  const changes = [];
  while (count(mask) !== 5) {
    const remove = count(mask) > 5;
    const positions = bits(mask, n).flatMap((v, i) =>
      Boolean(v) === remove ? [i] : []
    );
    const index = positions[Math.floor(random() * positions.length)];
    mask ^= 1 << index;
    changes.push({ index, action: remove ? "Remove" : "Add", mask });
  }
  return { mask, changes };
}
export function mutate(mask, n, random) {
  const selected = bits(mask, n).flatMap((v, i) => (v ? [i] : []));
  const absent = bits(mask, n).flatMap((v, i) => (!v ? [i] : []));
  const remove = selected[Math.floor(random() * selected.length)];
  const add = absent[Math.floor(random() * absent.length)];
  return { mask: (mask & ~(1 << remove)) | (1 << add), remove, add };
}
export function averageRanks(rows, compare) {
  const ordered = [...rows].sort(compare),
    ranks = new Map();
  for (let start = 0; start < ordered.length; ) {
    let end = start + 1;
    while (end < ordered.length && compare(ordered[start], ordered[end]) === 0)
      end++;
    for (let i = start; i < end; i++)
      ranks.set(ordered[i].id, (start + 1 + end) / 2);
    start = end;
  }
  return ranks;
}
export function makeDemo(initialSeed = 524) {
  let seed = initialSeed;
  const random = () => {
    seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
    return seed / 4294967296;
  };
  const strains = Array.from({ length: 12 }, (_, i) => ({
    id: `S${String(i + 1).padStart(2, "0")}`,
    ph: i === 10 ? [3, 5] : [4.5, 9.5],
    salt: i === 11 ? [2, 4] : [0, 3],
    phCenter: 6.4 + i * 0.13,
    saltCenter: 0.5 + i * 0.13,
    raw: Array.from({ length: 5 }, () => Math.floor(random() * 97) + 1),
  }));
  const eligible = strains.filter(
    (s) => 7 >= s.ph[0] && 7 <= s.ph[1] && 1 >= s.salt[0] && 1 <= s.salt[1]
  );
  const matrix = eligible.map((s) => [
    membership(7, s.phCenter, s.ph[1] - s.ph[0]),
    membership(1, s.saltCenter, s.salt[1] - s.salt[0]),
  ]);
  const environment = topsis(matrix);
  const candidates = eligible
    .map((s, i) => ({ ...s, ...environment.rows[i], membership: matrix[i] }))
    .sort((a, b) => b.ci - a.ci || a.id.localeCompare(b.id));
  const normalized = candidates.map((s) =>
    s.raw.map((v, k) => {
      const values = candidates.map((c) => c.raw[k]),
        min = Math.min(...values),
        max = Math.max(...values);
      return max === min ? 0 : (v - min) / (max - min);
    })
  );
  function evaluate(mask, id) {
    const indices = bits(mask).flatMap((v, i) => (v ? [i] : []));
    let bc = 0,
      jac = 0;
    const pairs = [];
    for (let i = 0; i < indices.length; i++)
      for (let j = i + 1; j < indices.length; j++) {
        const a = normalized[indices[i]],
          b = normalized[indices[j]];
        const sum = a.reduce((s, v, k) => s + v + b[k], 0),
          max = a.reduce((s, v, k) => s + Math.max(v, b[k]), 0);
        const pairBc = sum
          ? a.reduce((s, v, k) => s + Math.abs(v - b[k]), 0) / sum
          : 0;
        const pairJac = max
          ? 1 - a.reduce((s, v, k) => s + Math.min(v, b[k]), 0) / max
          : 0;
        pairs.push({
          a: candidates[indices[i]].id,
          b: candidates[indices[j]].id,
          bc: pairBc,
          jac: pairJac,
        });
        bc += pairBc;
        jac += pairJac;
      }
    return {
      id,
      mask,
      f: [Math.min(...indices.map((i) => candidates[i].ci)), bc / 10, jac / 10],
      pairs,
    };
  }
  const masks = [
    [0, 1, 2, 3, 4],
    [5, 6, 7, 8, 9],
    [0, 2, 4, 6, 8],
    [1, 3, 5, 7, 9],
    [0, 1, 5, 6, 9],
    [2, 3, 4, 7, 8],
  ];
  const population = rankPopulation(
    masks.map((m, i) => evaluate(maskOf(m), String.fromCharCode(65 + i)))
  );
  // Pick two illustrative tournament draws whose winners differ, then show an
  // unequal-count crossover so the fixed-five repair is visible.
  const contests = [];
  for (let i = 0; i < population.length; i++)
    for (let j = i + 1; j < population.length; j++) {
      contests.push({
        a: population[i],
        b: population[j],
        ...tournament(population[i], population[j]),
      });
    }
  const first = contests.find((c) => c.a.front !== c.b.front) || contests[0];
  const second =
    contests.find(
      (c) =>
        c.winner.mask !== first.winner.mask &&
        c.a.front === c.b.front &&
        c.a.crowding !== c.b.crowding
    ) || contests.find((c) => c.winner.mask !== first.winner.mask);
  const parents = [first.winner, second.winner];
  let lo = 1,
    hi = 5;
  search: for (let l = 1; l < 8; l++)
    for (let h = l + 2; h < 10; h++) {
      const crossed = cross(parents[0].mask, parents[1].mask, l, h);
      if (count(crossed[0]) !== 5) {
        lo = l;
        hi = h;
        break search;
      }
    }
  const crossed = cross(parents[0].mask, parents[1].mask, lo, hi);
  const repaired = crossed.map((mask) => repair(mask, 10, random));
  const mutation = mutate(repaired[0].mask, 10, random);
  const children = [
    evaluate(mutation.mask, "Child 1"),
    evaluate(repaired[1].mask, "Child 2"),
  ];
  const merged = [...population, ...children];
  const unique = merged.filter(
    (item, i) => merged.findIndex((other) => other.mask === item.mask) === i
  );
  const ordered = rankPopulation(unique).sort(
    (a, b) =>
      a.front - b.front ||
      (b.crowding === a.crowding ? 0 : b.crowding - a.crowding) ||
      a.mask - b.mask
  );
  const survivors = rankPopulation(ordered.slice(0, 6));
  // Synthetic stored-pair fixture; consistently reused across communities.
  const metabolic = survivors.map((item) => {
    const pairs = item.pairs.map((p) => {
      const [a, b] = [Number(p.a.slice(1)), Number(p.b.slice(1))].sort(
        (x, y) => x - y
      );
      return {
        ...p,
        mip: ((a * 13 + b * 7) % 21) / 10,
        mro: ((a * 3 + b * 11) % 10) / 10,
      };
    });
    return {
      ...item,
      pairs,
      mip: pairs.reduce((s, p) => s + p.mip, 0),
      mro: pairs.reduce((s, p) => s + p.mro, 0),
    };
  });
  const gaRanks = averageRanks(
    metabolic,
    (a, b) =>
      a.front - b.front || b.f[0] - a.f[0] || b.f[1] - a.f[1] || b.f[2] - a.f[2]
  );
  const mipRanks = averageRanks(metabolic, (a, b) => b.mip - a.mip);
  const mroRanks = averageRanks(metabolic, (a, b) => a.mro - b.mro);
  const n = metabolic.length;
  for (const row of metabolic)
    Object.assign(row, {
      gaRank: gaRanks.get(row.id),
      mipRank: mipRanks.get(row.id),
      mroRank: mroRanks.get(row.id),
      metabolicPoints:
        2 * (n + 1) - mipRanks.get(row.id) - mroRanks.get(row.id),
    });
  const metabolicRanks = averageRanks(
    metabolic,
    (a, b) => b.metabolicPoints - a.metabolicPoints
  );
  for (const row of metabolic)
    Object.assign(row, {
      metabolicRank: metabolicRanks.get(row.id),
      gaPoints: n + 1 - row.gaRank,
      modelPoints: n + 1 - metabolicRanks.get(row.id),
      combined: 2 * (n + 1) - row.gaRank - metabolicRanks.get(row.id),
    });
  return {
    strains,
    environment,
    candidates,
    normalized,
    population,
    contests: [first, second],
    parents,
    lo,
    hi,
    crossed,
    repaired,
    mutation,
    children,
    merged,
    ordered,
    survivors,
    metabolic: metabolic.sort(
      (a, b) => b.combined - a.combined || a.id.localeCompare(b.id)
    ),
  };
}
