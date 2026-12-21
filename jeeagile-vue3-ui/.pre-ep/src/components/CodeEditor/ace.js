/**
 // ace 编辑器所需语言模式与主题注册
 * 需在 ace-builds 主入口之后引入，src-noconflict 下的脚本依赖全局 ace
 */
import ace from 'ace-builds'

import 'ace-builds/src-noconflict/ext-language_tools'
import 'ace-builds/src-noconflict/theme-xcode'
import 'ace-builds/src-noconflict/mode-drools'
import 'ace-builds/src-noconflict/mode-text'

export default ace
