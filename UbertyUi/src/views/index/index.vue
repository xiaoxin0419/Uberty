<script setup>
import { useRouter } from 'vue-router'
import { Coin, Connection, Cpu, DataAnalysis, Message, Notebook, Right, User } from '@element-plus/icons-vue'

const router = useRouter()

const openModule = (path) => {
  if (path) router.push(path)
}
</script>

<template>
  <main class="home-page">
    <div class="ambient ambient-one"></div>
    <div class="ambient ambient-two"></div>

    <section class="hero">
      <div class="brand-lockup">
        <div class="brand-line">
          <img class="brand-emblem" src="/favicon.png" alt="Uberty emblem" />
          <div class="wordmark">
            <h1>Uberty</h1>
            <svg
              class="leaf-mark"
              viewBox="0 0 64 72"
              aria-hidden="true"
              focusable="false"
            >
              <path class="sprout-stem" d="M31 68C31.5 55 30 42 27 29" />
              <path
                class="sprout-leaf"
                d="M27.5 31.5C17.5 32.2 8.6 26.8 5 17.5c10.4-2.2 20.3.7 25.2 9.4-1.2 1.8-2 3.2-2.7 4.6Z"
              />
              <path class="sprout-vein" d="M27 29C21 24.2 15 21 8.8 19.2" />
              <path
                class="sprout-leaf"
                d="M30 24.8C31.8 13.4 40.2 5.2 51.8 4c1.3 11.4-3.3 21.4-15 25.7-2.4-1.2-4.6-2.8-6.8-4.9Z"
              />
              <path class="sprout-vein" d="M32.5 25.5C38.3 18 44.3 11.9 49.8 7.1" />
            </svg>
          </div>
        </div>
        <p class="platform-name">Synthetic Microbiome Intelligent Recommendation Platform</p>
      </div>

      <div class="hero-copy">
        <p class="eyebrow">MICROBIOME INTELLIGENCE</p>
        <h2>Intelligent recommendations.<br />Precise matching.<br />A stronger agricultural future.</h2>
        <div class="accent-line"></div>
        <p class="value-line">Data-driven <span>·</span> Intelligent algorithms <span>·</span> Scientific decisions</p>
      </div>
    </section>

    <section class="module-grid" aria-label="Uberty platform modules">
      <article
        class="module-card database-card"
        tabindex="0"
        role="link"
        aria-label="Open Strain Data Center"
        @click="openModule('/strains')"
        @keyup.enter="openModule('/strains')"
      >
        <div class="module-icon">
          <el-icon><Coin /></el-icon>
        </div>
        <div class="module-content">
          <span class="module-number">01</span>
          <h3>Strain Data Center</h3>
          <div class="short-line"></div>
          <p>Explore integrated strain records and environmental metadata.</p>
          <div class="feature-list">
            <span>Basic Search</span>
            <span>Advanced Search</span>
            <span>Isolation Source Search</span>
          </div>
        </div>
        <button class="card-arrow" type="button" aria-label="Open Strain Data Center">
          <el-icon><Right /></el-icon>
        </button>
      </article>

      <article
        class="module-card syncom-card"
        tabindex="0"
        role="link"
        aria-label="Open SynCom Designer"
        @click="openModule('/syncom')"
        @keyup.enter="openModule('/syncom')"
      >
        <div class="module-icon">
          <el-icon><Cpu /></el-icon>
        </div>
        <div class="module-content">
          <span class="module-number">02</span>
          <div class="title-row">
            <h3>Syncom</h3>
            <span class="status-pill">New</span>
          </div>
          <div class="short-line"></div>
          <p>Synthetic community recommendations powered by intelligent matching.</p>
          <div class="feature-list">
            <span>Community Design</span>
            <span>Compatibility Analysis</span>
          </div>
        </div>
        <button class="card-arrow" type="button" aria-label="Open SynCom Designer">
          <el-icon><Right /></el-icon>
        </button>
      </article>

      <article
        class="module-card api-card"
        tabindex="0"
        role="link"
        aria-label="Open API Services"
        @click="openModule('/restapi')"
        @keyup.enter="openModule('/restapi')"
      >
        <div class="module-icon">
          <el-icon><Connection /></el-icon>
        </div>
        <div class="module-content">
          <span class="module-number">03</span>
          <h3>API Services</h3>
          <div class="short-line"></div>
          <p>Connect trusted strain data to research tools and applications.</p>
          <div class="feature-list">
            <span>Open Data Access</span>
            <span>Integration Ready</span>
          </div>
        </div>
        <button class="card-arrow" type="button" aria-label="Open API Services">
          <el-icon><Right /></el-icon>
        </button>
      </article>
    </section>

    <section class="quick-access" aria-label="More Uberty resources">
      <h3 class="quick-access-title">Explore more</h3>
      <div class="quick-access-grid">
        <div
          class="quick-link"
          tabindex="0"
          role="link"
          aria-label="Open Taxonomy Dashboard"
          @click="openModule('/registry')"
          @keyup.enter="openModule('/registry')"
        >
          <el-icon><DataAnalysis /></el-icon>
          <span>Taxonomy Dashboard</span>
        </div>
        <div
          class="quick-link"
          tabindex="0"
          role="link"
          aria-label="Open Statistics"
          @click="openModule('/statistics')"
          @keyup.enter="openModule('/statistics')"
        >
          <el-icon><Notebook /></el-icon>
          <span>Statistics</span>
        </div>
        <div
          class="quick-link"
          tabindex="0"
          role="link"
          aria-label="Open Team"
          @click="openModule('/team')"
          @keyup.enter="openModule('/team')"
        >
          <el-icon><User /></el-icon>
          <span>Team</span>
        </div>
        <div
          class="quick-link"
          tabindex="0"
          role="link"
          aria-label="Open Contact"
          @click="openModule('/contact')"
          @keyup.enter="openModule('/contact')"
        >
          <el-icon><Message /></el-icon>
          <span>Contact</span>
        </div>
      </div>
    </section>

    <footer class="home-footer">
      <span>© 2026 Uberty</span>
      <span>Microbial intelligence for sustainable innovation</span>
    </footer>
  </main>
