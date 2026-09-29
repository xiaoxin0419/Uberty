<script>
export default { name: "IntroductionPage" };
</script>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import {
  ArrowLeft,
  ArrowRight,
  Coin,
  Connection,
  Cpu,
  Sunrise,
} from "@element-plus/icons-vue";

const imageFiles = import.meta.glob("/src/assets/image/image*.jpg", {
  eager: true,
  as: "url",
});
const photos = Object.entries(imageFiles)
  .sort(([a], [b]) => a.localeCompare(b, undefined, { numeric: true }))
  .map(([path, src]) => ({ src, name: path.split("/").pop() }));
const activeIndex = ref(0);
const paused = ref(false);
const hovered = ref(false);
const focused = ref(false);
const reducedMotion = ref(false);
const pageHidden = ref(false);
const playing = computed(
  () =>
    !paused.value &&
    !hovered.value &&
    !focused.value &&
    !reducedMotion.value &&
    !pageHidden.value
);
let timer;
let motionQuery;
const updateMotion = () => {
  reducedMotion.value = motionQuery.matches;
};
const updateVisibility = () => {
  pageHidden.value = document.hidden;
};
const showPhoto = (index) => {
  activeIndex.value = (index + photos.length) % photos.length;
};
const leaveFocus = (event) => {
  if (!event.currentTarget.contains(event.relatedTarget)) focused.value = false;
};
onMounted(() => {
  motionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
  updateMotion();
  updateVisibility();
  motionQuery.addEventListener("change", updateMotion);
  document.addEventListener("visibilitychange", updateVisibility);
  timer = window.setInterval(() => {
    if (playing.value && photos.length > 1) showPhoto(activeIndex.value + 1);
  }, 5000);
});
onBeforeUnmount(() => {
  window.clearInterval(timer);
  motionQuery?.removeEventListener("change", updateMotion);
  document.removeEventListener("visibilitychange", updateVisibility);
});
const features = [
  {
    number: "01",
    icon: Coin,
    title: "Start with strain data",
    english: "Strain Data Center",
    description:
      "Explore strain records, taxonomy, and environmental metadata. Search and filter the data to find a starting point for microbiome research.",
    to: "/strains",
    link: "Explore strain data",
  },
  {
    number: "02",
    icon: Cpu,
    title: "Design with evidence",
    english: "SynCom Designer",
    description:
      "Use location, crop, soil pH, and salinity to explore candidate synthetic microbial communities and compare strain combinations and compatibility.",
    to: "/syncom",
    link: "Design a community",
  },
  {
    number: "03",
    icon: Connection,
    title: "Connect data to research",
    english: "API Services",
    description:
      "Connect strain data to research tools through API services, bringing data access and application integration into your research workflow.",
    to: "/restapi",
    link: "Explore API services",
  },
];
</script>

