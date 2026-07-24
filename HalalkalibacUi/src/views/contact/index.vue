<script setup>
import { ref, onMounted } from 'vue'
import { getEmailApi } from '@/api/contact'

const selectedSubject = ref('')
const subjects = [
  { value: 'bug', label: 'Bug Report' },
  { value: 'feature', label: 'Feature Request' },
  { value: 'strain', label: 'Register Strains' },
  { value: 'other', label: 'Other' }
]

const emailAddress = ref('')

const loadEmail = async () => {
  const result = await getEmailApi()
  if (result.code && result.data) {
    emailAddress.value = result.data.email
  }
}

const openEmailClient = () => {
  if (!selectedSubject.value) {
    alert('Please select a subject first')
    return
  }
  if (!emailAddress.value) {
    alert('Email address not available')
    return
  }
  const subjectMap = {
    bug: 'Bug Report',
    feature: 'Feature Request',
    strain: 'Register Strains',
    other: 'Contact'
  }
  const subject = subjectMap[selectedSubject.value]
  window.location.href = `mailto:${emailAddress.value}?subject=${encodeURIComponent(subject)}`
}

onMounted(() => {
  loadEmail()
})
</script>

<template>
  <div class="container">
    <div id="title">Contact</div>
    <br>

    <el-card shadow="hover" class="contact-intro">
      <div class="intro-content">
        <h2 class="intro-title">Get in Touch</h2>
        <p class="intro-text">
          Halalkalibac is a comprehensive database service developed to provide detailed information
          about microbial strains. We are continuously working to improve and expand our database.
        </p>
        <p class="intro-text">
          If you find any bugs, have feature suggestions, or wish to register strains,
          please feel free to contact us!
        </p>
      </div>
    </el-card>

    <el-card shadow="hover" class="contact-form">
      <template #header>
        <div class="card-header">
          <span class="section-title">Send us an Email</span>
        </div>
      </template>

      <div class="form-content">
        <p class="form-instruction">
          First select the appropriate subject for your inquiry and click on the
          <strong>Email Client</strong> button. This will open your default email client
          where you can formulate and send your message.
        </p>

        <p class="form-note">
          <el-icon><InfoFilled /></el-icon>
          If possible, please try not to change the subject of the email,
          as this will make it easier for us to assign your issue.
        </p>

        <el-form label-width="120px" class="contact-form-inner">
          <el-form-item label="Subject">
            <el-select v-model="selectedSubject" placeholder="Please select a subject" style="width: 100%;">
              <el-option
                v-for="item in subjects"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="openEmailClient" :disabled="!selectedSubject">
              Email Client
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <el-card shadow="hover" class="contact-info">
      <template #header>
        <div class="card-header">
          <span class="section-title">Additional Information</span>
        </div>
      </template>

      <el-descriptions :column="1" border>
        <el-descriptions-item label="Service Type">
          Microbial Strain Information Database
        </el-descriptions-item>
        <el-descriptions-item label="Data Policy">
          We collect exclusively anonymized data. Please refer to our privacy policy for more information.
        </el-descriptions-item>
        <el-descriptions-item label="Response Time">
          We typically respond within 2-3 business days.
        </el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<style scoped>
.contact-intro {
  margin-bottom: 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  color: white;
}

.contact-intro :deep(.el-card__body) {
  color: white;
}

.intro-title {
  font-size: 28px;
  margin-bottom: 16px;
  color: white;
}

.intro-text {
  font-size: 16px;
  line-height: 1.6;
  margin-bottom: 12px;
  opacity: 0.95;
}

.intro-text:last-child {
  margin-bottom: 0;
}

.section-title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}

.form-content {
  padding: 10px 0;
}

.form-instruction {
  font-size: 15px;
  color: #555;
  line-height: 1.6;
  margin-bottom: 16px;
}

.form-note {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #909399;
  background-color: #f5f7fa;
  padding: 12px;
  border-radius: 6px;
  margin-bottom: 24px;
}

.contact-form-inner {
  max-width: 500px;
}



.contact-info {
  margin-top: 24px;
}

.card-header {
  margin-bottom: 0;
}
</style>