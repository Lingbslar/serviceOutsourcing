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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.BizLlmEvaluationRecord;
import com.ruoyi.system.service.IBizLlmEvaluationRecordService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 大模型能力评测记录Controller
 * 
 * @author ruoyi
 * @date 2025-10-05
 */
@RestController
@RequestMapping("/system/record")
@Tag(name = "大模型能力评测记录", description = "大模型能力评测记录管理接口")
public class BizLlmEvaluationRecordController extends BaseController
{
    @Autowired
    private IBizLlmEvaluationRecordService bizLlmEvaluationRecordService;

    /**
     * 查询大模型能力评测记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:record:list')")
    @GetMapping("/list")
    @Operation(summary = "查询大模型能力评测记录列表", description = "获取大模型能力评测记录的分页列表")
    public TableDataInfo list(BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        startPage();
        List<BizLlmEvaluationRecord> list = bizLlmEvaluationRecordService.selectBizLlmEvaluationRecordList(bizLlmEvaluationRecord);
        return getDataTable(list);
    }

    /**
     * 导出大模型能力评测记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:record:export')")
    @Log(title = "大模型能力评测记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    @Operation(summary = "导出大模型能力评测记录列表", description = "导出评测记录为Excel文件")
    public void export(HttpServletResponse response, BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        List<BizLlmEvaluationRecord> list = bizLlmEvaluationRecordService.selectBizLlmEvaluationRecordList(bizLlmEvaluationRecord);
        ExcelUtil<BizLlmEvaluationRecord> util = new ExcelUtil<BizLlmEvaluationRecord>(BizLlmEvaluationRecord.class);
        util.exportExcel(response, list, "大模型能力评测记录数据");
    }

    /**
     * 获取大模型能力评测记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:record:query')")
    @GetMapping(value = "/{recordId}")
    @Operation(summary = "获取大模型能力评测记录详细信息", description = "根据ID查询单条评测记录详情")
    public AjaxResult getInfo(@PathVariable("recordId") Long recordId)
    {
        return success(bizLlmEvaluationRecordService.selectBizLlmEvaluationRecordByRecordId(recordId));
    }

    /**
     * 新增大模型能力评测记录
     */
    @PreAuthorize("@ss.hasPermi('system:record:add')")
    @Log(title = "大模型能力评测记录", businessType = BusinessType.INSERT)
    @PostMapping
    @Operation(summary = "新增大模型能力评测记录", description = "保存一条新的大模型能力评测记录")
    public AjaxResult add(@RequestBody BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        return toAjax(bizLlmEvaluationRecordService.insertBizLlmEvaluationRecord(bizLlmEvaluationRecord));
    }

    /**
     * 修改大模型能力评测记录
     */
    @PreAuthorize("@ss.hasPermi('system:record:edit')")
    @Log(title = "大模型能力评测记录", businessType = BusinessType.UPDATE)
    @PutMapping
    @Operation(summary = "修改大模型能力评测记录", description = "更正现有的评测记录内容")
    public AjaxResult edit(@RequestBody BizLlmEvaluationRecord bizLlmEvaluationRecord)
    {
        return toAjax(bizLlmEvaluationRecordService.updateBizLlmEvaluationRecord(bizLlmEvaluationRecord));
    }

    /**
     * 删除大模型能力评测记录
     */
    @PreAuthorize("@ss.hasPermi('system:record:remove')")
    @Log(title = "大模型能力评测记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{recordIds}")
    @Operation(summary = "删除大模型能力评测记录", description = "支持批量删除评测记录")
    public AjaxResult remove(@PathVariable Long[] recordIds)
    {
        return toAjax(bizLlmEvaluationRecordService.deleteBizLlmEvaluationRecordByRecordIds(recordIds));
    }
}
