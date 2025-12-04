package com.ruoyi.system.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.LlmEvaluationQuestion;
import com.ruoyi.system.service.ILlmEvaluationQuestionService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 问题信息Controller
 * 
 * @author ruoyi
 * @date 2025-12-04
 */
@RestController
@RequestMapping("/system/question")
public class LlmEvaluationQuestionController extends BaseController
{
    @Autowired
    private ILlmEvaluationQuestionService llmEvaluationQuestionService;

    /**
     * 查询问题信息列表
     */
    @PreAuthorize("@ss.hasPermi('system:question:list')")
    @GetMapping("/list")
    public TableDataInfo list(LlmEvaluationQuestion llmEvaluationQuestion)
    {
        startPage();
        List<LlmEvaluationQuestion> list = llmEvaluationQuestionService.selectLlmEvaluationQuestionList(llmEvaluationQuestion);
        return getDataTable(list);
    }

    /**
     * 导出问题信息列表
     */
    @PreAuthorize("@ss.hasPermi('system:question:export')")
    @Log(title = "问题信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LlmEvaluationQuestion llmEvaluationQuestion)
    {
        List<LlmEvaluationQuestion> list = llmEvaluationQuestionService.selectLlmEvaluationQuestionList(llmEvaluationQuestion);
        ExcelUtil<LlmEvaluationQuestion> util = new ExcelUtil<LlmEvaluationQuestion>(LlmEvaluationQuestion.class);
        util.exportExcel(response, list, "问题信息数据");
    }

    /**
     * 获取问题信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:question:query')")
    @GetMapping(value = "/{questionId}")
    public AjaxResult getInfo(@PathVariable("questionId") Long questionId)
    {
        return success(llmEvaluationQuestionService.selectLlmEvaluationQuestionByQuestionId(questionId));
    }

    /**
     * 新增问题信息
     */
    @PreAuthorize("@ss.hasPermi('system:question:add')")
    @Log(title = "问题信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody LlmEvaluationQuestion llmEvaluationQuestion)
    {
        return toAjax(llmEvaluationQuestionService.insertLlmEvaluationQuestion(llmEvaluationQuestion));
    }

    /**
     * 修改问题信息
     */
    @PreAuthorize("@ss.hasPermi('system:question:edit')")
    @Log(title = "问题信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody LlmEvaluationQuestion llmEvaluationQuestion)
    {
        return toAjax(llmEvaluationQuestionService.updateLlmEvaluationQuestion(llmEvaluationQuestion));
    }

    /**
     * 删除问题信息
     */
    @PreAuthorize("@ss.hasPermi('system:question:remove')")
    @Log(title = "问题信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{questionIds}")
    public AjaxResult remove(@PathVariable Long[] questionIds)
    {
        return toAjax(llmEvaluationQuestionService.deleteLlmEvaluationQuestionByQuestionIds(questionIds));
    }
}