</template>

<style scoped>
.home-page {
  --ivory: #f8f4e9;
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  color: var(--ivory);
  background:
    linear-gradient(90deg, rgba(3, 21, 39, 0.15) 0%, rgba(3, 24, 46, 0.08) 38%, rgba(21, 32, 48, 0.02) 72%, rgba(20, 12, 24, 0.05) 100%),
    linear-gradient(0deg, rgba(2, 15, 27, 0.15) 0%, transparent 65%),
    url('@/assets/hero-bg-sunrise.jpg') center / cover no-repeat;
  font-family: Inter, "Helvetica Neue", Arial, sans-serif;
}

.home-page::after {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  content: "";
  background: linear-gradient(180deg, rgba(0, 0, 0, 0), rgba(0, 0, 0, 0.04));
}

.hero,
.module-grid,
.home-footer {
  position: relative;
  z-index: 2;
}

.hero {
  display: grid;
  grid-template-columns: minmax(320px, 0.78fr) minmax(420px, 1.22fr);
  gap: clamp(48px, 8vw, 140px);
  max-width: 1480px;
  padding: clamp(48px, 7vh, 88px) clamp(42px, 6vw, 96px) 36px;
  margin: 0 auto;
}

.brand-line {
  display: flex;
  align-items: center;
  gap: 18px;
}

.brand-emblem {
  width: clamp(92px, 7vw, 118px);
  height: clamp(92px, 7vw, 118px);
  object-fit: contain;
  filter: drop-shadow(0 10px 22px rgba(0, 0, 0, 0.32));
}

.wordmark {
  position: relative;
  display: inline-block;
}

