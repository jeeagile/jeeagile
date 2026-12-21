<template>
  <div class="particles-js">
    <canvas ref="canvas" class="particles-canvas"></canvas>
  </div>
</template>

<script>
  /**
   * 登录页粒子背景
   */
  export default {
    name: 'Particles',
    props: {
      color: { type: String, default: '#dedede' },
      linesColor: { type: String, default: '#dedede' },
      particleSize: { type: Number, default: 4 },
      particleOpacity: { type: Number, default: 0.7 },
      particlesNumber: { type: Number, default: 80 },
      shapeType: { type: String, default: 'circle' },
      linesWidth: { type: Number, default: 1 },
      lineLinked: { type: Boolean, default: true },
      lineOpacity: { type: Number, default: 0.4 },
      linesDistance: { type: Number, default: 150 },
      moveSpeed: { type: Number, default: 3 },
      hoverEffect: { type: Boolean, default: true },
      hoverMode: { type: String, default: 'grab' },
      clickEffect: { type: Boolean, default: true },
      clickMode: { type: String, default: 'push' }
    },
    data() {
      return {
        particles: [],
        mouse: { x: null, y: null, radius: 120 }
      }
    },
    mounted() {
      this.$nextTick(() => {
        this.initCanvas()
        this.$_loop = requestAnimationFrame(this.draw)
      })
      window.addEventListener('resize', this.resize)
      // 画布位于内容之下（z-index: -1），因此鼠标事件统一监听 document
      document.addEventListener('mousemove', this.onMouseMove)
      document.addEventListener('mouseleave', this.onMouseOut)
      document.addEventListener('click', this.onClick)
    },
    beforeUnmount() {
      cancelAnimationFrame(this.$_loop)
      window.removeEventListener('resize', this.resize)
      document.removeEventListener('mousemove', this.onMouseMove)
      document.removeEventListener('mouseleave', this.onMouseOut)
      document.removeEventListener('click', this.onClick)
    },
    methods: {
      initCanvas() {
        this.canvas = this.$refs.canvas
        if (!this.canvas) return
        this.ctx = this.canvas.getContext('2d')
        this.resize()
        this.buildParticles(this.particlesNumber)
      },
      resize() {
        if (!this.canvas) return
        this.width = window.innerWidth
        this.height = window.innerHeight
        this.canvas.width = this.width
        this.canvas.height = this.height
      },
      buildParticles(count) {
        for (let i = 0; i < count; i++) {
          this.particles.push(this.createParticle())
        }
      },
      createParticle() {
        const speed = this.moveSpeed / 3
        return {
          x: Math.random() * this.width,
          y: Math.random() * this.height,
          vx: (Math.random() - 0.5) * speed,
          vy: (Math.random() - 0.5) * speed,
          size: this.particleSize * (0.5 + Math.random() * 0.5)
        }
      },
      draw() {
        if (!this.ctx) return
        this.ctx.clearRect(0, 0, this.width, this.height)
        const list = this.particles
        for (let i = 0; i < list.length; i++) {
          const p = list[i]
          // 鼠标吸附
          if (this.hoverEffect && this.hoverMode === 'grab' && this.mouse.x !== null) {
            const dx = this.mouse.x - p.x
            const dy = this.mouse.y - p.y
            const dist = Math.sqrt(dx * dx + dy * dy)
            if (dist < this.mouse.radius) {
              p.x += dx * 0.02
              p.y += dy * 0.02
            }
          }
          p.x += p.vx
          p.y += p.vy
          if (p.x < 0 || p.x > this.width) p.vx = -p.vx
          if (p.y < 0 || p.y > this.height) p.vy = -p.vy
          this.ctx.beginPath()
          this.ctx.fillStyle = this.color
          this.ctx.globalAlpha = this.particleOpacity
          this.ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2, false)
          this.ctx.fill()
          this.ctx.closePath()
          // 连线
          if (!this.lineLinked) continue
          for (let j = i + 1; j < list.length; j++) {
            const other = list[j]
            const distance = Math.sqrt((p.x - other.x) ** 2 + (p.y - other.y) ** 2)
            if (distance < this.linesDistance) {
              this.ctx.beginPath()
              this.ctx.strokeStyle = this.linesColor
              this.ctx.globalAlpha = this.lineOpacity * (1 - distance / this.linesDistance)
              this.ctx.lineWidth = this.linesWidth
              this.ctx.moveTo(p.x, p.y)
              this.ctx.lineTo(other.x, other.y)
              this.ctx.stroke()
              this.ctx.closePath()
            }
          }
        }
        this.ctx.globalAlpha = 1
        this.$_loop = requestAnimationFrame(this.draw)
      },
      onMouseMove(e) {
        this.mouse.x = e.clientX
        this.mouse.y = e.clientY
      },
      onMouseOut() {
        this.mouse.x = null
        this.mouse.y = null
      },
      onClick(e) {
        if (!this.clickEffect || this.clickMode !== 'push') return
        const x = e.clientX
        const y = e.clientY
        for (let i = 0; i < 4; i++) {
          const p = this.createParticle()
          p.x = x
          p.y = y
          this.particles.push(p)
        }
        // 数量过多时回收最早生成的粒子
        while (this.particles.length > this.particlesNumber + 40) {
          this.particles.shift()
        }
      }
    }
  }
</script>

<style lang="scss" scoped>
  .particles-js {
    position: fixed;
    top: 0;
    left: 0;
    z-index: -1;
    width: 100%;
    height: 100%;
    overflow: hidden;
    pointer-events: none;

    .particles-canvas {
      display: block;
      width: 100%;
      height: 100%;
    }
  }
</style>
