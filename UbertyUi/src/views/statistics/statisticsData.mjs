// All distributions count database records, not land area or inferred biological abundance.
export const palette = [
  "#287d72",
  "#77a797",
  "#c5a35d",
  "#6685a0",
  "#a5818b",
  "#9eb6ab",
  "#bfc9c5",
];
export const recordLabel = (value) =>
  String(value ?? "").trim() || "Not recorded";

const isRecord = (value) =>
  value !== null && typeof value === "object" && !Array.isArray(value);
const isCount = (value) =>
  typeof value === "number" && Number.isSafeInteger(value) && value >= 0;
export function isTaxonomyData(data) {
  if (!isRecord(data) || !isCount(data.totalStrains)) return false;
  return [
    ["phylum", "phylumCount"],
    ["classLevel", "classCount"],
    ["order", "orderCount"],
    ["family", "familyCount"],
    ["genus", "genusCount"],
    ["species", "speciesCount"],
  ].every(
    ([key, count]) =>
      isCount(data[count]) &&
      Array.isArray(data[key]) &&
      data[key].every(
        (item) =>
          isRecord(item) && typeof item.name === "string" && isCount(item.value)
      )
  );
}

export function isEnvironmentCatalog(data) {
  return (
    isRecord(data) &&
    ["crops", "soils"].every(
      (key) => Array.isArray(data[key]) && data[key].every(isRecord)
    )
  );
}

export function filterRecords(rows, keys, keyword = "", province = "") {
  const query = keyword.trim().toLowerCase();
  return rows.filter(
    (row) =>
      (!province || recordLabel(row.province) === province) &&
      (!query ||
        keys.some((key) =>
          String(row[key] ?? "")
            .toLowerCase()
            .includes(query)
        ))
  );
}

export function taxonomyComposition(items, total) {
  const top = [...items].sort((a, b) => b.value - a.value).slice(0, 5);
  const rest = Math.max(
    0,
    total - top.reduce((sum, item) => sum + item.value, 0)
  );
  return rest ? [...top, { name: "Other / unrecorded", value: rest }] : top;
}

export function groupCounts(rows, key) {
  const counts = new Map();
  for (const row of rows) {
    const name = recordLabel(row[key]);
    counts.set(name, (counts.get(name) || 0) + 1);
  }
  return [...counts]
    .map(([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value || a.name.localeCompare(b.name));
}
export function validRange(min, max, ceiling = Infinity) {
  if (
    ![min, max].every(
      (value) => typeof value === "number" || typeof value === "string"
    )
  )
    return null;
  if (
    min == null ||
    max == null ||
    String(min).trim() === "" ||
    String(max).trim() === ""
  )
    return null;
  const low = Number(min),
    high = Number(max);
  return Number.isFinite(low) &&
    Number.isFinite(high) &&
    low >= 0 &&
    high >= low &&
    high <= ceiling
    ? [low, high]
    : null;
}
export function phDistribution(soils) {
  const values = [0, 0, 0, 0];
  for (const soil of soils) {
    const range = validRange(soil.phMin, soil.phMax, 14);
    if (!range) {
      values[3]++;
      continue;
    }
    const mid = (range[0] + range[1]) / 2;
    values[mid < 6.5 ? 0 : mid <= 7.5 ? 1 : 2]++;
  }
  return [
    "Acidic (<6.5)",
    "Near neutral (6.5–7.5)",
    "Alkaline (>7.5)",
    "Missing / invalid",
  ].map((name, i) => ({ name, value: values[i] }));
}
export function barOptions(items, color = palette[0]) {
  return {
    animationDuration: 350,
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      renderMode: "richText",
    },
    grid: { left: 12, right: 42, top: 14, bottom: 20, containLabel: true },
    xAxis: {
      type: "value",
      minInterval: 1,
      axisLabel: { color: "#889791" },
      splitLine: { lineStyle: { color: "#edf1ee" } },
    },
    yAxis: {
      type: "category",
      inverse: true,
      data: items.map((i) => i.name),
      axisTick: { show: false },
      axisLine: { show: false },
      axisLabel: {
        width: 160,
        overflow: "truncate",
        color: "#40584f",
        fontSize: 11,
      },
    },
    series: [
      {
        type: "bar",
        barMaxWidth: 16,
        data: items.map((i) => i.value),
        itemStyle: { color, borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: "right", color: "#40584f" },
      },
    ],
  };
}
export function donutOptions(items) {
  return {
    color: palette,
    tooltip: {
      trigger: "item",
      renderMode: "richText",
      formatter: "{b}\n{c} records · {d}%",
    },
    legend: {
      bottom: 0,
      type: "scroll",
      textStyle: { color: "#65796f", fontSize: 11 },
    },
    series: [
      {
        type: "pie",
        radius: ["46%", "68%"],
        center: ["50%", "44%"],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: "#fff", borderWidth: 3, borderRadius: 5 },
        label: { show: false },
        emphasis: {
          label: { show: true, formatter: "{b}\n{d}%", fontSize: 14 },
        },
        data: items,
      },
    ],
  };
}
