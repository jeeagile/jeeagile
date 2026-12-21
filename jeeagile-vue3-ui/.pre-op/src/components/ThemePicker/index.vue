<template>
  <el-color-picker
    v-model="theme"
    :predefine="['#409EFF', '#1890ff', '#304156', '#212121', '#11a983', '#13c2c2', '#6959CD', '#f5222d']"
    class="theme-picker"
    popper-class="theme-picker-dropdown"
  />
</template>

<script>
  const ORIGINAL_THEME = '#409EFF' // default color

  export default {
    data() {
      return {
        theme: ''
      }
    },
    computed: {
      defaultTheme() {
        return this.$store.state.settings.theme
      }
    },
    watch: {
      defaultTheme: {
        handler: function (val) {
          this.theme = val
          this.setTheme(val)
        },
        immediate: true
      },
      theme(val) {
        if (typeof val !== 'string') return
        this.setTheme(val)
        this.$emit('change', val)
      }
    },

    methods: {
      setTheme(color) {
        if (!/^#[0-9a-fA-F]{6}$/.test(color)) return
        const root = document.documentElement
        root.style.setProperty('--el-color-primary', color)
        ;[3, 5, 7, 8, 9].forEach((level) => {
          root.style.setProperty(`--el-color-primary-light-${level}`, this.mix(color, '#ffffff', level / 10))
        })
        root.style.setProperty('--el-color-primary-dark-2', this.mix(color, '#000000', 0.2))
        // 旧主题色（默认主色）在业务样式中的硬编码引用一并替换
        document.querySelectorAll('style').forEach((style) => {
          const text = style.innerHTML
          if (text && text.toUpperCase().includes(ORIGINAL_THEME.toUpperCase()) && !/el-color-primary/.test(text)) {
            style.innerHTML = this.updateStyle(text, ORIGINAL_THEME, color)
          }
        })
      },

      updateStyle(style, oldColor, newColor) {
        const oldCluster = this.getThemeCluster(oldColor.replace('#', ''))
        const newCluster = this.getThemeCluster(newColor.replace('#', ''))
        let newStyle = style
        oldCluster.forEach((colorItem, index) => {
          newStyle = newStyle.replace(new RegExp(colorItem, 'ig'), newCluster[index])
        })
        return newStyle
      },

      /** two 占比 ratio 的颜色混合 */
      mix(one, two, ratio) {
        const a = this.toRgb(one)
        const b = this.toRgb(two)
        const rgb = a.map((value, index) => Math.round(value * (1 - ratio) + b[index] * ratio))
        return `#${rgb.map((value) => value.toString(16).padStart(2, '0')).join('')}`
      },

      toRgb(color) {
        const hex = color.replace('#', '')
        return [0, 2, 4].map((index) => parseInt(hex.slice(index, index + 2), 16))
      },

      getThemeCluster(theme) {
        const tintColor = (color, tint) => {
          let red = parseInt(color.slice(0, 2), 16)
          let green = parseInt(color.slice(2, 4), 16)
          let blue = parseInt(color.slice(4, 6), 16)

          if (tint === 0) { // when primary color is in its rgb space
            return [red, green, blue].join(',')
          } else {
            red += Math.round(tint * (255 - red))
            green += Math.round(tint * (255 - green))
            blue += Math.round(tint * (255 - blue))

            red = red.toString(16)
            green = green.toString(16)
            blue = blue.toString(16)

            return `#${red}${green}${blue}`
          }
        }

        const shadeColor = (color, shade) => {
          let red = parseInt(color.slice(0, 2), 16)
          let green = parseInt(color.slice(2, 4), 16)
          let blue = parseInt(color.slice(4, 6), 16)

          red = Math.round((1 - shade) * red)
          green = Math.round((1 - shade) * green)
          blue = Math.round((1 - shade) * blue)

          red = red.toString(16)
          green = green.toString(16)
          blue = blue.toString(16)

          return `#${red}${green}${blue}`
        }

        const clusters = [theme]
        for (let i = 0; i <= 9; i++) {
          clusters.push(tintColor(theme, Number((i / 10).toFixed(2))))
        }
        clusters.push(shadeColor(theme, 0.1))
        return clusters
      }
    }
  }
</script>

<style>
  .theme-picker-dropdown {
    z-index: 99999 !important;
  }

  .theme-picker .el-color-picker__trigger {
    height: 26px !important;
    width: 26px !important;
    padding: 2px;
  }
</style>