<template>
  <div class="introduction-page" lang="en">
    <header class="page-header">
      <router-link class="brand" to="/index" aria-label="Uberty home"
        ><img src="/favicon.png" alt="" />Uberty<span
          >Growing toward abundance</span
        ></router-link
      >
      <router-link class="back-link" to="/index"
        ><el-icon><ArrowLeft /></el-icon> Back to home</router-link
      >
    </header>
    <section class="intro-hero" aria-labelledby="intro-title">
      <div class="hero-copy">
        <p class="eyebrow"><span></span> ABOUT UBERTY</p>
        <h1 id="intro-title">
          Every effort.<br />A step toward <span>abundance.</span>
        </h1>
        <p class="hero-description">
          Discover the potential of the land through its smallest forms of life.
          We connect soil, crops, and people through microbial science, working
          toward a future of flourishing fields.
        </p>
        <div class="hero-actions">
          <router-link class="primary-link" to="/syncom"
            >Explore SynCom <el-icon><ArrowRight /></el-icon
          ></router-link>
          <a class="text-link" href="#our-mission"
            >Our mission <span aria-hidden="true">↗</span></a
          >
        </div>
        <div class="hero-note">
          <span></span>Rooted in science. Inspired by the land.
        </div>
      </div>
      <section
        v-if="photos.length"
        class="harvest-gallery"
        aria-label="Harvest gallery"
        aria-roledescription="carousel"
        tabindex="0"
        @mouseenter="hovered = true"
        @mouseleave="hovered = false"
        @focusin="focused = true"
        @focusout="leaveFocus"
        @keydown.left.prevent="showPhoto(activeIndex - 1)"
        @keydown.right.prevent="showPhoto(activeIndex + 1)"
      >
        <div class="photo-stage">
          <div
            v-for="(photo, index) in photos"
            :key="photo.name"
            class="photo-slide"
            :class="{ active: activeIndex === index }"
            :aria-hidden="activeIndex !== index"
            role="group"
            aria-roledescription="slide"
            :aria-label="`${index + 1} / ${photos.length}`"
          >
            <img
              :src="photo.src"
              :alt="`Harvest photograph ${index + 1}`"
              :loading="index === 0 ? 'eager' : 'lazy'"
            />
          </div>
          <span class="photo-label">HARVEST STORIES</span>
          <div class="photo-caption">
            <span>THE FUTURE WE ENVISION</span>
            <p>The joy of harvest. The reason we grow.</p>
          </div>
        </div>
        <div class="gallery-controls">
          <span class="photo-count" :aria-live="playing ? 'off' : 'polite'"
            ><strong>{{ String(activeIndex + 1).padStart(2, "0") }}</strong> /
            {{ String(photos.length).padStart(2, "0") }}</span
          >
          <div class="gallery-dots" aria-label="Choose a photograph">
            <button
              v-for="(photo, index) in photos"
              :key="photo.name"
              type="button"
              :class="{ selected: activeIndex === index }"
              :aria-label="`View photograph ${index + 1}`"
              :aria-current="activeIndex === index ? 'true' : undefined"
              @click="showPhoto(index)"
            >
              <span></span>
            </button>
          </div>
          <div class="gallery-buttons">
            <button
              v-if="!reducedMotion"
              class="pause-button"
              type="button"
              :aria-label="
                paused
                  ? 'Start automatic slideshow'
                  : 'Pause automatic slideshow'
              "
              @click="paused = !paused"
            >
              {{ paused ? "Play" : "Pause" }}
            </button>
            <button
              type="button"
              aria-label="Previous photograph"
              @click="showPhoto(activeIndex - 1)"
            >
              <el-icon><ArrowLeft /></el-icon>
            </button>
            <button
              type="button"
              aria-label="Next photograph"
              @click="showPhoto(activeIndex + 1)"
            >
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
        </div>
      </section>
    </section>
    <section
      id="our-mission"
      class="mission-section"
      aria-labelledby="mission-title"
    >
      <div>
        <p class="eyebrow">SMALL MICROBES, BIG POSSIBILITIES</p>
        <h2 id="mission-title">
          Microbial potential.<br />Real needs of the land.
        </h2>
      </div>
      <div class="mission-copy">
        <p>
          Uberty is a
          <strong
            >Synthetic Microbiome Intelligent Recommendation Platform</strong
          >. We bring together strain data, environmental information, and
          community design to help researchers explore microbial combinations
          for different crops and soil conditions.
        </p>
        <p>
          From data discovery and candidate recommendations to comparison and
          subsequent experiments, we aim to support informed agricultural
          microbiome research and bring scientific exploration closer to the
          field.
        </p>
        <router-link to="/statistics"
          >View statistics <el-icon><ArrowRight /></el-icon
        ></router-link>
      </div>
    </section>
    <section class="features-section" aria-labelledby="features-title">
      <div class="section-heading">
        <div>
          <p class="eyebrow">WHAT WE DO</p>
          <h2 id="features-title">Small organisms. New possibilities.</h2>
        </div>
        <span>Let data lead to discovery</span>
      </div>
      <div class="feature-grid">
        <article
          v-for="feature in features"
          :key="feature.number"
          class="feature-card"
        >
          <div class="feature-top">
            <el-icon><component :is="feature.icon" /></el-icon
            ><span>{{ feature.number }}</span>
          </div>
          <p class="feature-english">{{ feature.english }}</p>
          <h3>{{ feature.title }}</h3>
          <p class="feature-description">{{ feature.description }}</p>
          <router-link :to="feature.to"
            >{{ feature.link }} <el-icon><ArrowRight /></el-icon
          ></router-link>
        </article>
      </div>
    </section>
    <section class="vision-section" aria-labelledby="vision-title">
      <div class="vision-intro">
        <p class="eyebrow">OUR VISION</p>
        <el-icon class="sun-icon"><Sunrise /></el-icon>
        <h2 id="vision-title">
          Hope in every field.<br />Joy in every harvest.
        </h2>
        <p>
          The promise of a harvest is why we began and what keeps us exploring.
          Through steady scientific progress, we envision healthy soils,
          thriving crops, and the smiles of farmers becoming part of everyday
          life.
        </p>
      </div>
      <div class="vision-values">
        <div>
          <span>01 / SOIL</span>
          <h3>Living soils</h3>
          <p>
            Explore the relationship between beneficial microbes and soil
            ecosystems, with the long-term vitality of the land in mind.
          </p>
        </div>
        <div>
          <span>02 / AGRICULTURE</span>
          <h3>Sustainable growth</h3>
          <p>
            Seek new research paths for crop health and efficient resource use,
            contributing to more sustainable agriculture.
          </p>
        </div>
        <div>
          <span>03 / PEOPLE</span>
          <h3>Hope for every grower</h3>
          <p>
            Let the aspirations of farmers guide our work, so that the value of
            research can one day be felt in their fields.
          </p>
        </div>
      </div>
    </section>
    <footer class="page-footer">
      <span>Uberty · Small life. Abundant possibilities.</span
      ><span>Microbial intelligence. A flourishing future.</span>
    </footer>
  </div>
