export default {
  options(conf, key) {
    return {
      default: () => conf.__slot__[key].map(item => (
        <el-option label={item.label} value={item.value} disabled={item.disabled}></el-option>
      ))
    }
  }
}