.brand-line h1 {
  margin: 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(74px, 8vw, 126px);
  font-weight: 400;
  line-height: 0.9;
  letter-spacing: -0.06em;
  text-shadow: 0 5px 24px rgba(0, 0, 0, 0.28);
}

.leaf-mark {
  position: absolute;
  top: -35px;
  right: -41px;
  width: 61px;
  height: 69px;
  overflow: visible;
  filter: drop-shadow(0 4px 7px rgba(0, 0, 0, 0.2));
  transform: rotate(5deg);
}

.sprout-stem,
.sprout-vein {
  fill: none;
  stroke: var(--ivory);
  stroke-linecap: round;
  stroke-linejoin: round;
}

.sprout-stem {
  stroke-width: 3.2;
}

.sprout-leaf {
  fill: var(--ivory);
}

.sprout-vein {
  opacity: 0.55;
  stroke: rgba(34, 69, 55, 0.72);
  stroke-width: 1.15;
}

.platform-name {
  max-width: 540px;
  margin: 32px 0 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(18px, 1.45vw, 25px);
  line-height: 1.45;
  letter-spacing: 0.02em;
  color: rgba(248, 244, 233, 0.88);
}

.hero-copy {
  align-self: end;
  padding-top: 24px;
}

.eyebrow {
  margin: 0 0 16px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.28em;
  color: #f5bd64;
}

.hero-copy h2 {
  max-width: 800px;
  margin: 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(35px, 3.45vw, 60px);
  font-weight: 400;
  line-height: 1.12;
  letter-spacing: -0.025em;
  text-shadow: 0 4px 22px rgba(0, 0, 0, 0.32);
}

.accent-line {
  width: 76px;
  height: 4px;
  margin: 24px 0 20px;
  background: #e9a43b;
}

.value-line {
  margin: 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(16px, 1.35vw, 22px);
  color: rgba(248, 244, 233, 0.84);
}

.value-line span {
  padding: 0 13px;
  color: #efb55c;
}

.module-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 22px;
  max-width: 1480px;
  padding: 28px clamp(42px, 6vw, 96px) 38px;
  margin: 0 auto;
}

.module-card {
  position: relative;
  display: grid;
  grid-template-columns: 82px 1fr;
  gap: 20px;
  min-height: 225px;
  padding: 30px 30px 28px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 20px;
  outline: none;
  backdrop-filter: blur(16px);
  box-shadow: 0 22px 46px rgba(0, 0, 0, 0.26), inset 0 1px rgba(255, 255, 255, 0.08);
  transition: transform 0.28s ease, border-color 0.28s ease, box-shadow 0.28s ease;
}

.module-card:not(.is-disabled) {
  cursor: pointer;
}

.module-card:not(.is-disabled):hover,
.module-card:not(.is-disabled):focus-visible {
  border-color: rgba(255, 255, 255, 0.5);
  box-shadow: 0 28px 58px rgba(0, 0, 0, 0.34), inset 0 1px rgba(255, 255, 255, 0.16);
  transform: translateY(-7px);
}

.database-card {
  background: linear-gradient(135deg, rgba(71, 103, 52, 0.86), rgba(28, 54, 39, 0.78));
}

.syncom-card {
  background: linear-gradient(135deg, rgba(43, 65, 85, 0.82), rgba(36, 38, 50, 0.8));
}

.api-card {
  background: linear-gradient(135deg, rgba(157, 91, 12, 0.86), rgba(88, 45, 8, 0.8));
}

.module-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 74px;
  height: 74px;
  margin-top: 18px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 18px;
  color: #fff;
  background: rgba(255, 255, 255, 0.09);
}

.module-icon .el-icon {
  font-size: 42px;
}

.module-number {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.22em;
  color: rgba(255, 255, 255, 0.56);
}

