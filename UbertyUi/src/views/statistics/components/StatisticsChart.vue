<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from "vue";
import * as echarts from "echarts";

const props = defineProps({
  option: { type: Object, required: true },
  label: String,
});
const element = ref();
let chart, observer;
const draw = () => {
  if (!element.value) return;
  chart ||= echarts.init(element.value, null, { renderer: "svg" });
  chart.setOption(props.option, { notMerge: true });
};
watch(() => props.option, draw, { deep: true, flush: "post" });
onMounted(() => {
  draw();
  observer = new ResizeObserver(() => chart?.resize());
  observer.observe(element.value);
});
onBeforeUnmount(() => {
  observer?.disconnect();
  chart?.dispose();
});
</script>

<template>
  <div
    ref="element"
    class="statistics-chart"
    role="img"
    :aria-label="label"
  ></div>
</template>
<style scoped>
.statistics-chart {
  width: 100%;
  height: 350px;
  min-width: 0;
}
</style>
