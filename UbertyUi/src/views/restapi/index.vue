<script setup>
const endpoints = [
  {
    method: 'GET',
    path: '/api/strain/page',
    description: 'Search and paginate strains from microbial_strains_pro.',
    params: 'page, pageSize, scientificName, strainNumber, strainId, domain, phylum, classField, order, family, genus, species, isolationSourceLevel1–3'
  },
  {
    method: 'POST',
    path: '/api/strain/imports',
    description: 'Import the 28-column microbial_strains_pro Excel format. Column A starts with Scientific name; the internal strain ID is generated automatically.',
    params: 'multipart/form-data field: file'
  },
  {
    method: 'GET',
    path: '/api/strain/export',
    description: 'Export all microbial_strains_pro records as Excel.',
    params: 'None'
  },
  {
    method: 'GET',
    path: '/api/registry/taxonomy',
    description: 'Get taxonomy and type-strain distributions.',
    params: 'None'
  },
  {
    method: 'GET',
    path: '/api/statistics',
    description: 'Get strain and taxonomy totals.',
    params: 'None'
  },
  {
    method: 'POST',
    path: '/api/ai/chat',
    description: 'Ask the Uberty AI assistant about strains.',
    params: 'JSON body defined by the AI chat client'
  }
]
</script>

<template>
  <div class="api-page">
    <header>
      <h1>Uberty REST API</h1>
      <p>Current endpoints backed by <code>microbial_strains_pro</code>.</p>
    </header>

    <el-card v-for="endpoint in endpoints" :key="endpoint.path" shadow="never" class="endpoint">
      <div class="endpoint-title">
        <el-tag :type="endpoint.method === 'GET' ? 'success' : 'warning'">
          {{ endpoint.method }}
        </el-tag>
        <code>{{ endpoint.path }}</code>
      </div>
      <p>{{ endpoint.description }}</p>
      <div class="params"><strong>Parameters:</strong> {{ endpoint.params }}</div>
    </el-card>
  </div>
</template>

<style scoped>
.api-page {
  max-width: 980px;
  padding: 28px;
  margin: 0 auto;
}

header {
  margin-bottom: 24px;
}

h1 {
  margin-bottom: 8px;
}

header p,
.endpoint p,
.params {
  color: #606266;
}

.endpoint {
  margin-bottom: 14px;
}

.endpoint-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.endpoint-title code {
  font-size: 15px;
  color: #1f2937;
}

.params {
  font-size: 14px;
}
</style>
