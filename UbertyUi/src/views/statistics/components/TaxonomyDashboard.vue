<script setup>
import { computed, ref } from "vue";
import StatisticsChart from "./StatisticsChart.vue";
import {
  barOptions,
  donutOptions,
  taxonomyComposition,
} from "../statisticsData.mjs";
const props = defineProps({ data: { type: Object, required: true } });
const activeLevel = ref("phylum");
const levels = computed(() => [
  { key: "phylum", label: "Phylum", count: props.data.phylumCount },
  { key: "classLevel", label: "Class", count: props.data.classCount },
  { key: "order", label: "Order", count: props.data.orderCount },
  { key: "family", label: "Family", count: props.data.familyCount },
  { key: "genus", label: "Genus", count: props.data.genusCount },
  { key: "species", label: "Species", count: props.data.speciesCount },
]);
const current = computed(() =>
  levels.value.find((l) => l.key === activeLevel.value)
);
const items = computed(() =>
  [...(props.data[activeLevel.value] || [])].sort((a, b) => b.value - a.value)
);
const leaders = computed(() => items.value.slice(0, 10));
const composition = computed(() =>
  taxonomyComposition(items.value, props.data.totalStrains || 0)
);
</script>
<template>
  <div class="taxonomy-view">
    <div class="level-grid">
      <button
        v-for="level in levels"
        :key="level.key"
        :class="['level-card', { active: activeLevel === level.key }]"
        :aria-pressed="activeLevel === level.key"
        @click="activeLevel = level.key"
      >
        <span>{{ level.label }}</span
        ><strong>{{ (level.count || 0).toLocaleString() }}</strong
        ><small>distinct labels</small>
      </button>
    </div>
    <div class="chart-pair">
      <article class="data-card">
        <div class="card-heading">
          <div>
            <span class="eyebrow">COMPOSITION</span>
            <h3>{{ current.label }} share</h3>
          </div>
          <span class="pill">Top 5 + other</span>
        </div>
        <StatisticsChart
          v-if="composition.length"
          :option="donutOptions(composition)"
          :label="`${current.label} record share`"
        /><el-empty v-else description="No classification data" />
        <p class="footnote">
          Share of all strain records. Other includes remaining labels and
          unrecorded classifications.
        </p>
      </article>
      <article class="data-card">
        <div class="card-heading">
          <div>
            <span class="eyebrow">DISTRIBUTION</span>
            <h3>Leading {{ current.label.toLowerCase() }} groups</h3>
          </div>
          <span class="pill">Top {{ leaders.length }}</span>
        </div>
        <StatisticsChart
          v-if="leaders.length"
          :option="barOptions(leaders)"
          :label="`${current.label} leading groups by strain count`"
        /><el-empty v-else description="No classification data" />
        <p class="footnote">
          Counts reflect stored taxonomy labels; alternative names are not
          merged.
        </p>
      </article>
    </div>
    <article class="data-card table-card">
      <div class="card-heading">
        <h3>Classification records</h3>
        <span class="muted">{{ items.length }} leading groups returned</span>
      </div>
      <el-table :data="items" stripe max-height="380"
        ><el-table-column
          prop="name"
          :label="current.label"
          min-width="230"
        /><el-table-column
          prop="value"
          label="Strain records"
          sortable
          width="180"
        /><el-table-column label="Share of all strains" width="200"
          ><template #default="{ row }"
            >{{
              props.data.totalStrains
                ? ((row.value / props.data.totalStrains) * 100).toFixed(1)
                : "0.0"
            }}%</template
          ></el-table-column
        ></el-table
      >
    </article>
  </div>
</template>
<style scoped>
.level-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  margin-bottom: 22px;
}
.level-card {
  text-align: left;
  background: #fff;
  border: 1px solid #dfe7e1;
  padding: 17px 20px;
  border-radius: 12px;
  cursor: pointer;
  color: #658073;
  transition: background 0.2s, border-color 0.2s;
}
.level-card strong {
  display: block;
  font-size: 27px;
  color: #234d3f;
  margin: 8px 0 2px;
  font-weight: 650;
}
.level-card small {
  font-size: 10px;
}
.level-card.active {
  background: #eaf3ed;
  border-color: #6b9d80;
  box-shadow: inset 0 3px #38795c;
}
.level-card:hover {
  border-color: #6b9d80;
}
.level-card:focus-visible {
  outline: 2px solid #287d72;
  outline-offset: 2px;
}
@media (max-width: 850px) {
  .level-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 480px) {
  .level-card {
    padding: 12px;
  }
}
</style>
