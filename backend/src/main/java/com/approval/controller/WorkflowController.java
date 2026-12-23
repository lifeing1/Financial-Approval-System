package com.approval.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.approval.common.result.Result;
import com.approval.dto.ProcessDeployRequest;
import com.approval.service.WorkflowService;
import com.approval.vo.WorkflowProgressVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


/**
 * 工作流控制器
 */
@Tag(name = "工作流管理")
@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
public class WorkflowController {
    
    private final WorkflowService workflowService;

    @GetMapping("/pending-counts")
    public Result<?> pendingCounts() {
        return Result.success(workflowService.pendingCounts(cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong()));
    }
    
    /**
     * 部署流程（文件上传方式）
     */
    @Operation(summary = "部署流程（文件上传方式）")
    @SaCheckPermission("workflow_list")
    @PostMapping("/deploy/file")
    public Result<?> deployProcessByFile(@RequestParam("file") MultipartFile file,
                                         @RequestParam("processName") String processName) {
        String deploymentId = workflowService.deployProcess(file, processName);
        return Result.success(deploymentId);
    }
    
    /**
     * 获取预置的BPMN文件列表
     */
    @Operation(summary = "获取预置的BPMN文件列表")
    @SaCheckPermission("workflow_list")
    @GetMapping("/preset-files")
    public Result<?> getPresetBpmnFiles() {
        return Result.success(workflowService.getPresetBpmnFiles());
    }
    
    /**
     * 部署预置的BPMN文件
     */
    @Operation(summary = "部署预置的BPMN文件")
    @SaCheckPermission("workflow_list")
    @PostMapping("/deploy/preset")
    public Result<?> deployPresetBpmn(@RequestParam("fileName") String fileName,
                                      @RequestParam("processName") String processName) {
        String deploymentId = workflowService.deployPresetBpmn(fileName, processName);
        return Result.success(deploymentId);
    }
    
    /**
     * 部署流程（设计器方式）
     */
    @Operation(summary = "部署流程（设计器方式）")
    @SaCheckPermission("workflow_list")
    @PostMapping("/deploy/design")
    public Result<?> deployProcessByDesign(@RequestBody ProcessDeployRequest request) {
        String deploymentId = workflowService.deployProcessByDesign(request);
        return Result.success(deploymentId);
    }
    
    /**
     * 删除流程部署
     */
    @Operation(summary = "删除流程部署")
    @SaCheckPermission("workflow_list")
    @DeleteMapping("/deploy/{deploymentId}")
    public Result<?> deleteDeployment(@PathVariable String deploymentId,
                                     @RequestParam(defaultValue = "false") boolean cascade) {
        workflowService.deleteDeployment(deploymentId, cascade);
        return Result.success("删除成功");
    }
    
    /**
     * 获取流程定义列表
     */
    @Operation(summary = "获取流程定义列表")
    @SaCheckPermission("workflow_list")
    @GetMapping("/definition/list")
    public Result<?> getProcessDefinitionList(@RequestParam(defaultValue = "1") Integer current,
                                             @RequestParam(defaultValue = "10") Integer size,
                                             @RequestParam(required = false) String category) {
        return Result.success(workflowService.getProcessDefinitionList(current, size, category));
    }
    
    /**
     * 获取流程定义详情
     */
    @Operation(summary = "获取流程定义详情")
    @SaCheckPermission("workflow_list")
    @GetMapping("/definition/{processKey}")
    public Result<?> getProcessDefinitionDetail(@PathVariable String processKey) {
        return Result.success(workflowService.getProcessDefinitionDetail(processKey));
    }
    
    /**
     * 获取流程的所有节点信息
     */
    @Operation(summary = "获取流程的所有节点信息")
    @SaCheckPermission("workflow_list")
    @GetMapping("/nodes/{processKey}")
    public Result<?> getProcessNodes(@PathVariable String processKey) {
        return Result.success(workflowService.getProcessNodes(processKey));
    }
    
    /**
     * 查询申请的完整审批流程（含当前待办人）
     */
    @Operation(summary = "查询申请的完整审批流程")
    @GetMapping("/progress")
    public Result<WorkflowProgressVO> getProcessProgress(@RequestParam Long businessId,
                                                          @RequestParam String businessType) {
        return Result.success(workflowService.getProcessProgress(businessId, businessType));
    }

    /**
     * 激活流程
     */
    @Operation(summary = "激活流程")
    @SaCheckPermission("workflow_list")
    @PostMapping("/activate/{processKey}")
    public Result<?> activateProcess(@PathVariable String processKey) {
        workflowService.activateProcess(processKey);
        return Result.success("流程已激活");
    }
    
    /**
     * 暂停流程
     */
    @Operation(summary = "暂停流程")
    @SaCheckPermission("workflow_list")
    @PostMapping("/suspend/{processKey}")
    public Result<?> suspendProcess(@PathVariable String processKey) {
        workflowService.suspendProcess(processKey);
        return Result.success("流程已暂停");
    }
    
    /**
     * 获取流程XML
     */
    @Operation(summary = "获取流程XML")
    @SaCheckPermission("workflow_list")
    @GetMapping("/xml/{processDefinitionId}")
    public Result<?> getProcessXml(@PathVariable String processDefinitionId) {
        return Result.success(workflowService.getProcessXml(processDefinitionId));
    }
    
    /**
     * 导出流程BPMN文件
     */
    @Operation(summary = "导出流程BPMN文件")
    @SaCheckPermission("workflow_list")
    @GetMapping("/export/{processDefinitionId}")
    public org.springframework.http.ResponseEntity<byte[]> exportProcessBpmn(@PathVariable String processDefinitionId) {
        byte[] bpmnBytes = workflowService.exportProcessBpmn(processDefinitionId);
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_XML).body(bpmnBytes);
    }
    
    /**
     * 获取流程历史版本
     */
    @Operation(summary = "获取流程历史版本")
    @SaCheckPermission("workflow_list")
    @GetMapping("/versions/{processKey}")
    public Result<?> getProcessVersions(@PathVariable String processKey) {
        return Result.success(workflowService.getProcessVersions(processKey));
    }
    
    /**
     * 获取用户待办任务
     */
    @Operation(summary = "获取用户待办任务")
    @GetMapping("/tasks")
    public Result<?> getUserTasks(@RequestParam(defaultValue = "1") Integer current,
                                  @RequestParam(defaultValue = "10") Integer size) {
        Long userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
        return Result.success(workflowService.getUserTasks(userId, current, size, null));
    }
    
    /**
     * 获取用户已办任务
     */
    @Operation(summary = "获取用户已办任务")
    @GetMapping("/history-tasks")
    public Result<?> getUserHistoryTasks(@RequestParam(defaultValue = "1") Integer current,
                                         @RequestParam(defaultValue = "10") Integer size) {
        Long userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
        return Result.success(workflowService.getUserHistoryTasks(userId, current, size, null));
    }
}