<template>
  <div ref="rootRef" class="home-page">
    <LandingNav />
    <main>
      <LandingHero />
      <LandingCapabilities />
      <LandingAgents />
      <LandingMarket
        :loading="loading"
        :failed="failed"
        :overview="overview"
        :trend="trend"
        :trend-mode="trendMode"
        :flow="flow"
        :flow-mode="flowMode"
      />
      <LandingPreview />
      <LandingTrust />
      <LandingCta />
    </main>
    <LandingFooter />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import LandingNav from '@/components/landing/LandingNav.vue'
import LandingHero from '@/components/landing/LandingHero.vue'
import LandingCapabilities from '@/components/landing/LandingCapabilities.vue'
import LandingAgents from '@/components/landing/LandingAgents.vue'
import LandingMarket from '@/components/landing/LandingMarket.vue'
import LandingPreview from '@/components/landing/LandingPreview.vue'
import LandingTrust from '@/components/landing/LandingTrust.vue'
import LandingCta from '@/components/landing/LandingCta.vue'
import LandingFooter from '@/components/landing/LandingFooter.vue'
import { useLandingMarket } from '@/composables/useLandingMarket'
import { useLandingMotion } from '@/composables/useLandingMotion'
import '@/styles/landing.css'

const rootRef = ref<HTMLElement | null>(null)
const { loading, failed, overview, trend, trendMode, flow, flowMode } = useLandingMarket()
useLandingMotion(rootRef)
const previousTitle = document.title
onMounted(() => {
  document.title = 'CS:GO 饰品交易与资产管理'
  document.documentElement.classList.add('landing-root')
})
onBeforeUnmount(() => {
  document.title = previousTitle
  document.documentElement.classList.remove('landing-root')
})
</script>
