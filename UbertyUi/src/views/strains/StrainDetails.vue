<script setup>
import { computed } from 'vue'
import { hasDetailValue } from './detailValue'

const props = defineProps({
  modelValue: Boolean,
  strain: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['update:modelValue'])
const range = (min, max) => {
  if (!hasDetailValue(min) && !hasDetailValue(max)) return null
  if (!hasDetailValue(min)) return `≤ ${max}`
  if (!hasDetailValue(max)) return `≥ ${min}`
  return `${min} – ${max}`
}
const sections = computed(() => {
  const s = props.strain || {}
  return [
    { title: 'Basic information', fields: [
      ['Strain ID', s.number], ['Scientific name', s.scientificName],
      ['Full scientific name', s.fullScientificName], ['DSM number', s.dsmNumber],
      ['Other strain number', s.strainNumber, null, true]
    ] },
    { title: 'Taxonomy', fields: [
      ['Domain', s.domain], ['Phylum', s.phylum], ['Class', s.classField],
      ['Order', s.order], ['Family', s.family], ['Genus', s.genus], ['Species', s.species]
    ] },
    { title: 'Growth & tolerance', fields: [
      ['Growth pH', range(s.phGrowthMin, s.phGrowthMax)],
      ['Growth salinity', range(s.saltGrowthMin, s.saltGrowthMax), '%'],
      ['Optimum pH', range(s.phOptimumMin, s.phOptimumMax)],
      ['Optimum salinity', range(s.saltOptimumMin, s.saltOptimumMax), '%']
    ] },
    { title: 'Plant growth-promoting traits', fields: [
      ['IAA production', s.iaaProduction, 'μg/mL'],
      ['Phosphate solubilization', s.phosphateSolubilization, 'μg/mL'],
      ['Nitrogen fixation', s.nitrogenFixation, 'μmol C₂H₄/h/mg protein'],
      ['EPS production', s.epsProduction, 'mg/L'],
      ['ACC deaminase', s.accDeaminase, 'μmol α-KB/h/mg protein']
    ] },
    { title: 'Isolation source', fields: [
      ['Level 1', s.isolationSourceLevel1], ['Level 2', s.isolationSourceLevel2],
      ['Level 3', s.isolationSourceLevel3]
    ] },
    { title: 'Genome information', fields: [
      ['INSDC accession', s.genomeSequencesInsdcAccession],
      ['Assembly level', s.genomeSequencesAssemblyLevel]
    ] }
  ].map(section => ({ ...section, fields: section.fields.filter(([, value]) => hasDetailValue(value)) }))
})
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="Strain details"
    width="min(960px, 94vw)"
    top="5vh"
    class="strain-detail-dialog"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div class="detail-content">
      <header class="strain-identity">
        <span class="identity-label">STRAIN RECORD</span>
        <h2>{{ strain?.scientificName || strain?.fullScientificName || 'Unnamed strain' }}</h2>
        <span v-if="hasDetailValue(strain?.number)" class="identity-id">Strain ID · {{ strain.number }}</span>
      </header>
      <div class="detail-sections">
        <section v-for="(section, index) in sections" :key="section.title" class="detail-section" :aria-label="section.title">
          <div class="section-heading">
            <h3>{{ section.title }}</h3>
          </div>
          <dl v-if="section.fields.length" class="detail-fields" :class="{ 'source-fields': index === 4 }">
            <div v-for="[label, value, unit, wide] in section.fields" :key="label" class="detail-field" :class="{ 'wide-field': wide }">
              <dt>{{ label }}<span v-if="unit" class="field-unit">{{ unit }}</span></dt>
              <dd>
                <a v-if="label === 'INSDC accession' && strain?.insdcAccessionLink" :href="strain.insdcAccessionLink" target="_blank" rel="noopener noreferrer">{{ value }} <span aria-hidden="true">↗</span></a>
                <template v-else>{{ value }}</template>
              </dd>
            </div>
          </dl>
          <p v-else class="empty-section">No data available.</p>
        </section>
      </div>
    </div>
  </el-dialog>
</template>

<style scoped>
.detail-content { max-height: 74vh; overflow-y: auto; padding-right: 8px; color: #303133; }
.strain-identity { padding: 22px 24px; margin-bottom: 22px; border-bottom: 1px solid #e5e7eb; background: #fff; }
.identity-label { font-size: 10px; font-weight: 700; letter-spacing: 1.8px; color: #777; }
.strain-identity h2 { margin: 8px 0 12px; font: italic 26px/1.35 Georgia, serif; color: #303133; overflow-wrap: anywhere; }
.identity-id { display: inline-block; font-size: 12px; color: #666; }
.detail-sections { display: grid; gap: 18px; }
.detail-section { border: 1px solid #e5e7eb; border-radius: 4px; overflow: hidden; background: #fff; }
.section-heading { display: flex; align-items: center; gap: 10px; padding: 13px 18px; background: #fff; border-bottom: 1px solid #e5e7eb; }
.section-heading h3 { margin: 0; font-size: 15px; font-weight: 600; line-height: 1.5; color: #303133; }
.detail-fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); margin: 0; padding: 4px 18px; column-gap: 28px; }
.detail-field { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr); align-content: start; gap: 14px; padding: 14px 0; border-bottom: 1px solid #f0f0f0; font-size: 13px; line-height: 1.6; }
.detail-field dt { color: #6b7280; }
.field-unit { display: block; font-size: 11px; }
.detail-field dd { margin: 0; color: #303133; font-weight: 500; overflow-wrap: anywhere; font-variant-numeric: tabular-nums; }
.detail-field a { color: #246857; text-underline-offset: 3px; }
.wide-field { grid-column: 1 / -1; grid-template-columns: minmax(0, 1fr) minmax(0, 3.5fr); }
.source-fields { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.source-fields .detail-field { grid-template-columns: 1fr; gap: 4px; }
.empty-section { margin: 0; padding: 18px; color: #767676; font-size: 13px; }
@media (max-width: 640px) {
  .detail-content { padding-right: 4px; }
  .strain-identity { padding: 18px; }
  .strain-identity h2 { font-size: 22px; }
  .detail-fields, .source-fields { grid-template-columns: 1fr; }
  .detail-field, .wide-field, .source-fields .detail-field { grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr); gap: 14px; }
}
</style>
