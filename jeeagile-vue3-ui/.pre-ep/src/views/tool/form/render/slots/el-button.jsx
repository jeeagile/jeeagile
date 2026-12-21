export default {
  default(conf, key) {
    return { default: () => conf.__slot__[key] }
  }
}
