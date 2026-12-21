export default {
  'list-type': (conf, key) => {
    const config = conf.__config__
    const slots = {}
    slots.default = () => {
      if (conf['list-type'] === 'picture-card') {
        return <el-icon><el-icon-plus /></el-icon>
      }
      return <el-button size="small" type="primary" icon="el-icon-upload">{config.buttonText}</el-button>
    }
    if (config.showTip) {
      slots.tip = () => (
        <div class="el-upload__tip">
          只能上传不超过 {config.fileSize}{config.sizeUnit} 的{conf.accept}文件
        </div>
      )
    }
    return slots
  }
}
