<template>
  <section class="three-hero" ref="containerRef">
    <div class="hero-overlay">
      <div class="hero-top">
        <p class="top-line">虚境书案</p>
        <p class="top-line">AI 驱动-无限流-剧本杀</p>
      </div>

      <div class="hero-bottom">
        <nav class="hero-nav">
          <a
            v-for="link in navLinks"
            :key="link.text"
            href="#"
            class="nav-link"
            @mouseenter="onLinkHover($event, true)"
            @mouseleave="onLinkHover($event, false)"
          >
            {{ link.text }}
          </a>
        </nav>

        <div class="hero-cta">
          <p class="cta-text">探索永不重复的叙事世界</p>
          <p class="cta-sub">每一次选择，都是全新的故事</p>
          <el-button type="primary" size="large" class="cta-button" @click="$router.push('/market')">
            开始探索
          </el-button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import * as THREE from 'three'
import gsap from 'gsap'

const containerRef = ref<HTMLElement | null>(null)
let scene: THREE.Scene | null = null
let camera: THREE.PerspectiveCamera | null = null
let renderer: THREE.WebGLRenderer | null = null
let animationId: number | null = null
let mouseX = 0
let mouseY = 0

const navLinks = [
  { text: '长安诡事录', href: '#' },
  { text: '霓虹迷案', href: '#' },
  { text: '雾隐村', href: '#' },
  { text: '血色婚礼', href: '#' },
]

// ============ 创建圆形纹理 ============
const createCircleTexture = () => {
  const canvas = document.createElement('canvas')
  canvas.width = 32
  canvas.height = 32
  const ctx = canvas.getContext('2d')!
  const gradient = ctx.createRadialGradient(16, 16, 0, 16, 16, 16)
  gradient.addColorStop(0, 'rgba(255,255,255,1)')
  gradient.addColorStop(0.3, 'rgba(255,255,255,0.9)')
  gradient.addColorStop(1, 'rgba(255,255,255,0)')
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, 32, 32)
  return new THREE.CanvasTexture(canvas)
}

