import { onBeforeUnmount, onMounted, type Ref } from 'vue'
import gsap from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'

gsap.registerPlugin(ScrollTrigger)

/** 宣传页滚动出现与首屏轻微位移。减少动效或窄屏时不做视差。 */
export function useLandingMotion(rootRef: Ref<HTMLElement | null>) {
  let ctx: gsap.Context | null = null
  onMounted(() => {
    const root = rootRef.value
    if (!root) return
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (reduce) return
    const narrow = window.matchMedia('(max-width: 759px)').matches
    ctx = gsap.context(() => {
      gsap.from('[data-hero-in]', {
        y: narrow ? 10 : 20,
        opacity: 0,
        duration: 0.75,
        stagger: 0.08,
        ease: 'power3.out'
      })
      if (!narrow) {
        gsap.to('[data-hero-visual]', {
          y: 36,
          ease: 'none',
          scrollTrigger: {
            trigger: '#top',
            start: 'top top',
            end: 'bottom top',
            scrub: 0.6
          }
        })
      }
      gsap.utils.toArray<HTMLElement>('[data-reveal]').forEach((node) => {
        gsap.from(node, {
          y: narrow ? 8 : 20,
          opacity: 0,
          duration: 0.7,
          ease: 'power3.out',
          immediateRender: false,
          scrollTrigger: {
            trigger: node,
            start: 'top 90%',
            toggleActions: 'play none none none'
          }
        })
      })
    }, root)
  })
  onBeforeUnmount(() => {
    ctx?.revert()
  })
}
