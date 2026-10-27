import test from "node:test";
import assert from "node:assert/strict";
import {
  averageRanks,
  bits,
  count,
  cross,
  dominates,
  makeDemo,
  maskOf,
  membership,
  mutate,
  rankPopulation,
  repair,
  topsis,
  tournament,
} from "./processDemo.mjs";

test("Gaussian membership peaks at the optimum and TOPSIS handles undifferentiated pools", () => {
  assert.equal(membership(7, 7, 6), 1);
  assert.equal(membership(6, 7, 6), membership(8, 7, 6));
  for (const matrix of [
    [[0.7, 0.4]],
    [
      [0.7, 0.4],
      [0.7, 0.4],
    ],
    [
      [0, 0],
      [0, 0],
    ],
  ]) {
    const result = topsis(matrix);
    assert.deepEqual(result.weights, [0.5, 0.5]);
    assert.ok(result.rows.every((row) => row.ci === 0.5));
  }
  const differentiated = topsis([
    [1, 1],
    [0.2, 0.2],
  ]);
  assert.equal(differentiated.rows[0].ci, 1);
  assert.equal(differentiated.rows[1].ci, 0);
});

test("Pareto dominance respects trade-offs; constant axes do not create boundary advantages", () => {
  const a = { id: "A", mask: 1, f: [0.9, 0.4, 0.5] },
    b = { id: "B", mask: 2, f: [0.4, 0.9, 0.5] };
  assert.equal(dominates(a, b), false);
  assert.equal(dominates(b, a), false);
  const ranks = rankPopulation([
    a,
    b,
    { id: "C", mask: 3, f: [0.2, 0.2, 0.2] },
  ]);
  assert.equal(ranks.find((p) => p.id === "C").front, 2);
  const ties = rankPopulation([a, { ...a, id: "D", mask: 4 }]);
  assert.ok(ties.every((p) => p.front === 1 && p.crowding === 0));
});

test("Tournament prefers front, then crowding, then the random tie-break", () => {
  const a = { front: 1, crowding: 1 },
    b = { front: 2, crowding: Infinity };
  assert.equal(tournament(a, b).winner, a);
  const c = { front: 1, crowding: 2 };
  assert.equal(tournament(a, c).winner, c);
  assert.equal(tournament(a, { ...a }, 0.9).winner === a, false);
});

test("Two-point crossover exchanges only its interval, and repair restores exactly five selected strains", () => {
  const a = maskOf([0, 1, 2, 3, 4]),
    b = maskOf([5, 6, 7, 8, 9]);
  const children = cross(a, b, 2, 5);
  assert.deepEqual(children.map(count), [2, 8]);
  for (let child = 0; child < 2; child++) {
    for (let i = 0; i < 10; i++)
      assert.equal(
        bits(children[child])[i],
        bits(i >= 2 && i < 5 ? [b, a][child] : [a, b][child])[i]
      );
    const fixed = repair(children[child], 10, () => 0.3);
    assert.equal(count(fixed.mask), 5);
    assert.equal(fixed.changes.length, 3);
  }
});

test("Swap mutation changes exactly one selected and one absent position", () => {
  const before = maskOf([0, 2, 4, 6, 8]);
  const after = mutate(before, 10, () => 0.4);
  assert.equal(count(after.mask), 5);
  assert.equal(count(after.mask ^ before), 2);
  assert.equal(bits(before)[after.remove], 1);
  assert.equal(bits(before)[after.add], 0);
  assert.equal(bits(after.mask)[after.remove], 0);
  assert.equal(bits(after.mask)[after.add], 1);
});

test("Rank points use average ranks for ties", () => {
  const rows = [
    { id: "A", score: 8 },
    { id: "B", score: 8 },
    { id: "C", score: 3 },
  ];
  const ranks = averageRanks(rows, (a, b) => b.score - a.score);
  assert.equal(ranks.get("A"), 1.5);
  assert.equal(ranks.get("B"), 1.5);
  assert.equal(ranks.get("C"), 3);
});

test("The walkthrough connects filtering, operators, crowding truncation and rank fusion consistently", () => {
  const d = makeDemo();
  assert.deepEqual(d, makeDemo());
  assert.equal(d.candidates.length, 10);
  assert.ok(d.candidates.every((s) => !["S11", "S12"].includes(s.id)));
  assert.ok(d.candidates.every((s, i, rows) => !i || rows[i - 1].ci >= s.ci));
  assert.equal(
    d.contests[0].winner.front,
    Math.min(d.contests[0].a.front, d.contests[0].b.front)
  );
  assert.equal(d.contests[1].a.front, d.contests[1].b.front);
  assert.equal(
    d.contests[1].winner.crowding,
    Math.max(d.contests[1].a.crowding, d.contests[1].b.crowding)
  );
  assert.ok(d.crossed.some((mask) => count(mask) !== 5));
  assert.ok(
    [...d.population, ...d.children, ...d.survivors].every(
      (p) => count(p.mask) === 5 && p.pairs.length === 10
    )
  );
  assert.equal(new Set(d.ordered.map((p) => p.mask)).size, d.ordered.length);
  assert.deepEqual(
    new Set(d.survivors.map((p) => p.mask)),
    new Set(d.ordered.slice(0, 6).map((p) => p.mask))
  );
  assert.equal(d.ordered[5].front, d.ordered[6].front);
  assert.ok(d.ordered[5].crowding > d.ordered[6].crowding);
  const n = d.metabolic.length;
  for (const row of d.metabolic) {
    assert.equal(row.metabolicScore, row.mip);
    assert.equal(row.metabolicRank, row.mipRank);
    assert.equal(row.combined, row.gaPoints + row.modelPoints);
    assert.equal(row.modelPoints, n + 1 - row.metabolicRank);
  }
  assert.ok(
    d.metabolic.every((p, i, rows) => !i || rows[i - 1].combined >= p.combined)
  );
});
