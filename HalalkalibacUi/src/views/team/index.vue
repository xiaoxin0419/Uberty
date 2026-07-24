<script setup>
import { onMounted, ref, computed } from 'vue'
import { getTeamListApi } from '@/api/team'

const tableData = ref([])

onMounted(() => {
  loadTeamList()
})

const loadTeamList = async () => {
  const result = await getTeamListApi()
  if (result.code) {
    tableData.value = result.data
  }
}

const activeMembers = computed(() => {
  return tableData.value.filter(member => member.isMain === 1)
})

const otherMembers = computed(() => {
  return tableData.value.filter(member => member.isMain === 0)
})

const getIsMainText = (isMain) => {
  return isMain === 1 ? 'Project Leader' : ''
}
</script>

<template>
  <div class="container">
    <div id="title">Development Team</div>
    <br>

    <!-- Active Members Section -->
    <el-card shadow="hover" class="mb-6">
      <template #header>
        <div class="card-header">
          <span class="section-title">Active Members</span>
        </div>
      </template>
      <div class="team-grid">
        <div v-for="member in activeMembers" :key="member.id" class="team-card">
          <div class="team-card-header">
            <h3 class="member-name">{{ member.name }}</h3>
            <el-tag type="success" v-if="member.isMain === 1" class="leader-tag">
              {{ getIsMainText(member.isMain) }}
            </el-tag>
          </div>
          <div class="member-position">{{ member.position }}</div>
          <div class="member-responsibility">{{ member.responsibility }}</div>
        </div>
        <div v-for="member in otherMembers" :key="member.id" class="team-card">
          <div class="team-card-header">
            <h3 class="member-name">{{ member.name }}</h3>
          </div>
          <div class="member-position">{{ member.position }}</div>
          <div class="member-responsibility">{{ member.responsibility }}</div>
        </div>
      </div>
    </el-card>

    <!-- Team Description -->
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="section-title">About the Team</span>
        </div>
      </template>
      <div class="team-description">
        <p>
          The highly motivated team is currently working on bringing new features to the comprehensive Halalkalibac data.
          With expertise in various fields, the team is dedicated to maintaining and enhancing the database.
        </p>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.card-header {
  margin-bottom: 20px;
}

.section-title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}

.team-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.team-card {
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  padding: 20px;
  background-color: #f9f9f9;
  transition: all 0.3s ease;
}

.team-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.team-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 10px;
}

.member-name {
  font-size: 18px;
  font-weight: bold;
  color: #333;
  margin: 0;
}

.leader-tag {
  font-size: 12px;
  padding: 2px 8px;
}

.member-position {
  font-size: 14px;
  color: #666;
  margin: 10px 0;
  font-style: italic;
}

.member-responsibility {
  font-size: 14px;
  color: #555;
  line-height: 1.4;
}

.team-description {
  line-height: 1.6;
  color: #444;
}

.mb-6 {
  margin-bottom: 30px;
}
</style>