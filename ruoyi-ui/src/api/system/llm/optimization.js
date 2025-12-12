import request from '@/utils/request'

/**
 * ## Prompt 优化评测 API 模块
 * * 对应后端路由：/llm/prompt/optimization
 */

// 1. 启动 Prompt 优化流程并获取结果（对应后端的 POST /optimize 接口）
// 对应后端：POST /llm/prompt/optimization/optimize
// 接收请求体: { questionId: number, initialPrompt: string }
// 返回响应体: 包含优化报告数据的 JSON
export function startAndGetOptimizationReport(data) {
  return request({
    url: '/llm/prompt/optimization/optimize',
    method: 'post',
    data: data // 包含 questionId 和 initialPrompt
  })
}

// 2. 模拟获取已完成的 Prompt 优化报告（用于展示已有的结果）
// ⚠️ 注意：由于您提供的后端 Controller 仅实现了 POST 接口，此函数为前端模拟，
// 实际应用中需要后端提供一个 GET 接口来查询已完成的报告。
export function getOptimizationReportById(questionId) {
  // 实际中这里应调用类似 GET /llm/prompt/optimization/report/{questionId} 的接口
  // 为了方便演示，我们返回一个 Promise，模拟成功获取数据
  return new Promise((resolve, reject) => {
    if (!questionId) {
      reject({ msg: "Question ID 不能为空" });
      return;
    }

    // 模拟的成功响应数据（与您提供的 JSON 示例一致）
    const mockData = {
      "initialPrompt": `What motivated Zhao Wei to found WeTech? (Question ID: ${questionId})`,
      "questionId": questionId,
      "reEvaluationScores": [ "75.50", "81.50", "66.04" ],
      "finalStableScore": 74.35,
      "bestPromptIndex": 2,
      "bestPrompt": "作为中小企业领域的案例研究，请系统分析赵伟创建WeTech的驱动因素。要求回答包括但不限于：1) 赵伟的个人职业背景与创业决策的关系；2) 当时市场环境与行业痛点如何促使WeTech的诞生；3) 公司的核心愿景与目标客户群体定位。请以结构化方式呈现分析。",
      "optimizationHistory": [
        { "promptIndex": 1, "averageScore": 79.25, "prompt": "请详细阐述赵伟创立WeTech公司的具体动机和背景原因。请从个人经历、市场机遇、行业洞察以及社会价值等多个维度进行分析，并尽可能提供具体事例或时间节点来支撑你的回答。", "type": "Optimization_Trial" },
        { "promptIndex": 2, "averageScore": 81.85, "prompt": "作为中小企业领域的案例研究，请系统分析赵伟创建WeTech的驱动因素。要求回答包括但不限于：1) 赵伟的个人职业背景与创业决策的关系；2) 当时市场环境与行业痛点如何促使WeTech的诞生；3) 公司的核心愿景与目标客户群体定位。请以结构化方式呈现分析。", "type": "Optimization_Trial" },
        { "promptIndex": 3, "averageScore": 79.97, "prompt": "针对赵伟创立WeTech这一事件，请深入探究其创业动机的深层次原因。需要涵盖：创始人的价值观与使命感知何影响决策；外部因素（如政策支持、技术趋势、竞争格局）的具体作用；以及企业创立初期试图解决的关键问题。回答应体现因果关系与逻辑链条。", "type": "Optimization_Trial" },
        { "promptIndex": 1, "averageScore": 75.50, "prompt": "作为中小企业领域的案例研究，请系统分析赵伟创建WeTech的驱动因素。要求回答包括但不限于：1) 赵伟的个人职业背景与创业决策的关系；2) 当时市场环境与行业痛点如何促使WeTech的诞生；3) 公司的核心愿景与目标客户群体定位。请以结构化方式呈现分析。", "type": "Final_ReEval" },
        { "promptIndex": 2, "averageScore": 81.50, "prompt": "作为中小企业领域的案例研究，请系统分析赵伟创建WeTech的驱动因素。要求回答包括但不限于：1) 赵伟的个人职业背景与创业决策的关系；2) 当时市场环境与行业痛点如何促使WeTech的诞生；3) 公司的核心愿景与目标客户群体定位。请以结构化方式呈现分析。", "type": "Final_ReEval" },
        { "promptIndex": 3, "averageScore": 66.04, "prompt": "作为中小企业领域的案例研究，请系统分析赵伟创建WeTech的驱动因素。要求回答包括但不限于：1) 赵伟的个人职业背景与创业决策的关系；2) 当时市场环境与行业痛点如何促使WeTech的诞生；3) 公司的核心愿景与目标客户群体定位。请以结构化方式呈现分析。", "type": "Final_ReEval" }
      ]
    };

    // 模拟成功延迟
    setTimeout(() => {
      resolve({ code: 200, data: mockData, msg: "报告数据获取成功" });
    }, 500);
  });
}
