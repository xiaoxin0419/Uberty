<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { bits, count, makeDemo } from "./processDemo.mjs";

const demo = makeDemo();
const active = ref(0),
  step = ref(0),
  playing = ref(false),
  tilt = ref(-25);
const selectedId = ref("A");
const stages = [
  {
    name: "Gaussian EWM–TOPSIS",
    short: "Screen the strains",
    steps: [
      {
        title: "Check the environment",
        text: "For each modeled strain, compare the target against both growth ranges. A strain outside either range is excluded before any ranking.",
        result: "12 example strains → 10 pass both checks.",
      },
      {
        title: "Measure environmental fit",
        text: "For each surviving strain, calculate a Gaussian membership for pH and salinity. The center is the midpoint of its optimum range; σ is the growth-range width divided by six.",
        result: "Each strain now has two comparable membership scores.",
      },
      {
        title: "Calculate entropy weights",
        text: "Normalize each column by its L2 norm. Convert the normalized values to proportions, calculate entropy, then give greater weight to the more discriminating criterion. If neither discriminates, use equal weights.",
        result:
          "Weights are computed on the full eligible pool, before taking the Top 20.",
      },
      {
        title: "Rank by TOPSIS closeness",
        text: "Weight the normalized memberships. Measure distance to the best and worst ideal points, then calculate Ci = D− / (D+ + D−). Sort by descending Ci and keep at most 20 strains.",
        result:
          "This small example keeps all 10 eligible strains. PGPR is not used in this ranking.",
      },
    ],
  },
  {
    name: "NSGA-II",
    short: "Watch a generation evolve",
    steps: [
      {
        title: "Encode a community",
        text: "Each position refers to one shortlisted strain: 1 means included, 0 means absent. Every valid community contains exactly five 1s. Candidates first need complete, nonnegative PGPR measurements.",
        result:
          "10 eligible strains → 252 possible five-strain combinations. Six example communities form the demonstration population.",
      },
      {
        title: "Evaluate and form Pareto fronts",
        text: "Maximize three objectives: minimum environmental Ci (F1), mean Bray–Curtis distance (F2), and mean generalized Jaccard distance (F3). A dominates B only when it is no worse on all three and strictly better on at least one.",
        result:
          "Non-dominated communities form Front 1. Remove them and repeat for the next front. Crowding distance measures spacing within each front.",
      },
      {
        title: "Select parents by tournament",
        text: "Draw two communities at random for each tournament. Prefer the lower Pareto front; on the same front, prefer larger crowding distance. An exact tie is resolved randomly.",
        result:
          "Two worked tournaments below show both decision rules. The example draws are fixed so you can replay them.",
      },
      {
        title: "Exchange a two-point segment",
        text: "A crossover draw below 0.85 triggers two-point crossover. Exchange the bits between the two cut boundaries; keep the remaining bits from the original parent. Otherwise copy the parents unchanged.",
        result:
          "Example draw 0.31 < 0.85: crossover happens. The raw children may no longer contain exactly five strains.",
      },
      {
        title: "Repair to exactly five strains",
        text: "If a child has too few selected strains, randomly add absent strains. If it has too many, randomly remove selected strains. Continue until the count is exactly five.",
        result:
          "Highlighted positions show the actual additions and removals in this worked example.",
      },
      {
        title: "Mutate by exchanging one member",
        text: "Each child gets its own mutation draw. With probability 0.05, uniformly choose one selected strain to remove and one absent strain to add. This changes community membership, not a strain’s genome.",
        result:
          "Child 1: draw 0.03 < 0.05, swap one member. Child 2: draw 0.62 ≥ 0.05, unchanged. These are illustrative draws, not mutation frequencies.",
      },
      {
        title: "Merge, deduplicate and retain elites",
        text: "Evaluate the new children. Merge parents and offspring, deduplicate identical encodings, and recompute Pareto fronts and crowding distances. Fill the next population front by front; if the last front does not fit, take its most widely spaced members first.",
        result:
          "The example keeps six survivors. Production fills an offspring cohort up to population size; this view follows one parent pair and its two children.",
      },
      {
        title: "Repeat, then pass the survivors on",
        text: "Survivors become the next generation’s parents. Repeat selection → crossover → repair → mutation → survival for 500 generations, then pass the entire final survivor cohort to metabolic ranking, not only Front 1.",
        result:
          "Production uses population 80. At most 80 feasible combinations: enumerate exactly instead. Fewer than five eligible strains: no community. This walkthrough demonstrates one generation only.",
      },
    ],
  },
  {
    name: "Metabolic rank fusion",
    short: "Follow the final ranking",
    steps: [
      {
        title: "Look up all ten strain pairs",
        text: "A five-member community has ten unique pairs. Read their stored MIP and MRO scores and sum each metric. Use the same eligible community cohort for both genetic and metabolic rankings.",
        result:
          "The table below uses a synthetic pair-score fixture, shared consistently across these example communities.",
      },
      {
        title: "Rank MIP and MRO separately",
        text: "Higher total MIP ranks first; lower total MRO ranks first. Convert each rank to points with N + 1 − rank, then add the two point totals. Equal values share average ranks.",
        result: "Metabolic points = (N + 1 − MIP rank) + (N + 1 − MRO rank).",
      },
      {
        title: "Fuse genetic and metabolic ranks",
        text: "Rank metabolic point totals from high to low. Re-rank genetic results on the same cohort by Pareto front, then F1, F2 and F3 descending. Convert both ranks to points and add them with equal weight.",
        result:
          "Final points = genetic rank points + metabolic rank points. All arithmetic below comes from this walkthrough’s example data.",
      },
      {
        title: "Return the final order",
        text: "Sort by combined points and return up to 20 communities. This example has six. Production flags missing pair scores and counts them as zero; missing MRO can therefore improve rank. Invalid identities or scores are excluded before ranking.",
        result:
          "These are modeled environmental, functional and metabolic proxies, not experimentally verified community performance.",
      },
    ],
  },
];
const currentStage = computed(() => stages[active.value]);
const current = computed(() => currentStage.value.steps[step.value]);
const last = computed(() => active.value === 2 && step.value === 3);
const fmt = (value) => (value === Infinity ? "∞" : Number(value).toFixed(3));
const choose = (stageIndex, stepIndex = 0) => {
  playing.value = false;
  active.value = stageIndex;
  step.value = stepIndex;
};
function forward() {
  if (step.value < currentStage.value.steps.length - 1) step.value++;
  else if (active.value < 2) {
    active.value++;
    step.value = 0;
  } else playing.value = false;
}
function back() {
  playing.value = false;
  if (step.value) step.value--;
  else if (active.value) {
    active.value--;
    step.value = currentStage.value.steps.length - 1;
  }
}
function play() {
  if (last.value) {
    active.value = 0;
    step.value = 0;
  }
  playing.value = !playing.value;
}
let timer;
onMounted(() => {
  timer = window.setInterval(() => {
    if (playing.value && !document.hidden) forward();
  }, 7000);
});
onBeforeUnmount(() => window.clearInterval(timer));
const genes = computed(() => {
  if (step.value === 0)
    return demo.population.map((p) => ({
      label: `Community ${p.id}`,
      mask: p.mask,
      source: "a",
    }));
  const rows = demo.parents.map((p, i) => ({
    label: `Parent ${i + 1} · ${p.id}`,
    mask: p.mask,
    source: i ? "b" : "a",
  }));
  if (step.value === 3)
    return [
      ...rows,
      ...demo.crossed.map((mask, i) => ({
        label: `Raw child ${i + 1}`,
        mask,
        source: i ? "b" : "a",
        crossed: true,
      })),
    ];
  if (step.value === 4)
    return demo.repaired.flatMap((child, i) => [
      {
        label: `Raw child ${i + 1}`,
        mask: demo.crossed[i],
        source: i ? "b" : "a",
      },
      {
        label: `Repaired ${i + 1}`,
        mask: child.mask,
        source: i ? "b" : "a",
        changed: child.changes.map((c) => c.index),
      },
    ]);
  return [
    { label: "Child 1 · before", mask: demo.repaired[0].mask, source: "a" },
    {
      label: "Child 1 · after",
      mask: demo.mutation.mask,
      source: "a",
      changed: [demo.mutation.remove, demo.mutation.add],
    },
    { label: "Child 2 · unchanged", mask: demo.repaired[1].mask, source: "b" },
  ];
});
const geneClass = (row, index) => {
  const segment = index >= demo.lo && index < demo.hi;
  return {
    selected: Boolean(bits(row.mask)[index]),
    "source-b":
      row.crossed && segment ? row.source !== "b" : row.source === "b",
    segment: step.value === 3 && segment,
    changed: row.changed?.includes(index),
    "cut-left": step.value === 3 && index === demo.lo,
    "cut-right": step.value === 3 && index === demo.hi - 1,
  };
};
const pool = computed(() =>
  step.value === 6 ? demo.ordered : demo.population
);
watch(pool, (rows) => {
  if (!rows.some((row) => row.id === selectedId.value))
    selectedId.value = rows[0].id;
});
const cutoffFront = demo.ordered[5].front;
const earlierCount = demo.ordered.filter(
  (row) => row.front < cutoffFront
).length;
const cutoffCount = demo.ordered.filter(
  (row) => row.front === cutoffFront
).length;
const focused = computed(
  () => pool.value.find((p) => p.id === selectedId.value) || pool.value[0]
);
function project(point) {
  const angle = (tilt.value * Math.PI) / 180;
  const [x, y, z] = point.map((v) => (v - 0.5) * 180);
  const rx = x * Math.cos(angle) + z * Math.sin(angle),
    rz = -x * Math.sin(angle) + z * Math.cos(angle);
  const depth = rz * 0.85 - y * 0.3,
    scale = 500 / (500 + depth);
  return { x: 205 + rx * scale, y: 130 - (y * 0.9 + rz * 0.3) * scale, depth };
}
const scatter = computed(() =>
  pool.value
    .map((p) => ({ ...p, ...project(p.f) }))
    .sort((a, b) => b.depth - a.depth)
);
const origin = computed(() => project([0, 0, 0]));
const axes = computed(() =>
  [
    [1, 0, 0],
    [0, 1, 0],
    [0, 0, 1],
  ].map((p, i) => ({ ...project(p), label: `F${i + 1}` }))
);
const metabolicFocus = ref(demo.metabolic[0].id);
const focusedMetabolic = computed(() =>
  demo.metabolic.find((p) => p.id === metabolicFocus.value)
);
const selectedStrains = (mask) =>
  bits(mask)
    .flatMap((v, i) => (v ? [demo.candidates[i].id] : []))
    .join(" · ");
