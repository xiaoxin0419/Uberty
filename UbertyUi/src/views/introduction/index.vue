<template>
  <div class="introduction-page">
    <h1>introduction</h1>
    <el-card shadow="never">
      <h2>About Uberty</h2>
      <p>Uberty is a Synthetic Microbiome Intelligent Recommendation Platform.</p>
      <p>
        Explore strain records and environmental metadata, design synthetic microbial
        communities, and connect research tools through API services.
      </p>
      <p>
        Visit <router-link to="/statistics">Statistics</router-link> to explore
        database totals and taxonomic distributions.
      </p>
    </el-card>
  </div>
</template>

<style scoped>
.introduction-page {
  padding: 24px;
  color: #1f2937;
}

h1 {
  margin: 0 0 24px;
}

h2 {
  margin-top: 0;
}

p {
  line-height: 1.8;
  color: #4b5563;
}

a {
  color: #337ecc;
}
</style>