</template>

<style scoped>
.introduction-page {
  --green: #244f3d;
  --muted: #697568;
  --gold: #aa762c;
  box-sizing: border-box;
  min-height: 100vh;
  padding: 0 clamp(22px, 5vw, 88px);
  color: #263f32;
  background: radial-gradient(ellipse at 8% 18%, #edeedc 0, transparent 38%),
    #faf9f3;
  font-family: "Helvetica Neue", "PingFang SC", "Microsoft YaHei", sans-serif;
}
.introduction-page *,
.introduction-page *::before,
.introduction-page *::after {
  box-sizing: border-box;
}
a {
  color: inherit;
  text-decoration: none;
}
button {
  font: inherit;
  cursor: pointer;
}
a:focus-visible,
button:focus-visible,
.harvest-gallery:focus-visible {
  outline: 3px solid #aa762c;
  outline-offset: 5px;
}
.page-header,
.intro-hero,
.mission-section,
.features-section,
.vision-section,
.page-footer {
  max-width: 1320px;
  margin: 0 auto;
}
.page-header {
  height: 96px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #244f3d18;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 27px;
  font-weight: 750;
  letter-spacing: -0.8px;
}
.brand img {
  width: 36px;
  height: 36px;
  object-fit: contain;
}
.brand span {
  border-left: 1px solid #244f3d35;
  padding-left: 15px;
  margin-left: 6px;
  font-size: 12px;
  font-weight: 400;
  letter-spacing: 2px;
  color: var(--muted);
}
.back-link {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  font-size: 13px;
  color: var(--muted);
}
.intro-hero {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: clamp(28px, 4vw, 68px);
  align-items: center;
  padding: 66px 0 62px;
}
.eyebrow {
  margin: 0 0 22px;
  color: var(--gold);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2px;
  line-height: 1.7;
}
.hero-copy .eyebrow {
  display: flex;
  gap: 10px;
  align-items: center;
}
.eyebrow > span {
  width: 7px;
  height: 7px;
  background: var(--gold);
  border-radius: 50%;
}
h1 {
  margin: 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(34px, 3.5vw, 54px);
  font-weight: 600;
  line-height: 1.5;
  letter-spacing: -1px;
}
h1 span {
  color: var(--gold);
}
.hero-description {
  margin: 24px 0 30px;
  font-size: 15px;
  line-height: 2;
  color: var(--muted);
}
.hero-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 22px;
  font-size: 13px;
}
.primary-link {
  display: inline-flex;
  align-items: center;
  gap: 22px;
  background: var(--green);
  color: #fffdf5;
  padding: 16px 22px;
  border-radius: 6px;
  transition: background 0.2s;
}
.primary-link:hover {
  background: #356b51;
}
.text-link {
  display: inline-flex;
  gap: 10px;
  align-items: center;
}
.hero-note {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 42px;
  color: #78816f;
  font-size: 11px;
  letter-spacing: 2px;
}
.hero-note > span {
  width: 32px;
  height: 1px;
  background: #b1b79e;
}
.harvest-gallery {
  min-width: 0;
  padding: 9px 9px 0;
  background: #fffef9;
  border: 1px solid #e9e7dc;
  border-radius: 14px;
  box-shadow: 0 20px 50px #31452c0e;
  transform: rotate(1deg);
}
.photo-stage {
  position: relative;
  height: clamp(320px, 32vw, 440px);
  overflow: hidden;
  border-radius: 8px;
  background: #e1e4d6;
}
.photo-slide {
  position: absolute;
  inset: 0;
  opacity: 0;
  visibility: hidden;
  transition: opacity 0.65s ease, visibility 0.65s;
}
.photo-slide.active {
  opacity: 1;
  visibility: visible;
}
.photo-slide img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.photo-stage::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(
    180deg,
    #13271925,
    transparent 30%,
    transparent 52%,
    #102818b5
  );
  pointer-events: none;
}
.photo-label {
  position: absolute;
  z-index: 1;
  top: 20px;
  left: 20px;
  padding: 8px 11px;
  border: 1px solid #ffffff60;
  border-radius: 3px;
  background: #1833263b;
  color: white;
  font-size: 9px;
  letter-spacing: 1.5px;
}
.photo-caption {
  position: absolute;
  z-index: 1;
  bottom: 25px;
  left: 26px;
  right: 20px;
  color: #fffdf5;
}
.photo-caption > span {
  font-size: 11px;
  letter-spacing: 2px;
  opacity: 0.85;
}
.photo-caption p {
  margin: 10px 0 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(18px, 1.65vw, 25px);
}
.gallery-controls {
  min-height: 66px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 10px;
}
.photo-count {
  font-size: 11px;
  white-space: nowrap;
  color: #829080;
  font-variant-numeric: tabular-nums;
}
.photo-count strong {
  font-size: 19px;
  color: var(--green);
  margin-right: 5px;
}
.gallery-dots,
.gallery-buttons {
  display: flex;
  align-items: center;
  gap: 4px;
}
.gallery-dots button {
  display: grid;
  place-items: center;
  width: 20px;
  height: 32px;
  padding: 0;
  background: none;
  border: 0;
}
.gallery-dots span {
  width: 5px;
  height: 5px;
  border-radius: 5px;
  background: #c9cfbf;
  transition: width 0.2s, background 0.2s;
}
.gallery-dots .selected span {
  width: 18px;
  background: var(--green);
}
.gallery-buttons button {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 1px solid #e2e6dc;
  border-radius: 50%;
  background: transparent;
  color: var(--green);
}
.gallery-buttons button:hover {
  background: #edf0e7;
}
.gallery-buttons .pause-button {
  width: 48px;
  border: 0;
  border-radius: 4px;
  font-size: 11px;
}
.mission-section {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: clamp(28px, 4vw, 68px);
  padding: 48px 0;
  border-top: 1px solid #244f3d20;
  border-bottom: 1px solid #244f3d20;
  scroll-margin-top: 30px;
}
h2 {
  margin: 0;
  font-size: clamp(23px, 2.3vw, 32px);
  font-weight: 550;
  line-height: 1.6;
}
.mission-section .eyebrow {
  margin-bottom: 12px;
}
.mission-copy p {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--muted);
  line-height: 1.95;
}
.mission-copy strong {
  color: var(--green);
  font-weight: 600;
}
.mission-copy a,
.feature-card a {
  display: inline-flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  font-weight: 600;
}
.mission-copy a {
  margin-top: 8px;
}
.features-section {
  padding: 60px 0;
}
.section-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 28px;
}
.section-heading .eyebrow {
  margin-bottom: 12px;
}
.section-heading > span {
  color: var(--muted);
  font-size: 12px;
  padding-bottom: 10px;
}
.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.feature-card {
  display: flex;
  flex-direction: column;
  background: #fffef9;
  border: 1px solid #e5e6db;
  border-radius: 10px;
  padding: 28px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 30px #244f3d0a;
}
.feature-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.feature-top .el-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  background: #edf1e7;
  color: #51734c;
  font-size: 23px;
}
.feature-top > span {
  font-family: Georgia, serif;
  font-size: 30px;
  color: #cbd1c1;
}
.feature-english {
  margin: 26px 0 8px;
  color: #83907a;
  font-size: 10px;
  letter-spacing: 1.7px;
  text-transform: uppercase;
}
h3 {
  margin: 0;
  font-size: 20px;
  font-weight: 550;
}
.feature-description {
  color: var(--muted);
  line-height: 1.9;
  font-size: 13px;
  margin: 14px 0 24px;
}
.feature-card a {
  margin-top: auto;
  padding-top: 18px;
  border-top: 1px solid #e9ece1;
  justify-content: space-between;
}
.vision-section {
  position: relative;
  overflow: hidden;
  background: #244b3b;
  color: #f5f3e6;
  padding: 46px 46px 36px;
  border-radius: 14px;
}
.vision-section::before {
  content: "";
  position: absolute;
  width: 440px;
  height: 440px;
  top: -200px;
  right: -100px;
  border: 1px solid #ffffff12;
  border-radius: 50%;
  box-shadow: 0 0 0 55px #ffffff04, 0 0 0 110px #ffffff03;
  pointer-events: none;
}
.vision-intro {
  position: relative;
  padding-right: 120px;
}
.vision-intro .eyebrow {
  color: #dbc48e;
  margin-bottom: 18px;
}
.sun-icon {
  position: absolute;
  right: 0;
  top: 34px;
  color: #d6c492;
  font-size: 88px;
  opacity: 0.8;
}
.vision-intro h2 {
  font-family: Georgia, "Times New Roman", serif;
  letter-spacing: 1px;
}
.vision-intro > p:last-child {
  color: #c6d3c4;
  font-size: 13px;
  line-height: 1.95;
  margin: 20px 0 30px;
  max-width: 760px;
}
.vision-values {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  border-top: 1px solid #ffffff26;
  padding-top: 26px;
  gap: 34px;
}
.vision-values span {
  color: #c5b886;
  font-size: 10px;
  letter-spacing: 2px;
}
.vision-values h3 {
  font-size: 17px;
  margin-top: 12px;
}
.vision-values p {
  color: #c6d3c4;
  font-size: 12px;
  line-height: 1.9;
  margin-bottom: 0;
}
.page-footer {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 30px 0;
  color: #7e8779;
  font-size: 11px;
  letter-spacing: 0.5px;
}
@media (max-width: 1000px) {
  .intro-hero {
    gap: 26px;
  }
  .gallery-controls {
    padding: 0;
  }
  .gallery-dots {
    gap: 0;
  }
  .gallery-dots button {
    width: 17px;
  }
  .hero-actions {
    gap: 16px;
  }
  .feature-card {
    padding: 22px;
  }
  .section-heading > span {
    display: none;
  }
}
@media (max-width: 760px) {
  .page-header {
    height: 76px;
  }
  .brand span {
    display: none;
  }
  .intro-hero {
    grid-template-columns: 1fr;
    padding: 38px 0;
    gap: 32px;
  }
  h1 {
    font-size: clamp(34px, 7vw, 48px);
  }
  .hero-note {
    margin-top: 24px;
  }
  .harvest-gallery {
    transform: none;
  }
  .photo-stage {
    height: auto;
    aspect-ratio: 4 / 3;
  }
  .gallery-dots button {
    width: 20px;
  }
  .mission-section {
    grid-template-columns: 1fr;
    gap: 20px;
    padding: 32px 0;
  }
  .features-section {
    padding: 36px 0;
  }
  .feature-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }
  .feature-card {
    padding: 24px;
  }
  .feature-english {
    margin-top: 18px;
  }
  .vision-section {
    padding: 28px 24px;
  }
  .vision-intro h2 {
    font-size: 23px;
  }
  .vision-intro {
    padding-right: 0;
  }
  .sun-icon {
    display: none;
  }
  .vision-values {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .page-footer {
    flex-direction: column;
    gap: 8px;
    line-height: 1.7;
  }
}
@media (max-width: 380px) {
  .gallery-controls {
    flex-wrap: wrap;
    padding-top: 10px;
  }
  .gallery-dots {
    order: 3;
    width: 100%;
    justify-content: center;
  }
  .gallery-dots button {
    width: 15px;
  }
  .gallery-buttons {
    gap: 2px;
  }
  .gallery-buttons button {
    width: 28px;
  }
  .gallery-buttons .pause-button {
    width: 44px;
  }
  .photo-caption {
    left: 16px;
  }
}
@media (prefers-reduced-motion: reduce) {
  *,
  *::before,
  *::after {
    transition: none !important;
  }
  .feature-card:hover {
    transform: none;
  }
}
</style>