</script>

<template>
  <section class="algorithm-journey" aria-labelledby="algorithm-title">
    <header class="journey-heading">
      <div>
        <p class="eyebrow">INSIDE THE ALGORITHMS</p>
        <h2 id="algorithm-title">
          Follow the decisions.<br />Watch a community take shape.
        </h2>
      </div>
      <p>
        One worked example, from input to output.<br />Step through the
        calculations and each genetic operation.
      </p>
    </header>
    <nav class="stages" aria-label="Algorithm stages">
      <button
        v-for="(stage, i) in stages"
        :key="stage.name"
        type="button"
        :class="{ active: active === i }"
        :aria-pressed="active === i"
        @click="choose(i)"
      >
        <span>0{{ i + 1 }}</span>
        <div>
          <strong>{{ stage.short }}</strong
          ><small>{{ stage.name }}</small>
        </div>
        <b v-if="i < 2" aria-hidden="true">→</b>
      </button>
    </nav>
    <div class="example-note">
      <span>WORKED EXAMPLE</span>12 synthetic strains · 10 eligible candidates ·
      6 demonstration communities. Calculated example scores; no live
      recommendation or database changes.
    </div>
    <div class="walkthrough">
      <nav class="step-rail" aria-label="Processing steps">
        <button
          v-for="(item, i) in currentStage.steps"
          :key="item.title"
          type="button"
          :class="{ current: step === i, done: step > i }"
          :aria-current="step === i ? 'step' : undefined"
          @click="choose(active, i)"
        >
          <span>{{ String(i + 1).padStart(2, "0") }}</span
          >{{ item.title }}<b aria-hidden="true">{{ step > i ? "✓" : "→" }}</b>
        </button>
      </nav>
      <div class="process-body">
        <div class="process-heading" :aria-live="playing ? 'off' : 'polite'">
          <p class="eyebrow">
            STAGE 0{{ active + 1 }} / STEP {{ step + 1 }} OF
            {{ currentStage.steps.length }}
          </p>
          <h3>{{ current.title }}</h3>
          <p>{{ current.text }}</p>
        </div>
        <div class="scene" :key="`${active}-${step}`">
          <template v-if="active === 0">
            <div class="input-chips">
              <span>Target pH <strong>7.0</strong></span
              ><span>Target salinity <strong>1.0% (w/v)</strong></span
              ><span>Modeled strains <strong>12</strong></span>
            </div>
            <div v-if="step === 0" class="strain-pool">
              <article
                v-for="s in demo.strains"
                :key="s.id"
                :class="{
                  excluded: !demo.candidates.some((c) => c.id === s.id),
                }"
              >
                <strong>{{ s.id }}</strong
                ><small>pH {{ s.ph.join("–") }}</small
                ><small>Salt {{ s.salt.join("–") }}%</small
                ><b>{{
                  demo.candidates.some((c) => c.id === s.id)
                    ? "✓ Keep"
                    : "× Out of range"
                }}</b>
              </article>
            </div>
            <template v-else-if="step === 1"
              ><div class="formula">μ = exp(−½ × ((target − center) / σ)²)</div>
              <div class="table-scroll">
                <table>
                  <caption>
                    Membership scores before ranking
                  </caption>
                  <thead>
                    <tr>
                      <th>Strain</th>
                      <th>pH center</th>
                      <th>pH fit</th>
                      <th>Salt center</th>
                      <th>Salt fit</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="s in demo.candidates" :key="s.id">
                      <th>{{ s.id }}</th>
                      <td>{{ fmt(s.phCenter) }}</td>
                      <td>
                        <meter min="0" max="1" :value="s.membership[0]" />
                        {{ fmt(s.membership[0]) }}
                      </td>
                      <td>{{ fmt(s.saltCenter) }}</td>
                      <td>
                        <meter min="0" max="1" :value="s.membership[1]" />
                        {{ fmt(s.membership[1]) }}
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div></template
            >
            <template v-else-if="step === 2"
              ><div class="calculation-flow">
                <span>Membership matrix</span><b>→</b
                ><span>L2 normalization</span><b>→</b><span>Entropy e</span
                ><b>→</b><span>w = (1 − e) / Σ(1 − e)</span>
              </div>
              <div class="weight-cards">
                <article v-for="(col, i) in demo.environment.columns" :key="i">
                  <small>{{ i ? "SALINITY" : "pH" }}</small
                  ><strong
                    >{{
                      (demo.environment.weights[i] * 100).toFixed(1)
                    }}%</strong
                  >
                  <p>
                    Entropy: {{ fmt(col.entropy) }}<br />Difference coefficient:
                    {{ fmt(col.d) }}
                  </p>
                  <div class="weight-bar">
                    <i
                      :style="{
                        width: `${demo.environment.weights[i] * 100}%`,
                      }"
                    />
                  </div>
                </article>
              </div>
              <p class="scene-note">
                Weights reflect the spread of this example pool, not manually
                assigned importance.
              </p></template
            >
            <template v-else
              ><div class="formula">
                Ci = distance to worst / (distance to best + distance to worst)
              </div>
              <div class="table-scroll">
                <table>
                  <caption>
                    Descending Ci → up to 20 shortlisted strains
                  </caption>
                  <thead>
                    <tr>
                      <th>Rank</th>
                      <th>Strain</th>
                      <th>Weighted pH / salt</th>
                      <th>D+</th>
                      <th>D−</th>
                      <th>Ci</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="(s, i) in demo.candidates" :key="s.id">
                      <td>{{ i + 1 }}</td>
                      <th>{{ s.id }}</th>
                      <td>{{ s.weighted.map(fmt).join(" / ") }}</td>
                      <td>{{ fmt(s.positive) }}</td>
                      <td>{{ fmt(s.negative) }}</td>
                      <td>
                        <strong>{{ fmt(s.ci) }}</strong>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div></template
            >
          </template>

          <template v-else-if="active === 1">
            <template v-if="[0, 3, 4, 5].includes(step)">
              <div class="encoding-legend">
                <span><i class="key-a" />Parent 1 / original source</span
                ><span><i class="key-b" />Parent 2 source</span
                ><span><i class="key-change" />Changed membership</span>
              </div>
              <div v-if="step === 3" class="formula">
                Cut boundaries: {{ demo.lo }} and {{ demo.hi }} · Exchange
                positions {{ demo.lo + 1 }}–{{ demo.hi }} · pC = 0.85
              </div>
              <div class="chromosome-scroll">
                <div class="chromosomes">
                  <div class="gene-row gene-header">
                    <span>Candidate strain →</span
                    ><small v-for="s in demo.candidates" :key="s.id">{{
                      s.id
                    }}</small
                    ><small>Count</small>
                  </div>
                  <div v-for="row in genes" :key="row.label" class="gene-row">
                    <strong>{{ row.label }}</strong
                    ><span
                      v-for="(bit, i) in bits(row.mask)"
                      :key="i"
                      class="gene"
                      :class="geneClass(row, i)"
                      ><b>{{ bit }}</b></span
                    ><span
                      class="gene-count"
                      :class="{ invalid: count(row.mask) !== 5 }"
                      >{{ count(row.mask) }} / 5</span
                    >
                  </div>
                </div>
              </div>
              <p class="scene-note">
                1 = strain included · 0 = strain absent. Each column always
                refers to the same candidate.
              </p>
              <div v-if="step === 4" class="operation-log">
                <article v-for="(child, i) in demo.repaired" :key="i">
                  <strong
                    >Child {{ i + 1 }} · {{ count(demo.crossed[i]) }} → 5
                    strains</strong
                  >
                  <p v-for="(change, j) in child.changes" :key="j">
                    {{ j + 1 }}. {{ change.action }}
                    <b>{{ demo.candidates[change.index].id }}</b> →
                    {{ count(change.mask) }} selected
                  </p>
                  <p v-if="!child.changes.length">
                    Already valid; no repair needed.
                  </p>
                </article>
              </div>
              <div v-if="step === 5" class="mutation-flow">
                <span class="removed"
                  >{{ demo.candidates[demo.mutation.remove].id
                  }}<small>1 → 0 · removed</small></span
                ><b>⇄</b
                ><span class="added"
                  >{{ demo.candidates[demo.mutation.add].id
                  }}<small>0 → 1 · added</small></span
                ><strong>5 strains → 5 strains</strong>
              </div>
              <p v-if="step === 0" class="scene-note">
                For example, community A selects
                {{
                  selectedStrains(
                    demo.population.find((p) => p.id === "A").mask
                  )
                }}.
              </p>
            </template>
            <template v-else-if="step === 1 || step === 6">
              <div v-if="step === 6" class="calculation-flow">
                <span>6 parents + 2 traced children</span><b>→</b
                ><span>{{ demo.ordered.length }} unique encodings</span><b>→</b
                ><span>Keep 6</span>
              </div>
              <div class="objective-view">
                <div class="objective-model">
                  <svg
                    viewBox="0 0 410 265"
                    role="img"
                    aria-label="Rotatable 3D objective space of the example communities; all three objectives are maximized"
                  >
                    <g v-for="axis in axes" :key="axis.label">
                      <line
                        :x1="origin.x"
                        :y1="origin.y"
                        :x2="axis.x"
                        :y2="axis.y"
                        stroke="#719385"
                      />
                      <text
                        :x="axis.x + 7"
                        :y="axis.y"
                        fill="#cbdac6"
                        font-size="12"
                      >
                        {{ axis.label }}
                      </text>
                    </g>
                    <g v-for="p in scatter" :key="p.id">
                      <circle
                        :cx="p.x"
                        :cy="p.y"
                        :r="focused.id === p.id ? 9 : 6"
                        :fill="p.front === 1 ? '#e0b970' : '#78bfa9'"
                        :stroke="focused.id === p.id ? '#fff' : 'none'"
                      />
                      <text
                        :x="p.x + 12"
                        :y="p.y + 4"
                        fill="#e4eddf"
                        font-size="11"
                      >
                        {{ p.id }}
                      </text>
                    </g></svg
                  ><label
                    >Rotate objective space<input
                      v-model.number="tilt"
                      type="range"
                      min="-80"
                      max="80"
                  /></label>
                  <p>
                    Gold: Front 1 · Green: later fronts<br />Coordinates are the
                    calculated F1 / F2 / F3 values.
                  </p>
                </div>
                <div class="objective-detail">
                  <small>INSPECT COMMUNITY</small
                  ><select
                    v-model="selectedId"
                    aria-label="Community to inspect"
                  >
                    <option v-for="p in pool" :key="p.id" :value="p.id">
                      {{ p.id }}
                    </option>
                  </select>
                  <p>
                    <b>F1 {{ fmt(focused.f[0]) }}</b
                    ><br />Minimum Ci of its five members
                  </p>
                  <p>
                    <b>F2 {{ fmt(focused.f[1]) }}</b
                    ><br />Mean Bray–Curtis across ten pairs
                  </p>
                  <p>
                    <b>F3 {{ fmt(focused.f[2]) }}</b
                    ><br />Mean generalized Jaccard across ten pairs
                  </p>
                  <small
                    >PGPR columns are min–max normalized; constant columns are
                    omitted. Functional difference is not proof of
                    cooperation.</small
                  >
                </div>
              </div>
              <div class="table-scroll">
                <table>
                  <caption>
                    {{
                      step === 6
                        ? "Recomputed fronts of the merged cohort"
                        : "Population evaluation and non-dominated sorting"
                    }}
                  </caption>
                  <thead>
                    <tr>
                      <th>Community</th>
                      <th>F1 ↑</th>
                      <th>F2 ↑</th>
                      <th>F3 ↑</th>
                      <th>Front ↓</th>
                      <th>Crowding ↑</th>
                      <th v-if="step === 6">Decision</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="(p, i) in pool"
                      :key="p.id"
                      :class="{ dropped: step === 6 && i >= 6 }"
                    >
                      <th>{{ p.id }}</th>
                      <td v-for="(f, j) in p.f" :key="j">{{ fmt(f) }}</td>
                      <td>{{ p.front }}</td>
                      <td>{{ fmt(p.crowding) }}</td>
                      <td v-if="step === 6">
                        {{
                          i < 6
                            ? "✓ Survives"
                            : p.front === cutoffFront
                            ? "Lower crowding: removed"
                            : "Later front: no capacity"
                        }}
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p v-if="step === 6" class="formula">
                Earlier fronts fill {{ earlierCount }} of 6 places. Front
                {{ cutoffFront }} has {{ cutoffCount }} communities competing
                for {{ 6 - earlierCount }} places: retain the larger crowding
                distances and remove the rest.
                {{ demo.merged.length - demo.ordered.length }} duplicate
                encodings were removed in this example.
              </p>
              <p class="scene-note">
                ∞ marks a boundary on a nonconstant objective axis. A constant
                axis adds no crowding distance. Higher crowding preserves more
                spread-out solutions.
              </p>
              <details v-if="step === 1">
                <summary>
                  Inspect the ten pair distances for {{ focused.id }}
                </summary>
                <div class="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>Pair</th>
                        <th>Bray–Curtis</th>
                        <th>Jaccard distance</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="p in focused.pairs" :key="p.a + p.b">
                        <th>{{ p.a }} / {{ p.b }}</th>
                        <td>{{ fmt(p.bc) }}</td>
                        <td>{{ fmt(p.jac) }}</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </details>
            </template>
            <div v-else-if="step === 2" class="tournaments">
              <article v-for="(contest, i) in demo.contests" :key="i">
                <p class="eyebrow">TOURNAMENT {{ i + 1 }}</p>
                <div class="contestants">
                  <div
                    v-for="p in [contest.a, contest.b]"
                    :key="p.id"
                    :class="{ winner: p.id === contest.winner.id }"
                  >
                    <strong>{{ p.id }}</strong
                    ><span>Front {{ p.front }}</span
                    ><span>Crowding {{ fmt(p.crowding) }}</span
                    ><b>{{
                      p.id === contest.winner.id ? "✓ Selected" : "Not selected"
                    }}</b>
                  </div>
                </div>
                <p class="decision">{{ contest.reason }}</p>
                <div class="winner-output">
                  Parent {{ i + 1 }} ← Community {{ contest.winner.id }}
                </div>
              </article>
            </div>
            <template v-else
              ><div class="generation-loop">
                <span class="loop-start"
                  >Generation t<br /><b>Survivor population</b></span
                >
                <div>
                  <span>① Tournament selection</span><b>↓</b
                  ><span>② Crossover + repair</span><b>↓</b
                  ><span>③ Swap mutation</span><b>↓</b
                  ><span>④ Merge + elite survival</span>
                </div>
                <span class="loop-end"
                  >Generation t + 1<br /><b
                    >Repeat up to 500 generations ↺</b
                  ></span
                >
              </div>
              <div class="handoff">
                <strong>All final survivors → metabolic ranking</strong>
                <p>
                  The next stage uses the six survivors from this single
                  demonstration generation. It does not pretend that 500
                  generations have run.
                </p>
                <button type="button" @click="choose(1, 2)">
                  Replay selection → survival
                </button>
              </div></template
            >
          </template>

          <template v-else>
            <div class="input-chips">
              <span
                >Shared cohort
                <strong>N = {{ demo.metabolic.length }}</strong></span
              ><span
                >Rank points
                <strong>{{ demo.metabolic.length + 1 }} − rank</strong></span
              >
            </div>
            <template v-if="step === 0"
              ><label class="community-choice"
                >Inspect community
                <select v-model="metabolicFocus">
                  <option v-for="p in demo.metabolic" :key="p.id" :value="p.id">
                    {{ p.id }}
                  </option>
                </select></label
              >
              <div class="table-scroll">
                <table>
                  <caption>
                    Five strains → 5 × 4 / 2 = 10 unique pairs
                  </caption>
                  <thead>
                    <tr>
                      <th>Pair</th>
                      <th>MIP</th>
                      <th>MRO</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="p in focusedMetabolic.pairs" :key="p.a + p.b">
                      <th>{{ p.a }} / {{ p.b }}</th>
                      <td>{{ fmt(p.mip) }}</td>
                      <td>{{ fmt(p.mro) }}</td>
                    </tr>
                  </tbody>
                  <tfoot>
                    <tr>
                      <th>Sum</th>
                      <td>{{ fmt(focusedMetabolic.mip) }}</td>
                      <td>{{ fmt(focusedMetabolic.mro) }}</td>
                    </tr>
                  </tfoot>
                </table>
              </div></template
            >
            <div v-else-if="step === 1" class="table-scroll">
              <table>
                <caption>
                  Two independent rankings → metabolic points
                </caption>
                <thead>
                  <tr>
                    <th>Community</th>
                    <th>MIP sum ↑</th>
                    <th>MIP rank</th>
                    <th>MRO sum ↓</th>
                    <th>MRO rank</th>
                    <th>Point calculation</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="p in [...demo.metabolic].sort(
                      (a, b) => b.metabolicPoints - a.metabolicPoints
                    )"
                    :key="p.id"
                  >
                    <th>{{ p.id }}</th>
                    <td>{{ fmt(p.mip) }}</td>
                    <td>{{ p.mipRank }}</td>
                    <td>{{ fmt(p.mro) }}</td>
                    <td>{{ p.mroRank }}</td>
                    <td>
                      ({{ demo.metabolic.length + 1 }} − {{ p.mipRank }}) + ({{
                        demo.metabolic.length + 1
                      }}
                      − {{ p.mroRank }}) = <b>{{ p.metabolicPoints }}</b>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div v-else-if="step === 2" class="table-scroll">
              <table>
                <caption>
                  Genetic points + metabolic rank points → final score
                </caption>
                <thead>
                  <tr>
                    <th>Community</th>
                    <th>GA rank</th>
                    <th>Metabolic rank</th>
                    <th>GA points</th>
                    <th>Metabolic points*</th>
                    <th>Final points</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="p in demo.metabolic" :key="p.id">
                    <th>{{ p.id }}</th>
                    <td>{{ p.gaRank }}</td>
                    <td>{{ p.metabolicRank }}</td>
                    <td>{{ p.gaPoints }}</td>
                    <td>{{ p.modelPoints }}</td>
                    <td>
                      <b
                        >{{ p.gaPoints }} + {{ p.modelPoints }} =
                        {{ p.combined }}</b
                      >
                    </td>
                  </tr>
                </tbody>
              </table>
              <p class="scene-note">
                *Points from the metabolic rank, not the raw MIP/MRO point sum
                in the previous step. Genetic ordering uses Pareto front, then
                F1 → F2 → F3 descending.
              </p>
            </div>
            <div v-else class="final-order">
              <article v-for="(p, i) in demo.metabolic" :key="p.id">
                <span>{{
                  i && p.combined === demo.metabolic[i - 1].combined
                    ? "="
                    : String(i + 1).padStart(2, "0")
                }}</span>
                <div>
                  <strong>Community {{ p.id }}</strong
                  ><small>{{ selectedStrains(p.mask) }}</small>
                </div>
                <div class="score-track">
                  <i
                    :style="{
                      width: `${
                        (p.combined / (2 * demo.metabolic.length)) * 100
                      }%`,
                    }"
                  />
                </div>
                <b>{{ p.combined }} pts</b>
              </article>
              <p class="scene-note">
                Equal combined scores are shown as ties. Strain labels and pair
                scores are illustrative.
              </p>
            </div>
          </template>
        </div>
        <div class="step-result">
          <span>WHAT CHANGED</span>
          <p>{{ current.result }}</p>
        </div>
        <footer class="playback">
          <button
            type="button"
            :disabled="active === 0 && step === 0"
            @click="back"
          >
            ← Previous
          </button>
          <div>
            <button type="button" :aria-pressed="playing" @click="play">
              {{ playing ? "Pause" : "Play walkthrough" }}</button
            ><button type="button" @click="choose(active)">
              Restart stage
            </button>
          </div>
          <button
            type="button"
            :disabled="last"
            @click="
              playing = false;
              forward();
            "
          >
            {{
              step === currentStage.steps.length - 1 && !last
                ? "Next algorithm"
                : "Next step"
            }}
            →
          </button>
        </footer>
      </div>
    </div>
  </section>