const initThree = (): (() => void) => {
  const container = containerRef.value
  if (!container) return () => {}

  const width = container.clientWidth
  const height = container.clientHeight
  const texture = createCircleTexture()

  scene = new THREE.Scene()
  scene.background = new THREE.Color(0x08080c)

  camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000)
  camera.position.set(0, 0, 8)

  renderer = new THREE.WebGLRenderer({
    antialias: true,
    alpha: true,
  })
  renderer.setSize(width, height)
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  container.appendChild(renderer.domElement)

  // ============================================================
  // 1. 主粒子 - 暖金色
  // ============================================================
  const mainCount = 1800
  const mainPos = new Float32Array(mainCount * 3)
  const mainPhases = new Float32Array(mainCount)

  for (let i = 0; i < mainCount; i++) {
    const radius = 1.5 + Math.random() * 5
    const theta = Math.random() * Math.PI * 2
    const phi = Math.acos(Math.random() * 2 - 1)

    mainPos[i * 3] = radius * Math.sin(phi) * Math.cos(theta)
    mainPos[i * 3 + 1] = radius * Math.sin(phi) * Math.sin(theta) * 0.5
    mainPos[i * 3 + 2] = radius * Math.cos(phi) * 0.6
    mainPhases[i] = Math.random() * Math.PI * 2
  }

  const mainGeom = new THREE.BufferGeometry()
  mainGeom.setAttribute('position', new THREE.BufferAttribute(mainPos, 3))

  const mainMat = new THREE.PointsMaterial({
    color: 0xd4af37,
    size: 0.08,
    transparent: true,
    opacity: 0.85,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: true,
    map: texture,
  })

  const mainParticles = new THREE.Points(mainGeom, mainMat)
  scene.add(mainParticles)

  // ============================================================
  // 2. 亮金色大粒子
  // ============================================================
  const brightCount = 150
  const brightPos = new Float32Array(brightCount * 3)

  for (let i = 0; i < brightCount; i++) {
    const radius = 2 + Math.random() * 4.5
    const theta = Math.random() * Math.PI * 2
    const phi = Math.acos(Math.random() * 2 - 1)

    brightPos[i * 3] = radius * Math.sin(phi) * Math.cos(theta)
    brightPos[i * 3 + 1] = radius * Math.sin(phi) * Math.sin(theta) * 0.4
    brightPos[i * 3 + 2] = radius * Math.cos(phi) * 0.5
  }

  const brightGeom = new THREE.BufferGeometry()
  brightGeom.setAttribute('position', new THREE.BufferAttribute(brightPos, 3))

  const brightMat = new THREE.PointsMaterial({
    color: 0xf5d742,
    size: 0.16,
    transparent: true,
    opacity: 0.7,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: true,
    map: texture,
  })

  const brightParticles = new THREE.Points(brightGeom, brightMat)
  scene.add(brightParticles)

  // ============================================================
  // 3. 暗红点缀粒子
  // ============================================================
  const accentCount = 500
  const accentPos = new Float32Array(accentCount * 3)

  for (let i = 0; i < accentCount; i++) {
    const radius = 2.5 + Math.random() * 4
    const theta = Math.random() * Math.PI * 2
    const phi = Math.acos(Math.random() * 2 - 1)

    accentPos[i * 3] = radius * Math.sin(phi) * Math.cos(theta)
    accentPos[i * 3 + 1] = radius * Math.sin(phi) * Math.sin(theta) * 0.5
    accentPos[i * 3 + 2] = radius * Math.cos(phi) * 0.5
  }

  const accentGeom = new THREE.BufferGeometry()
  accentGeom.setAttribute('position', new THREE.BufferAttribute(accentPos, 3))

  const accentMat = new THREE.PointsMaterial({
    color: 0xcc2244,
    size: 0.08,
    transparent: true,
    opacity: 0.3,
    blending: THREE.AdditiveBlending,
    sizeAttenuation: true,
    map: texture,
  })

  const accentParticles = new THREE.Points(accentGeom, accentMat)
  scene.add(accentParticles)

  // ============================================================
  // 4. 中心光晕
  // ============================================================
  const glowGeom = new THREE.SphereGeometry(2.2, 48, 48)
  const glowMat = new THREE.MeshBasicMaterial({
    color: 0xd4af37,
    transparent: true,
    opacity: 0.07,
  })
  const glowSphere = new THREE.Mesh(glowGeom, glowMat)
  scene.add(glowSphere)

  const glowGeom2 = new THREE.SphereGeometry(3.5, 32, 32)
  const glowMat2 = new THREE.MeshBasicMaterial({
    color: 0xd4af37,
    transparent: true,
    opacity: 0.025,
  })
  const glowSphere2 = new THREE.Mesh(glowGeom2, glowMat2)
  scene.add(glowSphere2)

  // ============================================================
  // 5. 双环
  // ============================================================
  const ringGeom = new THREE.TorusGeometry(3.5, 0.012, 8, 80)
  const ringMat = new THREE.MeshBasicMaterial({
    color: 0xd4af37,
    transparent: true,
    opacity: 0.1,
  })
  const ring = new THREE.Mesh(ringGeom, ringMat)
  ring.rotation.x = Math.PI * 0.3
  scene.add(ring)

  const ringGeom2 = new THREE.TorusGeometry(4.2, 0.008, 8, 80)
  const ringMat2 = new THREE.MeshBasicMaterial({
    color: 0xcc2244,
    transparent: true,
    opacity: 0.06,
  })
  const ring2 = new THREE.Mesh(ringGeom2, ringMat2)
  ring2.rotation.x = Math.PI * 0.5
  ring2.rotation.z = Math.PI * 0.2
  scene.add(ring2)

  // ============================================================
  // 鼠标交互
  // ============================================================
  const handleMouseMove = (e: MouseEvent) => {
    const rect = container.getBoundingClientRect()
    mouseX = ((e.clientX - rect.left) / rect.width) * 2 - 1
    mouseY = -((e.clientY - rect.top) / rect.height) * 2 + 1
  }
  container.addEventListener('mousemove', handleMouseMove)

  const handleResize = () => {
    const w = container.clientWidth
    const h = container.clientHeight
    if (camera && renderer) {
      camera.aspect = w / h
      camera.updateProjectionMatrix()
      renderer.setSize(w, h)
    }
  }
  window.addEventListener('resize', handleResize)

  // ============================================================
  // 动画循环
  // ============================================================
  const animate = () => {
    animationId = requestAnimationFrame(animate)
    const time = performance.now() * 0.001

    mainParticles.rotation.y = time * 0.035
    mainParticles.rotation.x = Math.sin(time * 0.015) * 0.06

    brightParticles.rotation.y = time * 0.03 + 1.2
    brightParticles.rotation.x = Math.sin(time * 0.02 + 0.5) * 0.05

    accentParticles.rotation.y = time * 0.025 + 0.8
    accentParticles.rotation.x = Math.sin(time * 0.018 + 0.3) * 0.04

    const breathe = 1 + Math.sin(time * 0.4) * 0.05
    glowSphere.scale.setScalar(breathe)
    glowMat.opacity = 0.065 + Math.sin(time * 0.5) * 0.02

    glowSphere2.scale.setScalar(1 + Math.sin(time * 0.3 + 0.5) * 0.04)
    glowMat2.opacity = 0.025 + Math.sin(time * 0.35 + 0.5) * 0.008

    ring.rotation.y = time * 0.06
    ring2.rotation.y = time * 0.05 + 1.5

    mainParticles.rotation.x += (mouseY * 0.15 - mainParticles.rotation.x) * 0.015
    mainParticles.rotation.y += (mouseX * 0.2 - mainParticles.rotation.y) * 0.015

    if (renderer && scene && camera) {
      renderer.render(scene, camera)
    }
  }

  animate()

  return () => {
    window.removeEventListener('resize', handleResize)
    container.removeEventListener('mousemove', handleMouseMove)
    if (animationId) cancelAnimationFrame(animationId)
    if (renderer) renderer.dispose()
  }
}

