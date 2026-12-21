export default {
  options(conf, key) {
    return {
      default: () => conf.__slot__[key].map(item => {
        if (conf.__config__.optionType === 'button') {
          return <el-radio-button value={item.value}>{item.label}</el-radio-button>
        }
        return <el-radio value={item.value} border={conf.border}>{item.label}</el-radio>
      })
    }
  }
}
