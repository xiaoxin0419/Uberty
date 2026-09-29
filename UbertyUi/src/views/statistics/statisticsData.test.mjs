import test from "node:test";
import assert from "node:assert/strict";
import * as echarts from "echarts";
import {
  groupCounts,
  validRange,
  phDistribution,
  barOptions,
  donutOptions,
  filterRecords,
  taxonomyComposition,
  isTaxonomyData,
  isEnvironmentCatalog,
} from "./statisticsData.mjs";

test("counts records without merging names or treating missing labels as zero", () => {
  const grouped = groupCounts(
    [{ k: "A" }, { k: "A" }, { k: "B" }, { k: null }, { k: "  " }],
    "k"
  );
  assert.equal(
    grouped.reduce((n, i) => n + i.value, 0),
    5
  );
  assert.equal(grouped.find((i) => i.name === "Not recorded").value, 2);
});
test("range validity distinguishes true zero, missing and inverted bounds", () => {
  assert.deepEqual(validRange(0, 0), [0, 0]);
  for (const args of [
    [null, 7],
    ["", 0],
    [8, 6],
    [-1, 7],
    [4, Infinity],
    [5, 15, 14],
    [false, true],
    [[], 7],
  ])
    assert.equal(validRange(...args), null);
  assert.deepEqual(validRange("6.5", "7.5", 14), [6.5, 7.5]);
});

test("province filtering uses the same labels as charts, including missing provinces", () => {
  const rows = [
    { province: " Zhejiang ", city: "Hangzhou" },
    { province: "Zhejiang", city: "Ningbo" },
    { province: null },
  ];
  for (const group of groupCounts(rows, "province")) {
    assert.equal(
      filterRecords(rows, ["city"], "", group.name).length,
      group.value
    );
  }
  assert.equal(filterRecords(rows, ["city"], " HANG ", "Zhejiang").length, 1);
  assert.equal(filterRecords(rows, ["city"], "missing").length, 0);
});

test("taxonomy composition retains records beyond returned groups and entirely missing classifications", () => {
  const items = Array.from({ length: 7 }, (_, i) => ({
    name: `Group ${i}`,
    value: i + 1,
  }));
  const result = taxonomyComposition(items, 35);
  assert.equal(result.length, 6);
  assert.equal(result[0].value, 7);
  assert.equal(result.at(-1).value, 10);
  assert.equal(
    result.reduce((sum, item) => sum + item.value, 0),
    35
  );
  assert.equal(items[0].value, 1);
  assert.deepEqual(taxonomyComposition([], 3), [
    { name: "Other / unrecorded", value: 3 },
  ]);
  assert.deepEqual(taxonomyComposition([], 0), []);
});

test("malformed successful responses are rejected before rendering", () => {
  const empty = {
    totalStrains: 0,
    phylumCount: 0,
    classCount: 0,
    orderCount: 0,
    familyCount: 0,
    genusCount: 0,
    speciesCount: 0,
    phylum: [],
    classLevel: [],
    order: [],
    family: [],
    genus: [],
    species: [],
  };
  assert.ok(isTaxonomyData(empty));
  for (const data of [
    null,
    {},
    { ...empty, phylum: {} },
    { ...empty, species: [null] },
    { ...empty, totalStrains: "0" },
    { ...empty, genus: [{ name: "A", value: -1 }] },
  ])
    assert.equal(isTaxonomyData(data), false);
  assert.ok(isEnvironmentCatalog({ crops: [], soils: [] }));
  assert.ok(
    isEnvironmentCatalog({ crops: [{ saltTolerance: null }], soils: [{}] })
  );
  for (const data of [
    null,
    {},
    { crops: [], soils: [null] },
    { crops: "invalid", soils: [] },
  ])
    assert.equal(isEnvironmentCatalog(data), false);
});
test("pH bins retain missing data and classify boundary midpoints consistently", () => {
  const rows = [
    [4, 5],
    [6, 7],
    [7, 8],
    [8, 9],
    [null, null],
    [9, 2],
  ].map(([phMin, phMax]) => ({ phMin, phMax }));
  assert.deepEqual(
    phDistribution(rows).map((i) => i.value),
    [1, 2, 1, 2]
  );
});
test("chart options render empty and populated data with independent scales", () => {
  for (const items of [
    [],
    [
      { name: "Crop A", value: 3 },
      { name: "Not recorded", value: 2 },
    ],
  ]) {
    for (const option of [barOptions(items), donutOptions(items)]) {
      const chart = echarts.init(null, null, {
        renderer: "svg",
        ssr: true,
        width: 600,
        height: 350,
      });
      try {
        chart.setOption(option);
        assert.match(chart.renderToSVGString(), /<svg/);
      } finally {
        chart.dispose();
      }
    }
  }
});