</template>

<style scoped>
.algorithm-journey {
  max-width: 1320px;
  margin: auto;
  padding: 60px 0;
  color: #263f32;
}
.journey-heading {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: end;
  margin-bottom: 30px;
}
.eyebrow {
  margin: 0 0 12px;
  color: #aa762c;
  font-size: 10px;
  letter-spacing: 1.6px;
  font-weight: 600;
}
h2 {
  margin: 0;
  font-size: clamp(25px, 2.4vw, 34px);
  font-weight: 550;
  line-height: 1.5;
}
.journey-heading > p {
  color: #697568;
  font-size: 13px;
  line-height: 1.9;
}
button,
select,
input {
  font: inherit;
}
button {
  cursor: pointer;
}
button:disabled {
  cursor: default;
  opacity: 0.4;
}
button:focus-visible,
select:focus-visible,
input:focus-visible,
summary:focus-visible {
  outline: 3px solid #bd9654;
  outline-offset: 3px;
}
.stages {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  border: 1px solid #dce3d4;
  border-radius: 12px;
  overflow: hidden;
}
.stages button {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 22px 18px;
  background: #fffef9;
  border: 0;
  text-align: left;
  color: #697568;
}
.stages button + button {
  border-left: 1px solid #dce3d4;
}
.stages .active {
  background: #eaf0e3;
  box-shadow: inset 0 -3px #597d50;
  color: #244f3d;
}
.stages button > span {
  color: #aa762c;
  font: 24px Georgia, serif;
}
.stages strong,
.stages small {
  display: block;
}
.stages strong {
  font-size: 13px;
  margin-bottom: 7px;
}
.stages small {
  font-size: 11px;
}
.stages b {
  margin-left: auto;
}
.example-note {
  margin: 18px 0;
  font-size: 11px;
  line-height: 1.8;
  color: #737d6c;
}
.example-note > span {
  color: #9a7134;
  letter-spacing: 1px;
  font-size: 9px;
  margin-right: 12px;
}
.walkthrough {
  display: grid;
  grid-template-columns: 225px minmax(0, 1fr);
  border: 1px solid #dfe4d8;
  border-radius: 14px;
  overflow: hidden;
  background: #fffef9;
}
.step-rail {
  background: #edf1e7;
  padding: 18px 10px;
}
.step-rail button {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 12px;
  border: 0;
  background: none;
  color: #657361;
  text-align: left;
  line-height: 1.5;
  font-size: 12px;
  border-radius: 6px;
}
.step-rail button.current {
  background: #244f3d;
  color: #fff9e9;
}
.step-rail button.done {
  color: #3f7755;
}
.step-rail button span {
  font-size: 10px;
  opacity: 0.7;
}
.step-rail button b {
  margin-left: auto;
}
.process-body {
  min-width: 0;
  padding: 28px;
}
.process-heading h3 {
  font-size: 24px;
  line-height: 1.4;
  margin: 0 0 12px;
  font-weight: 550;
}
.process-heading > p:last-child {
  color: #667561;
  font-size: 13px;
  line-height: 1.85;
  margin: 0 0 22px;
}
.scene {
  border: 1px solid #dfe6d9;
  border-radius: 10px;
  background: #f8faf3;
  padding: 20px;
  min-height: 280px;
  animation: reveal 0.3s ease-out;
}
.input-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}
.input-chips span {
  padding: 9px 12px;
  border: 1px solid #dce5d4;
  background: #fffef9;
  border-radius: 6px;
  font-size: 11px;
}
.input-chips strong {
  margin-left: 6px;
}
.strain-pool {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}
.strain-pool article {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 15px 12px;
  border: 1px solid #c9d9c4;
  border-radius: 8px;
  background: #edf4e5;
}
.strain-pool small {
  font-size: 10px;
  color: #6c7964;
}
.strain-pool b {
  font-size: 10px;
  color: #447847;
}
.strain-pool .excluded {
  background: #f8eee7;
  border-color: #e5cdbb;
}
.strain-pool .excluded b {
  color: #a66149;
}
.table-scroll,
.chromosome-scroll {
  max-width: 100%;
  overflow-x: auto;
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11px;
  text-align: left;
  font-variant-numeric: tabular-nums;
}
caption {
  text-align: left;
  color: #68775e;
  font-size: 11px;
  padding: 12px 0;
}
th,
td {
  padding: 11px 9px;
  border-bottom: 1px solid #e0e6d7;
  white-space: nowrap;
}
thead th {
  background: #eaf0e1;
  font-weight: 500;
  color: #617052;
}
tbody th {
  font-weight: 600;
}
tfoot {
  font-weight: 700;
  background: #edf2e4;
}
meter {
  width: 55px;
  vertical-align: middle;
  accent-color: #557f52;
}
.formula {
  padding: 12px 14px;
  margin-bottom: 16px;
  font-size: 12px;
  line-height: 1.7;
  background: #eaf0e1;
  border-left: 3px solid #a68c52;
}
.scene-note {
  font-size: 11px;
  line-height: 1.85;
  color: #718064;
  margin: 14px 0 0;
}
.calculation-flow {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 20px;
}
.calculation-flow span {
  border: 1px solid #d5dfcb;
  padding: 12px;
  border-radius: 5px;
  background: #fffef9;
  font-size: 11px;
}
.calculation-flow b {
  color: #aa8850;
}
.weight-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
.weight-cards article {
  border: 1px solid #d5dfcb;
  padding: 24px;
  border-radius: 10px;
  background: #fffef9;
}
.weight-cards small {
  font-size: 10px;
  letter-spacing: 1px;
  color: #839174;
}
.weight-cards strong {
  display: block;
  font: 36px Georgia, serif;
  margin: 15px 0;
}
.weight-cards p {
  font-size: 12px;
  line-height: 1.9;
  color: #6b775f;
}
.weight-bar,
.score-track {
  height: 7px;
  border-radius: 7px;
  background: #e5eadb;
  overflow: hidden;
}
.weight-bar i,
.score-track i {
  display: block;
  height: 100%;
  background: #789563;
}
.encoding-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 10px;
  color: #69775e;
  margin-bottom: 20px;
}
.encoding-legend span {
  display: flex;
  gap: 6px;
  align-items: center;
}
.encoding-legend i {
  width: 10px;
  height: 10px;
  border-radius: 2px;
}
.key-a {
  background: #558875;
}
.key-b {
  background: #b7904d;
}
.key-change {
  background: #e9b267;
  border: 2px solid #a96020;
}
.chromosomes {
  min-width: 610px;
  padding: 8px 6px 15px;
  perspective: 900px;
}
.gene-row {
  display: grid;
  grid-template-columns: 120px repeat(10, minmax(27px, 1fr)) 55px;
  gap: 5px;
  align-items: center;
  margin: 10px 0;
}
.gene-row > strong {
  font-size: 10px;
  font-weight: 500;
}
.gene-header {
  font-size: 9px;
  color: #7e8b70;
  text-align: center;
}
.gene-header span {
  text-align: left;
}
.gene-header small {
  font-size: 9px;
}
.gene {
  display: grid;
  place-items: center;
  height: 38px;
  background: #edf1e6;
  border: 1px solid #d4ddc9;
  border-bottom: 4px solid #c4cfb9;
  border-radius: 5px;
  color: #8b967d;
  transform: rotateX(12deg);
  position: relative;
}
.gene.selected {
  background: #558875;
  border-color: #427060;
  color: #fff;
}
.gene.source-b.selected {
  background: #b7904d;
  border-color: #997638;
}
.gene.segment {
  box-shadow: 0 0 0 2px #d8bd79;
}
.gene.cut-left::before,
.gene.cut-right::after {
  content: "";
  position: absolute;
  top: -9px;
  bottom: -9px;
  border-left: 2px dashed #b47934;
}
.gene.cut-left::before {
  left: -5px;
}
.gene.cut-right::after {
  right: -5px;
}
.gene.changed {
  outline: 3px solid #cf8b3f;
  outline-offset: 1px;
}
.gene b {
  font-size: 14px;
}
.gene-count {
  font-size: 10px;
  text-align: right;
  color: #467146;
}
.gene-count.invalid {
  color: #b36746;
  font-weight: 700;
}
.operation-log {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 20px;
}
.operation-log article {
  padding: 16px;
  border: 1px solid #dddfc8;
  border-radius: 6px;
  background: #fff9e9;
}
.operation-log strong {
  font-size: 12px;
}
.operation-log p {
  font-size: 11px;
  line-height: 1.7;
}
.mutation-flow {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  align-items: center;
  margin-top: 24px;
  padding: 20px;
  background: #fffdf2;
  border: 1px solid #e5debf;
  border-radius: 8px;
}
.mutation-flow > span {
  font-size: 21px;
  font-family: Georgia, serif;
}
.mutation-flow small {
  font: 10px Arial, sans-serif;
  display: block;
  margin-top: 8px;
}
.removed {
  color: #a86447;
}
.added {
  color: #4f7e53;
}
.mutation-flow > strong {
  margin-left: auto;
  font-size: 12px;
}
.objective-view {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 18px;
  margin-bottom: 18px;
}
.objective-model {
  background: radial-gradient(ellipse at center, #285144, #193b30);
  border-radius: 10px;
  overflow: hidden;
  color: #c7d8bc;
}
.objective-model svg {
  width: 100%;
  display: block;
}
.objective-model label {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 16px;
  font-size: 10px;
}
.objective-model input {
  min-width: 0;
  width: 100%;
  accent-color: #d5b16e;
}
.objective-model p {
  font-size: 9px;
  line-height: 1.7;
  margin: 14px 16px;
}
.objective-detail {
  padding: 14px 0;
  font-size: 11px;
  line-height: 1.8;
}
.objective-detail > small {
  display: block;
  color: #788468;
  font-size: 10px;
}
select {
  background: #fffef9;
  border: 1px solid #cedbc1;
  border-radius: 4px;
  padding: 7px 10px;
  color: #3e5e42;
  margin: 6px 0;
  max-width: 100%;
}
.objective-detail p {
  margin: 10px 0;
}
tr.dropped {
  color: #a89983;
  background: #f2eee5;
}
summary {
  font-size: 11px;
  cursor: pointer;
  padding: 14px 0 0;
  color: #607e50;
}
.tournaments {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}
.tournaments article {
  background: #fffef9;
  border: 1px solid #d9e3d0;
  border-radius: 9px;
  padding: 18px;
}
.contestants {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.contestants > div {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  border: 1px solid #e0e5d8;
  border-radius: 6px;
  padding: 16px 5px;
  color: #8c947f;
}
.contestants strong {
  font: 30px Georgia, serif;
}
.contestants span,
.contestants b {
  font-size: 10px;
}
.contestants .winner {
  border-color: #8caa76;
  background: #ecf3e3;
  color: #406f46;
}
.decision {
  font-size: 11px;
  line-height: 1.8;
  min-height: 40px;
}
.winner-output {
  font-size: 12px;
  border-top: 1px solid #e0e6d5;
  padding-top: 16px;
  color: #416b45;
}
.generation-loop {
  display: grid;
  gap: 12px;
  text-align: center;
}
.generation-loop > span {
  border: 1px solid #c7d9ba;
  background: #e8f0df;
  padding: 15px;
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.8;
}
.generation-loop > div {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}
.generation-loop > div span {
  padding: 9px 22px;
  border: 1px solid #d5dfc9;
  background: #fffef9;
  border-radius: 5px;
}
.generation-loop b {
  color: #557840;
}
.handoff {
  margin-top: 20px;
  font-size: 13px;
}
.handoff p {
  font-size: 11px;
  line-height: 1.8;
  color: #6c7a60;
}
.handoff button {
  border: 1px solid #bfcfb2;
  background: #fffef9;
  color: #4b6f40;
  padding: 9px 14px;
  border-radius: 5px;
  font-size: 11px;
}
.community-choice {
  font-size: 12px;
  display: flex;
  gap: 12px;
  align-items: center;
}
.final-order article {
  display: flex;
  gap: 14px;
  align-items: center;
  border-bottom: 1px solid #dce5d1;
  padding: 17px 0;
}
.final-order article > span {
  font: 25px Georgia, serif;
  color: #b08a45;
  min-width: 32px;
}
.final-order strong {
  font-size: 12px;
}
.final-order small {
  display: block;
  color: #879376;
  font-size: 9px;
  margin-top: 7px;
}
.score-track {
  flex: 1;
  min-width: 25px;
}
.final-order article > b {
  font-size: 11px;
  min-width: 42px;
  text-align: right;
}
.step-result {
  border-left: 3px solid #a68c52;
  background: #f0f2e6;
  margin-top: 20px;
  padding: 14px 18px;
}
.step-result span {
  font-size: 9px;
  letter-spacing: 1.3px;
  color: #96723a;
}
.step-result p {
  font-size: 12px;
  line-height: 1.8;
  margin: 7px 0 0;
}
.playback {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: space-between;
  align-items: center;
  padding-top: 22px;
}
.playback > div {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.playback button {
  border: 1px solid #d5dfc9;
  background: #fffef9;
  padding: 10px 12px;
  color: #526f45;
  font-size: 11px;
  border-radius: 5px;
}
.playback > button:last-child {
  background: #244f3d;
  border-color: #244f3d;
  color: #fff9e9;
}
@keyframes reveal {
  from {
    opacity: 0.5;
    transform: translateY(5px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@media (max-width: 1050px) {
  .walkthrough {
    grid-template-columns: 190px minmax(0, 1fr);
  }
  .process-body {
    padding: 20px;
  }
  .stages button {
    padding: 18px 12px;
    gap: 10px;
  }
  .stages b {
    display: none;
  }
  .tournaments {
    grid-template-columns: 1fr;
  }
  .objective-view {
    grid-template-columns: 1fr;
  }
  .objective-model svg {
    max-height: 290px;
  }
  .objective-detail {
    padding: 0;
  }
  .strain-pool {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 760px) {
  .algorithm-journey {
    padding: 36px 0;
  }
  .journey-heading {
    display: block;
  }
  .stages {
    grid-template-columns: 1fr;
  }
  .stages button + button {
    border-left: 0;
    border-top: 1px solid #dce3d4;
  }
  .stages button {
    padding: 14px 18px;
  }
  .walkthrough {
    grid-template-columns: minmax(0, 1fr);
  }
  .step-rail {
    display: flex;
    overflow-x: auto;
    gap: 6px;
    padding: 10px;
  }
  .step-rail button {
    width: auto;
    flex: 0 0 150px;
    font-size: 10px;
    padding: 10px;
  }
  .process-body {
    padding: 20px 14px;
  }
  .process-heading h3 {
    font-size: 21px;
  }
  .scene {
    padding: 14px;
  }
  .strain-pool {
    grid-template-columns: 1fr 1fr;
  }
  .weight-cards {
    gap: 12px;
  }
  .weight-cards article {
    padding: 16px 12px;
  }
  .weight-cards strong {
    font-size: 28px;
  }
  .operation-log {
    grid-template-columns: 1fr;
  }
  .playback {
    gap: 8px;
  }
  .playback > div {
    order: 3;
    width: 100%;
    justify-content: center;
  }
  .final-order article {
    flex-wrap: wrap;
  }
  .score-track {
    flex-basis: 30px;
  }
  .final-order small {
    font-size: 8px;
  }
  .mutation-flow {
    padding: 14px;
  }
  .mutation-flow > strong {
    margin-left: 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .scene {
    animation: none;
  }
  .gene {
    transform: none;
  }
}
</style>
