export default {
  options(conf, key) {
    return {
      default: () => conf.__slot__[key].map(item => {
        if (conf.__config__.optionType === 'button') {
          return <el-checkbox-button value={item.value}>{item.label}</el-checkbox-button>
        }
        return <el-checkbox value={item.value} border={conf.border}>{item.label}</el-checkbox>
      })
    }
  }
}