const onLinkHover = (event: MouseEvent, isEnter: boolean) => {
  const target = event.currentTarget as HTMLElement
  if (!target) return
  if (isEnter) {
    gsap.to(target, {
      scale: 1.05,
      x: 10,
      duration: 0.4,
      ease: 'power3.out',
      color: '#d4af37',
    })
  } else {
    gsap.to(target, {
      scale: 1,
      x: 0,
      duration: 0.4,
      ease: 'power3.out',
      color: 'rgba(255,255,255,0.4)',
    })
  }
}

let cleanupFn: (() => void) | null = null

onMounted(() => {
  cleanupFn = initThree() || null
})

onBeforeUnmount(() => {
  if (cleanupFn) cleanupFn()
})
</script>

<style scoped lang="scss">
.three-hero {
  position: relative;
  width: 100%;
  height: 75vh;
  min-height: 460px;
  max-height: 650px;
  background: #08080c;
  border-radius: 20px;
  overflow: hidden;
  margin-bottom: 32px;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  z-index: 10;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 40px 48px 40px 48px;
  color: #fff;
  pointer-events: none;
}

.hero-top {
  pointer-events: none;

  .top-line {
    font-size: 14px;
    font-weight: 400;
    color: rgba(255, 255, 255, 0.25);
    letter-spacing: 4px;
    text-transform: uppercase;
    margin: 0;
    line-height: 1.8;

    &:first-child {
      font-size: 18px;
      font-weight: 500;
      color: rgba(212, 175, 55, 0.5);
      letter-spacing: 6px;
    }
  }
}

.hero-bottom {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 24px;
  pointer-events: none;
}

.hero-nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  pointer-events: auto;

  .nav-link {
    font-size: clamp(26px, 4.5vw, 48px);
    font-weight: 600;
    color: rgba(255, 255, 255, 0.4);
    text-decoration: none;
    letter-spacing: 3px;
    transition: color 0.3s ease;
    cursor: pointer;
    display: inline-block;
    transform-origin: left center;
    line-height: 1.2;

    &:hover {
      color: #d4af37;
    }
  }
}

.hero-cta {
  text-align: right;
  max-width: 280px;
  pointer-events: auto;

  .cta-text {
    font-size: 16px;
    font-weight: 400;
    color: rgba(255, 255, 255, 0.6);
    margin-bottom: 2px;
    letter-spacing: 1px;
  }

  .cta-sub {
    font-size: 13px;
    color: rgba(255, 255, 255, 0.25);
    margin-bottom: 16px;
    letter-spacing: 1px;
  }

  .cta-button {
    background: #d4af37 !important;
    border: none !important;
    color: #08080c !important;
    font-weight: 600;
    padding: 14px 44px !important;
    border-radius: 8px !important;
    letter-spacing: 2px;
    box-shadow: 0 4px 30px rgba(212, 175, 55, 0.2);
    transition: all 0.3s ease;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 8px 50px rgba(212, 175, 55, 0.35);
      background: #e4c047 !important;
    }
  }
}

@media (max-width: 768px) {
  .three-hero {
    height: 70vh;
    min-height: 400px;
    border-radius: 12px;
  }

  .hero-overlay {
    padding: 24px 20px;
  }

  .hero-bottom {
    flex-direction: column;
    align-items: flex-start;
  }

  .hero-cta {
    text-align: left;
    max-width: 100%;
    width: 100%;
  }

  .hero-top .top-line:first-child {
    font-size: 15px;
  }
}
</style>