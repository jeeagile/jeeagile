<template>
  <el-col :span="widgetConfig.span || 24">
    <img :src="getImageSrc" :height="widgetConfig.height" :width="widgetConfig.width"
         style="max-width: 100%;" :style="getImageStyle"
    />
  </el-col>
</template>

<script>
  import haiyangImage from '@/assets/images/haiyang.jpg'

  export default {
    name: 'CustomImageWidget',
    props: {
      widgetConfig: {
        type: Object,
        required: true
      }
    },
    computed: {
      getImageStyle() {
        return {
          'object-fit': this.widgetConfig.fit
        }
      },
      getImageSrc() {
        return this.widgetConfig.src?.length > 0 ? this.widgetConfig.src : haiyangImage
      }
    }
  }
</script>
