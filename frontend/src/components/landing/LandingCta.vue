<template>
  <section class="cta">
    <div class="cta-inner">
      <p class="landing-kicker">开始使用</p>
      <h2 class="landing-title">从记录每一笔交易，到理解每一次市场变化</h2>
      <p class="landing-lead">开启你的 CS:GO 饰品智能资产管理体验。</p>
      <div class="cta-actions">
        <button type="button" class="landing-btn landing-btn-primary" @click="goExperience">立即开始</button>
        <a class="landing-btn landing-btn-ghost" href="#agents">了解 AI 决策</a>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLandingEntry } from '@/composables/useLandingEntry'

const { goExperience } = useLandingEntry()
</script>

<style scoped>
.cta {
  display: flex;
  align-items: center;
  min-height: 560px;
  background-color: #070b14;
  background-image:
    linear-gradient(90deg, rgba(7, 11, 20, 0.72), rgba(7, 11, 20, 0.45) 24%, rgba(7, 11, 20, 0.45) 76%, rgba(7, 11, 20, 0.72)),
    url('/images/landing/cta-finale.webp');
  background-position: center;
  background-size: cover;
  background-repeat: no-repeat;
}
.cta-inner {
  width: min(760px, calc(100% - 48px));
  margin: 0 auto;
  padding: 88px 0;
  text-align: center;
}
.cta .landing-title,
.cta .landing-lead {
  margin-right: auto;
  margin-left: auto;
}
.cta-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px;
  margin-top: 28px;
}
@media (max-width: 720px) {
  .cta {
    min-height: 460px;
  }
  .cta-inner {
    width: min(760px, calc(100% - 32px));
    padding: 72px 0;
  }
}
</style>
