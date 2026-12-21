/**
 * 日期格式令牌转换
 *
 * 历史配置（在线表单页面配置、表单生成器配置）中的格式令牌为
 * yyyy / dd / WW，dayjs 无法识别，会被当作字面量输出，需转换为 YYYY / DD / ww。
 */
export function normalizeDateFormat(format) {
  if (!format || typeof format !== 'string') {
    return format
  }
  return format
    .replace(/yyyy/g, 'YYYY')
    .replace(/(^|[^A-Za-z])dd(?![A-Za-z])/g, '$1DD')
    .replace(/(^|[^A-Za-z])WW(?![A-Za-z])/g, '$1ww')
}

export default { normalizeDateFormat }