.module-content h3 {
  margin: 10px 0 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(27px, 2vw, 37px);
  font-weight: 400;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-pill {
  padding: 5px 9px;
  border: 1px solid rgba(255, 255, 255, 0.24);
  border-radius: 999px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.78);
  background: rgba(255, 255, 255, 0.08);
}

.short-line {
  width: 48px;
  height: 2px;
  margin: 12px 0;
  background: rgba(255, 255, 255, 0.82);
}

.module-content p {
  min-height: 42px;
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: rgba(255, 255, 255, 0.74);
}

.feature-list {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 16px;
}

.feature-list span {
  padding: 5px 8px;
  border-radius: 6px;
  font-size: 10px;
  letter-spacing: 0.025em;
  color: rgba(255, 255, 255, 0.72);
  background: rgba(255, 255, 255, 0.08);
}

.card-arrow {
  position: absolute;
  right: 22px;
  bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  padding: 0;
  border: 1px solid rgba(255, 255, 255, 0.34);
  border-radius: 50%;
  color: #fff;
  background: transparent;
  cursor: pointer;
}

.card-arrow.muted {
  opacity: 0.35;
}

.is-disabled {
  opacity: 0.82;
}

.home-footer {
  display: flex;
  justify-content: space-between;
  max-width: 1480px;
  padding: 0 clamp(42px, 6vw, 96px) 26px;
  margin: 0 auto;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgba(255, 255, 255, 0.5);
}

.quick-access {
  position: relative;
  z-index: 2;
  max-width: 1480px;
  padding: 8px clamp(42px, 6vw, 96px) 12px;
  margin: 0 auto;
}

.quick-access-title {
  margin: 0 0 18px;
  font-family: Georgia, "Times New Roman", serif;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: rgba(248, 244, 233, 0.74);
}

.quick-access-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.quick-link {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 18px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(14px);
  color: rgba(248, 244, 233, 0.92);
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(15px, 1.1vw, 17px);
  cursor: pointer;
  outline: none;
  transition: transform 0.22s ease, background 0.22s ease, border-color 0.22s ease;
}

.quick-link:hover,
.quick-link:focus-visible {
  transform: translateY(-3px);
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.5);
}

.quick-link .el-icon {
  font-size: 22px;
  color: rgba(255, 255, 255, 0.86);
}

.ambient {
  position: absolute;
  z-index: 1;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(80px);
}

.ambient-one {
  top: -120px;
  left: 30%;
  width: 380px;
  height: 240px;
  background: rgba(42, 132, 174, 0.18);
}

.ambient-two {
  right: 8%;
  bottom: -120px;
  width: 320px;
  height: 260px;
  background: rgba(239, 152, 47, 0.16);
}

@media (max-width: 1100px) {
  .home-page {
    overflow: auto;
  }

  .hero {
    grid-template-columns: 1fr;
    gap: 36px;
  }

  .hero-copy {
    max-width: 800px;
  }

  .module-grid {
    grid-template-columns: 1fr;
  }

  .module-card {
    min-height: 185px;
  }

  .quick-access-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .hero,
  .module-grid,
  .home-footer {
    padding-right: 22px;
    padding-left: 22px;
  }

  .hero {
    padding-top: 38px;
  }

  .brand-line h1 {
    font-size: 68px;
  }

  .leaf-mark {
    top: -29px;
    right: -34px;
    transform: scale(0.82) rotate(5deg);
  }

  .brand-line {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }

  .brand-emblem {
    width: 88px;
    height: 88px;
  }

  .value-line span {
    padding: 0 5px;
  }

  .module-card {
    grid-template-columns: 58px 1fr;
    gap: 14px;
    padding: 24px 20px;
  }

  .module-icon {
    width: 54px;
    height: 54px;
  }

  .module-icon .el-icon {
    font-size: 30px;
  }

  .title-row {
    align-items: flex-start;
    flex-direction: column;
    gap: 6px;
  }

  .home-footer {
    flex-direction: column;
    gap: 6px;
  }
}
</style>
