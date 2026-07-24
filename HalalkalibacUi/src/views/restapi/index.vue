<script setup>
import { ref } from 'vue'

const activeTab = ref('endpoints')

const apiEndpoints = [
  {
    id: 1,
    endpoint: '/api/strains/page',
    method: 'GET',
    description: '分页查询菌株信息',
    parameters: [
      { name: 'strainName', type: 'String', required: false, description: '菌株名称' },
      { name: 'strainId', type: 'String', required: false, description: '菌株ID' },
      { name: 'page', type: 'Integer', required: true, description: '页码' },
      { name: 'pageSize', type: 'Integer', required: true, description: '每页大小' },
      { name: 'domain', type: 'String', required: false, description: '域' },
      { name: 'phylum', type: 'String', required: false, description: '门' },
      { name: 'classField', type: 'String', required: false, description: '纲' },
      { name: 'order', type: 'String', required: false, description: '目' },
      { name: 'family', type: 'String', required: false, description: '科' },
      { name: 'genus', type: 'String', required: false, description: '属' },
      { name: 'species', type: 'String', required: false, description: '种' }
    ],
    response: {
      code: 200,
      message: 'success',
      data: {
        total: 100,
        items: [
          {
            strainId: 'H001',
            strainName: 'Halalkalibac salinus',
            domain: 'Bacteria',
            phylum: 'Firmicutes',
            class: 'Bacilli',
            order: 'Bacillales',
            family: 'Bacillaceae',
            genus: 'Halalkalibac',
            species: 'salinus'
          }
        ]
      }
    }
  },
  {
    id: 2,
    endpoint: '/api/team/list',
    method: 'GET',
    description: '获取团队成员列表',
    parameters: [],
    response: {
      code: 200,
      message: 'success',
      data: [
        {
          id: 1,
          name: 'Dr. John Doe',
          position: 'Principal Investigator',
          email: 'john.doe@example.com',
          bio: 'Expert in halophilic bacteria'
        }
      ]
    }
  },
  {
    id: 3,
    endpoint: '/api/contact/email',
    method: 'GET',
    description: '获取联系邮箱',
    parameters: [],
    response: {
      code: 200,
      message: 'success',
      data: {
        email: 'halalkalibac@example.com'
      }
    }
  },
  {
    id: 4,
    endpoint: '/api/statistics',
    method: 'GET',
    description: '获取统计数据',
    parameters: [],
    response: {
      code: 200,
      message: 'success',
      data: {
        totalStrains: 1000,
        typeStrains: 100,
        deposits: 500,
        taxonNames: 200,
        ids: 800
      }
    }
  }
]



const selectedEndpoint = ref(null)

const selectEndpoint = (endpoint) => {
  selectedEndpoint.value = endpoint
}
</script>

