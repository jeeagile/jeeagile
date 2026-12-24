import { ref } from 'vue'

// 全局 AI 助手抽屉开关（Navbar 入口、布局内抽屉共享同一状态）
export const aiAssistantVisible = ref(false)

export function openAiAssistant() {
  aiAssistantVisible.value = true
}

export function closeAiAssistant() {
  aiAssistantVisible.value = false
}
