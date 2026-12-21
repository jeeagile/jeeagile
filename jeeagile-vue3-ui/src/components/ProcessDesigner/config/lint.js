/**
 * bpmnlint 校验配置
 *
 * 运行期显式引入 bpmnlint-plugin-agile 的规则实现，
 * 并以 bpmnlint 的 StaticResolver 提供解析能力（bpmn-js-bpmnlint 0.23 要求 { config, resolver }）。
 */
import StaticResolver from 'bpmnlint/lib/resolver/static-resolver.js'
import agilePlugin from 'bpmnlint-plugin-agile'

import targetNamespace from 'bpmnlint-plugin-agile/rules/target-namespace.js'
import noManualTask from 'bpmnlint-plugin-agile/rules/no-manual-task.js'
import conditionalFlows from 'bpmnlint-plugin-agile/rules/conditional-flows.js'
import endEventRequired from 'bpmnlint-plugin-agile/rules/end-event-required.js'
import eventSubProcessTypedStartEvent from 'bpmnlint-plugin-agile/rules/event-sub-process-typed-start-event.js'
import fakeJoin from 'bpmnlint-plugin-agile/rules/fake-join.js'
import labelRequired from 'bpmnlint-plugin-agile/rules/label-required.js'
import noComplexGateway from 'bpmnlint-plugin-agile/rules/no-complex-gateway.js'
import noDisconnected from 'bpmnlint-plugin-agile/rules/no-disconnected.js'
import noDuplicateSequenceFlows from 'bpmnlint-plugin-agile/rules/no-duplicate-sequence-flows.js'
import noGatewayJoinFork from 'bpmnlint-plugin-agile/rules/no-gateway-join-fork.js'
import noImplicitSplit from 'bpmnlint-plugin-agile/rules/no-implicit-split.js'
import noInclusiveGateway from 'bpmnlint-plugin-agile/rules/no-inclusive-gateway.js'
import singleBlankStartEvent from 'bpmnlint-plugin-agile/rules/single-blank-start-event.js'
import singleEventDefinition from 'bpmnlint-plugin-agile/rules/single-event-definition.js'
import startEventRequired from 'bpmnlint-plugin-agile/rules/start-event-required.js'
import subProcessBlankStartEvent from 'bpmnlint-plugin-agile/rules/sub-process-blank-start-event.js'
import superfluousGateway from 'bpmnlint-plugin-agile/rules/superfluous-gateway.js'

const ruleModules = {
  'target-namespace': targetNamespace,
  'no-manual-task': noManualTask,
  'conditional-flows': conditionalFlows,
  'end-event-required': endEventRequired,
  'event-sub-process-typed-start-event': eventSubProcessTypedStartEvent,
  'fake-join': fakeJoin,
  'label-required': labelRequired,
  'no-complex-gateway': noComplexGateway,
  'no-disconnected': noDisconnected,
  'no-duplicate-sequence-flows': noDuplicateSequenceFlows,
  'no-gateway-join-fork': noGatewayJoinFork,
  'no-implicit-split': noImplicitSplit,
  'no-inclusive-gateway': noInclusiveGateway,
  'single-blank-start-event': singleBlankStartEvent,
  'single-event-definition': singleEventDefinition,
  'start-event-required': startEventRequired,
  'sub-process-blank-start-event': subProcessBlankStartEvent,
  'superfluous-gateway': superfluousGateway
}

// StaticResolver 的缓存 key 规则：rule:<完整包名>/<规则名>
const cache = {}

Object.entries(ruleModules).forEach(([name, ruleFactory]) => {
  cache[`rule:bpmnlint-plugin-agile/${name}`] = ruleFactory
})

// plugin:agile/all 中的规则均属于 agile 包，需带包前缀交由 resolver 解析
const rules = {}

Object.entries(agilePlugin.configs.all.rules).forEach(([name, level]) => {
  rules[`agile/${name}`] = level
})

export const config = { rules }

export const resolver = new StaticResolver(cache)

export default { config, resolver }