<template>
  <div class="container">
    <div id="title">Rest API</div>
    <br>

    <div class="api-content">
      <!-- 标签页 -->
      <el-tabs v-model="activeTab">
        <el-tab-pane label="API Endpoints" name="endpoints">
          <div class="endpoints-container">
            <!-- 左侧端点列表 -->
            <div class="endpoints-list">
              <el-card shadow="hover" class="endpoint-item" 
                v-for="endpoint in apiEndpoints" 
                :key="endpoint.id"
                :class="{ active: selectedEndpoint?.id === endpoint.id }"
                @click="selectEndpoint(endpoint)"
              >
                <div class="endpoint-header">
                  <el-tag :type="endpoint.method === 'GET' ? 'success' : 'warning'" size="small">
                    {{ endpoint.method }}
                  </el-tag>
                  <span class="endpoint-path">{{ endpoint.endpoint }}</span>
                </div>
                <div class="endpoint-description">{{ endpoint.description }}</div>
              </el-card>
            </div>

            <!-- 右侧端点详情 -->
            <div class="endpoint-details" v-if="selectedEndpoint">
              <el-card shadow="hover">
                <template #header>
                  <div class="detail-header">
                    <el-tag :type="selectedEndpoint.method === 'GET' ? 'success' : 'warning'">
                      {{ selectedEndpoint.method }}
                    </el-tag>
                    <span class="detail-path">{{ selectedEndpoint.endpoint }}</span>
                  </div>
                </template>

                <div class="detail-section">
                  <h3>Description</h3>
                  <p>{{ selectedEndpoint.description }}</p>
                </div>

                <div class="detail-section" v-if="selectedEndpoint.parameters.length > 0">
                  <h3>Parameters</h3>
                  <el-table :data="selectedEndpoint.parameters" style="width: 100%">
                    <el-table-column prop="name" label="Name" width="120" />
                    <el-table-column prop="type" label="Type" width="100" />
                    <el-table-column prop="required" label="Required" width="100">
                      <template #default="scope">
                        <el-tag :type="scope.row.required ? 'danger' : 'success'" size="small">
                          {{ scope.row.required ? 'Yes' : 'No' }}
                        </el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column prop="description" label="Description" />
                  </el-table>
                </div>

                <div class="detail-section">
                  <h3>Response</h3>
                  <pre class="response-code">{{ JSON.stringify(selectedEndpoint.response, null, 2) }}</pre>
                </div>
              </el-card>
            </div>
            <div class="endpoint-details empty" v-else>
              <div class="empty-state">
                <el-icon class="empty-icon"><Reading /></el-icon>
                <p>Select an API endpoint to view details</p>
              </div>
            </div>
          </div>
        </el-tab-pane>



        <el-tab-pane label="Usage Guide" name="guide">
          <div class="guide-container">
            <el-card shadow="hover">
              <h3>Getting Started</h3>
              <p>Welcome to the Halalkalibac REST API. This API provides access to strain information, team members, contact details, and statistics.</p>

              <h3>Base URL</h3>
              <pre class="code-block">http://localhost:8080</pre>

              <h3>Authentication</h3>
              <p>Currently, no authentication is required to access the API.</p>

              <h3>Response Format</h3>
              <p>All API responses follow the same format:</p>
              <pre class="code-block">{
  "code": 200,
  "message": "success",
  "data": { ... }
}</pre>

              <h3>Error Handling</h3>
              <p>In case of an error, the API will return a response with an error code and message:</p>
              <pre class="code-block">{
  "code": 400,
  "message": "Bad request",
  "data": null
}</pre>

              <h3>Rate Limiting</h3>
              <p>Currently, there are no rate limits for API requests.</p>
            </el-card>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<style scoped>
.container {
  padding: 20px;
}

#title {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin-bottom: 20px;
}

.api-content {
  margin-top: 20px;
}

/* Endpoints Tab */
.endpoints-container {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 20px;
  height: 600px;
}

.endpoints-list {
  overflow-y: auto;
  max-height: 100%;
}

.endpoint-item {
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.endpoint-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.endpoint-item.active {
  border-left: 4px solid #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.endpoint-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.endpoint-path {
  font-weight: bold;
  color: #333;
  font-family: monospace;
  font-size: 14px;
}

.endpoint-description {
  font-size: 13px;
  color: #666;
  line-height: 1.4;
}

.endpoint-details {
  overflow-y: auto;
  max-height: 100%;
}

.endpoint-details.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f9f9f9;
  border-radius: 8px;
  border: 2px dashed #e6e6e6;
}

.empty-state {
  text-align: center;
  color: #999;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.detail-path {
  font-weight: bold;
  color: #333;
  font-family: monospace;
  font-size: 16px;
}

.detail-section {
  margin-top: 20px;
}

.detail-section h3 {
  font-size: 16px;
  font-weight: bold;
  color: #333;
  margin-bottom: 10px;
  border-bottom: 1px solid #e6e6e6;
  padding-bottom: 6px;
}

.response-code {
  background-color: #f5f7fa;
  border: 1px solid #e6e6e6;
  border-radius: 4px;
  padding: 12px;
  font-family: monospace;
  font-size: 13px;
  line-height: 1.5;
  overflow-x: auto;
  white-space: pre-wrap;
}



/* Usage Guide Tab */
.guide-container h3 {
  font-size: 16px;
  font-weight: bold;
  color: #333;
  margin-top: 20px;
  margin-bottom: 10px;
  border-bottom: 1px solid #e6e6e6;
  padding-bottom: 6px;
}

.guide-container p {
  line-height: 1.6;
  color: #666;
  margin-bottom: 15px;
}

@media (max-width: 1200px) {
  .endpoints-container {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
    height: auto;
  }
  
  .endpoints-list {
    max-height: 300px;
  }
  
  .endpoint-details {
    max-height: 500px;
  }
}

@media (max-width: 768px) {
  .container {
    padding: 10px;
  }
  
  #title {
    font-size: 20px;
  }
  
  .endpoint-path {
    font-size: 12px;
  }
  
  .detail-path {
    font-size: 14px;
  }
  
  .code-block {
    font-size: 12px;
    padding: 12px;
  }
}
</style>