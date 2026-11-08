<template>
  <section id="top" class="hero">
    <div class="landing-wrap hero-inner">
      <div class="hero-copy">
        <p class="landing-kicker" data-hero-in>CS:GO 饰品智能分析</p>
        <h1 data-hero-in>让每一件饰品，<span>都拥有智能决策的价值</span></h1>
        <p class="hero-lead" data-hero-in>
          不止于记录资产。平台把行情、交易记录和持仓放在一起；多智能体协同分析正在规划，用来帮助理解趋势、评估风险、管理每一份饰品资产。
        </p>
        <div class="hero-actions" data-hero-in>
          <button type="button" class="landing-btn landing-btn-primary" @click="goExperience">立即体验</button>
          <a class="landing-btn landing-btn-ghost" href="#agents">探索 AI 决策</a>
        </div>
        <ul class="hero-tags" data-hero-in>
          <li>AI 多智能体协同分析 · 规划中</li>
          <li>多平台行情数据</li>
          <li>资产与风险可视化</li>
        </ul>
      </div>
      <div class="hero-visual" data-hero-visual>
        <img
          v-if="!swarmFailed"
          src="/images/landing/hero-swarm.webp"
          width="1086"
          height="1448"
          alt="中央 AI 核心连接四个节点，前方放置步枪、弯刀和手套"
          fetchpriority="high"
          @error="swarmFailed = true"
        >
        <div v-else class="hero-fallback" role="img" aria-label="AI 核心示意">
          <span></span>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useLandingEntry } from '@/composables/useLandingEntry'

const swarmFailed = ref(false)
const { goExperience } = useLandingEntry()
</script>

<style scoped>
.hero {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 100vh;
  padding: 120px 0 72px;
  overflow: hidden;
  background-color: #070b14;
  background-image:
    linear-gradient(90deg, rgba(7, 11, 20, 0.72) 0%, rgba(7, 11, 20, 0.28) 42%, rgba(7, 11, 20, 0.08) 100%),
    url('/images/landing/hero-ambience.webp');
  background-position: left center, right center;
  background-size: cover;
  background-repeat: no-repeat;
}
.hero::after {
  content: "";
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 0;
  height: 72px;
  background: linear-gradient(transparent, #070b14);
  pointer-events: none;
}
.hero-inner {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(280px, 0.95fr);
  gap: 12px 20px;
  align-items: center;
}
.hero h1 {
  max-width: 11em;
  font-size: clamp(40px, 4.6vw, 64px);
  font-weight: 600;
  line-height: 1.16;
  letter-spacing: -0.03em;
}
.hero h1 span {
  display: block;
}
.hero-lead {
  max-width: 38em;
  margin-top: 22px;
  color: var(--body);
  font-size: 18px;
  line-height: 1.75;
}
.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 32px;
}
.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 22px;
  margin: 28px 0 0;
  padding: 0;
  list-style: none;
  color: var(--muted);
  font-size: 15px;
}
.hero-tags li::before {
  content: "";
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-right: 8px;
  background: var(--ice);
  vertical-align: 1px;
}
.hero-visual img {
  width: 100%;
  max-height: min(760px, 82vh);
  object-fit: contain;
  object-position: center;
  -webkit-mask-image: radial-gradient(ellipse at 50% 48%, #000 68%, transparent 84%);
  mask-image: radial-gradient(ellipse at 50% 48%, #000 68%, transparent 84%);
}
.hero-fallback {
  display: grid;
  place-items: center;
  width: min(420px, 100%);
  aspect-ratio: 1;
  margin: 0 auto;
  border: 1px solid var(--line);
  border-radius: 50%;
}
.hero-fallback span {
  width: 42%;
  aspect-ratio: 1;
  border: 1px solid rgba(142, 201, 245, 0.7);
  border-radius: 50%;
}
@media (max-width: 900px) {
  .hero {
    display: block;
    min-height: auto;
    padding: 104px 0 28px;
  }
  .hero-inner {
    grid-template-columns: 1fr;
  }
  .hero-visual {
    margin-top: 8px;
  }
  .hero-visual img {
    max-height: 520px;
  }
}
</style>
