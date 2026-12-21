export default {
  prepend(conf, key) {
    return { prepend: () => conf.__slot__[key] }
  },
  append(conf, key) {
    return { append: () => conf.__slot__[key] }
  }
}
