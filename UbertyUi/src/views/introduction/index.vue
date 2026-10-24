<script>
export default { name: "IntroductionPage" };
</script>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { ArrowLeft, ArrowRight } from "@element-plus/icons-vue";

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
</script>

<template>
  <div class="introduction-page" lang="en">
    <header class="page-header">
      <router-link class="brand" to="/index" aria-label="Uberty home"
        ><img src="/favicon.png" alt="" />Uberty<span
          >Growing toward abundance</span
        ></router-link
      >
    </header>
    <section
      class="intro-hero"
      aria-labelledby="intro-title"
      @mouseenter="hovered = true"
      @mouseleave="hovered = false"
      @focusin="focused = true"
      @focusout="leaveFocus"
    >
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
        <p class="eyebrow">WHAT WE DO</p>
        <h2 id="mission-title">
          Microbial potential.<br />Real needs of the land.
        </h2>
      </div>
      <div class="mission-copy">
        <p>
          Uberty brings together
          <strong>strain data, soil conditions, and community design</strong> to
          help researchers explore synthetic microbial communities for
          saline-alkali soils. We compare environmental suitability, functional
          differences, and metabolic potential to identify promising communities
          for further experiments and agricultural research.
        </p>
        <div class="mission-outlook">
          <h3>Our Mission</h3>
          <p>
            To advance the intelligent design of synthetic microbial communities
            for saline-alkali soils by connecting strain data, environmental
            insights, and accessible research tools. We aim to help researchers
            develop and experimentally validate promising communities, supporting
            soil restoration and sustainable agriculture through open collaboration.
          </p>
        </div>
      </div>
    </section>
    <section class="vision-section" aria-labelledby="vision-title">
      <p class="eyebrow">THE FUTURE WE ENVISION</p>
      <h2 id="vision-title">Our Vision</h2>
      <p class="vision-lead">
        Hope in every field. Joy in every harvest.
      </p>
      <p class="vision-introduction">
        We envision a future where saline-alkali lands nurture healthier soils,
        more resilient crops, and thriving farming communities. By exploring
        the potential of microbial life, we aspire to turn the challenges of
        the land into opportunities for restoration, discovery, and lasting
        agricultural abundance.
      </p>
      <div class="vision-grid">
        <article>
          <h3>Healthier Soils</h3>
          <p>
            We hope to deepen our understanding of how microbial communities
            support soil function under saline and alkaline conditions. Our
            vision is to help advance approaches that restore soil vitality,
            sustain biodiversity, and build a stronger foundation for future
            harvests while respecting the complexity of each ecosystem.
          </p>
        </article>
        <article>
          <h3>More Resilient Crops</h3>
          <p>
            We aspire to connect microbial knowledge with the practical needs
            of crops and their environments. Through intelligent community
            design and careful experimental validation, we aim to support
            research into plant resilience and nutrient use, helping agriculture
            adapt to challenging soils and a changing climate.
          </p>
        </article>
        <article>
          <h3>Thriving Farming Communities</h3>
          <p>
            We believe scientific progress should create shared opportunities.
            By making strain data and design tools more accessible, we hope to
            bring researchers and agricultural practitioners closer together,
            encourage knowledge exchange, and contribute to a future in which
            healthier land supports livelihoods across generations.
          </p>
        </article>
      </div>
      <p class="vision-closing">
        From the smallest forms of life to the fields that sustain us, our
        ambition is to help knowledge grow into lasting possibilities for the land.
      </p>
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
  --muted: #65716a;
  --gold: #947039;
  --content-gutter: clamp(22px, 5vw, 88px);
  min-height: 100vh;
  color: #263f32;
  background: #f8f9f6;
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
  outline: 3px solid #d9b97c;
  outline-offset: 5px;
}
/* The image stays full width; all foreground content shares its gutters. */
.page-header,
.hero-copy,
.mission-section,
.vision-section,
.page-footer {
  width: 100%;
  padding-inline: var(--content-gutter);
  margin-inline: auto;
}
.page-header {
  position: relative;
  z-index: 4;
  height: 88px;
  display: flex;
  align-items: center;
  background: #f8f9f6;
}
.page-header::after {
  content: "";
  position: absolute;
  inset: 0;
  /* Share the header's height; keep the brand above the shaded background. */
  background: linear-gradient(
    180deg,
    #606a63 0%,
    #58635b 18%,
    #455349 38%,
    #2d4034 60%,
    #172e21 82%,
    #091d15 100%
  );
  pointer-events: none;
}
.brand {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 27px;
  font-weight: 750;
  letter-spacing: -0.8px;
  color: #fffdf6;
}
.brand img {
  display: block;
  width: 36px;
  height: 36px;
  background-color: #fff;
  border-radius: 50%;
  object-fit: contain;
  filter: drop-shadow(0 2px 3px #244f3d12);
}
.brand span {
  border-left: 1px solid #ffffff40;
  padding-left: 20px;
  margin-left: 10px;
  font-size: 11px;
  font-weight: 400;
  letter-spacing: 2px;
  color: #e0e6dc;
}
.intro-hero {
  position: relative;
  isolation: isolate;
  display: grid;
  width: 100%;
  min-height: clamp(680px, 82vh, 960px);
  background: #142a20;
  color: #fffdf6;
  box-shadow: 0 2px 5px -2px #142a2012, 0 12px 24px -16px #142a2018;
}
.hero-copy {
  z-index: 2;
  min-width: 0;
  align-self: center;
  padding-block: 80px 174px;
  pointer-events: none;
}
.eyebrow {
  margin: 0 0 24px;
  color: var(--gold);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.5px;
  line-height: 1.7;
}
.hero-copy .eyebrow {
  display: flex;
  gap: 14px;
  align-items: center;
  color: #e5cca0;
}
.eyebrow > span {
  width: 36px;
  height: 1px;
  background: currentColor;
}
h1 {
  margin: 0;
  max-width: 780px;
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(42px, 4.6vw, 72px);
  font-weight: 400;
  line-height: 1.16;
  letter-spacing: -1.5px;
}
h1 span {
  color: #e5cca0;
}
.hero-description {
  max-width: 530px;
  margin: 28px 0 34px;
  font-size: 16px;
  line-height: 1.9;
  color: #f0f1e9;
}
.hero-note {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 34px;
  color: #e0e6dc;
  font-size: 11px;
  letter-spacing: 1.5px;
  line-height: 1.7;
}
.hero-note > span {
  flex-shrink: 0;
  width: 32px;
  height: 1px;
  background: #d1d8c8;
}
.harvest-gallery {
  position: absolute;
  inset: 0;
  min-width: 0;
}
.photo-stage {
  position: absolute;
  inset: 0;
  overflow: hidden;
}
.photo-slide {
  position: absolute;
  inset: 0;
  opacity: 0;
  visibility: hidden;
  transition: opacity 0.8s ease, visibility 0.8s;
}
.photo-slide.active {
  opacity: 1;
  visibility: visible;
}
.photo-slide img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
}
.photo-stage::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(
      90deg,
      #091d15ed 0%,
      #0b2118bd 35%,
      #0d241a45 75%,
      #0d241a26 100%
    ),
    linear-gradient(0deg, #091c15eb, transparent 40%);
  pointer-events: none;
}
.photo-caption {
  position: absolute;
  z-index: 1;
  right: var(--content-gutter);
  bottom: 130px;
  max-width: 300px;
  text-align: right;
  color: #fffdf5;
}
.photo-caption > span {
  font-size: 10px;
  letter-spacing: 2px;
  color: #e5cca0;
}
.photo-caption p {
  margin: 12px 0 0;
  font-family: Georgia, "Times New Roman", serif;
  font-size: 21px;
  line-height: 1.5;
}
.gallery-controls {
  position: absolute;
  z-index: 3;
  bottom: 26px;
  inset-inline: var(--content-gutter);
  min-height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-top: 20px;
  border-top: 1px solid #ffffff40;
}
.photo-count {
  font-size: 12px;
  white-space: nowrap;
  color: #d1d9cf;
  font-variant-numeric: tabular-nums;
}
.photo-count strong {
  font-size: 23px;
  color: #fffdf5;
  margin-right: 8px;
  font-weight: 400;
}
.gallery-dots,
.gallery-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
}
.gallery-dots button {
  display: grid;
  place-items: center;
  width: 30px;
  height: 44px;
  padding: 0;
  background: none;
  border: 0;
}
.gallery-dots span {
  width: 100%;
  height: 2px;
  background: #ffffff60;
  transition: background 0.2s;
}
.gallery-dots .selected span {
  background: #e5cca0;
}
.gallery-buttons button {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border: 1px solid #ffffff60;
  border-radius: 12px;
  background: #10281b66;
  color: #fffdf5;
}
.gallery-buttons button:hover {
  background: #ffffff24;
}
.gallery-buttons .pause-button {
  width: 58px;
  border: 0;
  font-size: 11px;
}
.mission-section {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  align-items: center;
  gap: clamp(28px, 4vw, 68px);
  padding-block: 64px;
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
  margin: 0;
  font-size: 14px;
  color: var(--muted);
  line-height: 1.95;
}
.mission-copy strong {
  color: var(--green);
  font-weight: 600;
}
.mission-outlook {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid #244f3d20;
}
.mission-outlook h3 {
  margin: 0 0 14px;
  color: var(--green);
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(22px, 2vw, 28px);
  font-weight: 550;
  line-height: 1.5;
}
.vision-section {
  padding-block: clamp(44px, 5vw, 76px);
  background: linear-gradient(135deg, #edf2e9, #f5f6ef);
  border-bottom: 1px solid #244f3d20;
}
.vision-section .eyebrow {
  margin-bottom: 12px;
}
.vision-lead {
  margin: 20px 0;
  color: var(--green);
  font-family: Georgia, "Times New Roman", serif;
  font-size: clamp(26px, 3vw, 42px);
  line-height: 1.35;
}
.vision-introduction,
.vision-grid p,
.vision-closing {
  color: var(--muted);
  font-size: 15px;
  line-height: 1.95;
}
.vision-introduction {
  max-width: 1000px;
  margin: 0;
}
.vision-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(24px, 4vw, 60px);
  margin-top: 36px;
}
.vision-grid article {
  padding-top: 24px;
  border-top: 1px solid #244f3d30;
}
.vision-grid h3 {
  margin: 0 0 16px;
  color: var(--green);
  font-family: Georgia, "Times New Roman", serif;
  font-size: 23px;
  font-weight: 400;
  line-height: 1.4;
}
.vision-grid p {
  margin: 0;
}
.vision-closing {
  margin: 36px 0 0;
  color: var(--green);
}
.page-footer {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding-block: 30px;
  color: #7e8779;
  font-size: 11px;
  letter-spacing: 0.5px;
}
@media (max-width: 900px) {
  .vision-grid {
    grid-template-columns: 1fr;
  }
  .photo-caption {
    display: none;
  }
  .photo-stage::after {
    background: linear-gradient(90deg, #091d15e6, #0b21188c),
      linear-gradient(0deg, #091c15eb, transparent 45%);
  }
  .mission-section {
    grid-template-columns: 1fr;
    gap: 24px;
    padding-block: 44px;
  }
}
@media (max-width: 600px) {
  .page-header {
    height: 76px;
  }
  .brand span {
    display: none;
  }
  .intro-hero {
    min-height: 740px;
  }
  .hero-copy {
    padding-block: 60px 180px;
  }
  h1 {
    font-size: clamp(36px, 8.5vw, 50px);
    letter-spacing: -0.8px;
  }
  .hero-description {
    font-size: 14px;
    margin: 24px 0 28px;
  }
  .hero-note {
    font-size: 10px;
    letter-spacing: 1px;
  }
  .gallery-controls {
    flex-wrap: wrap;
    gap: 10px;
    bottom: 20px;
  }
  .gallery-dots {
    order: 3;
    width: 100%;
    justify-content: space-between;
  }
  .gallery-dots button {
    width: 28px;
  }
  .page-footer {
    flex-direction: column;
    gap: 8px;
    line-height: 1.7;
  }
}
@media (prefers-reduced-motion: reduce) {
  *,
  *::before,
  *::after {
    transition: none !important;
  }
}
</style>
