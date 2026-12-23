package com.approval.service.impl;

import cn.hutool.core.util.StrUtil;
import com.approval.dto.ProcessDefinitionDTO;
import com.approval.dto.ProcessDeployRequest;
import com.approval.dto.ProcessNodeDTO;
import com.approval.entity.ApprovalOpinion;
import com.approval.entity.BusinessTrip;
import com.approval.entity.PettyCash;
import com.approval.entity.ProcessDefinitionInfo;
import com.approval.entity.ProcessNode;
import com.approval.entity.SysDept;
import com.approval.entity.SysUser;
import com.approval.mapper.ApprovalOpinionMapper;
import com.approval.mapper.BusinessTripMapper;
import com.approval.mapper.PettyCashMapper;
import com.approval.mapper.ProcessDefinitionInfoMapper;
import com.approval.mapper.ProcessNodeMapper;
import com.approval.mapper.SysDeptMapper;
import com.approval.mapper.SysUserMapper;
import com.approval.service.WorkflowService;
import com.approval.vo.TaskVO;
import com.approval.vo.WorkflowProgressVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.bpmn.converter.BpmnXMLConverter;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.FlowElement;
import org.flowable.bpmn.model.FlowNode;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.SequenceFlow;
import org.flowable.bpmn.model.StartEvent;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.springframework.beans.BeanUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作流服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowServiceImpl implements WorkflowService {
    
    private final com.approval.service.ApprovalAccess access;
    private final RepositoryService repositoryService;
    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;
    private final ProcessDefinitionInfoMapper definitionInfoMapper;
    private final ProcessNodeMapper nodeMapper;
    private final ApprovalOpinionMapper opinionMapper;
    private final BusinessTripMapper businessTripMapper;
    private final PettyCashMapper pettyCashMapper;
    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;
    
    private static final String BPMN_RESOURCE_PATH = "classpath:processes/*.bpmn";
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String deployProcess(MultipartFile file, String processName) {
        try {
            InputStream inputStream = file.getInputStream();
            String fileName = file.getOriginalFilename();
            
            // 1. 部署到 Flowable 引擎
            Deployment deployment = repositoryService.createDeployment()
                    .name(processName)
                    .addInputStream(fileName, inputStream)
                    .deploy();
            
            // 2. 获取流程定义信息
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId())
                    .singleResult();
            
            if (processDefinition == null) {
                throw new RuntimeException("流程定义获取失败");
            }
            
            syncImportedNodes(processDefinition, List.of());
            // 3. 保存或更新流程定义扩展信息
            ProcessDefinitionInfo existingInfo = definitionInfoMapper.selectOne(
                    new LambdaQueryWrapper<ProcessDefinitionInfo>()
                            .eq(ProcessDefinitionInfo::getProcessKey, processDefinition.getKey())
            );
            
            if (existingInfo != null) {
                // 更新现有记录
                existingInfo.setDescription("文件部署");
                existingInfo.setProcessName(processName);
                existingInfo.setDeploymentId(deployment.getId());
                existingInfo.setProcessDefinitionId(processDefinition.getId());
                existingInfo.setVersion(processDefinition.getVersion());
                existingInfo.setStatus(1); // 激活状态
                definitionInfoMapper.updateById(existingInfo);
            } else {
                // 新建记录
                ProcessDefinitionInfo definitionInfo = new ProcessDefinitionInfo();
                definitionInfo.setProcessKey(processDefinition.getKey());
                definitionInfo.setProcessName(processName);
                definitionInfo.setDeploymentId(deployment.getId());
                definitionInfo.setProcessDefinitionId(processDefinition.getId());
                definitionInfo.setVersion(processDefinition.getVersion());
                definitionInfo.setStatus(1);
                // 根据流程 key 猜测分类
                if (processDefinition.getKey().contains("businessTrip") || processDefinition.getKey().contains("trip")) {
                    definitionInfo.setCategory("business_trip");
                } else if (processDefinition.getKey().contains("pettyCash") || processDefinition.getKey().contains("cash")) {
                    definitionInfo.setCategory("petty_cash");
                }
                definitionInfoMapper.insert(definitionInfo);
            }
            
            log.info("流程部署成功，流程KEY：{}，版本：{}", processDefinition.getKey(), processDefinition.getVersion());
            return deployment.getId();
        } catch (Exception e) {
            log.error("流程部署失败", e);
            throw new RuntimeException("流程部署失败：" + e.getMessage());
        }
    }
    
    @Override
    public List<String> getPresetBpmnFiles() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(BPMN_RESOURCE_PATH);
            
            List<String> fileNames = new ArrayList<>();
            for (Resource resource : resources) {
                fileNames.add(resource.getFilename());
            }
            
            return fileNames;
        } catch (Exception e) {
            log.error("获取预置BPMN文件列表失败", e);
            throw new RuntimeException("获取预置BPMN文件列表失败：" + e.getMessage());
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String deployPresetBpmn(String fileName, String processName) {
        try {
            if (!getPresetBpmnFiles().contains(fileName)) throw new IllegalArgumentException("请选择预置流程");
            // 1. 读取预置的BPMN文件
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource resource = resolver.getResource("classpath:processes/" + fileName);
            
            if (!resource.exists()) {
                throw new RuntimeException("BPMN文件不存在：" + fileName);
            }
            
            InputStream inputStream = resource.getInputStream();
            
            // 2. 部署到 Flowable 引擎
            log.info("开始部署到Flowable引擎...");
            Deployment deployment = repositoryService.createDeployment()
                    .name(processName)
                    .addInputStream(fileName, inputStream)
                    .deploy();
            log.info("Flowable部署成功，部署ID：{}", deployment.getId());
            
            // 3. 获取流程定义信息
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId())
                    .singleResult();
            
            if (processDefinition == null) {
                throw new RuntimeException("流程定义获取失败");
            }
            log.info("获取流程定义成功，流程KEY：{}，流程ID：{}", 
                    processDefinition.getKey(), processDefinition.getId());
            
            syncImportedNodes(processDefinition, List.of());
            // 4. 保存或更新流程定义扩展信息
            log.info("开始保存流程定义扩展信息到process_definition_info表...");
            
            ProcessDefinitionInfo existingInfo = definitionInfoMapper.selectOne(
                    new LambdaQueryWrapper<ProcessDefinitionInfo>()
                            .eq(ProcessDefinitionInfo::getProcessKey, processDefinition.getKey())
            );
            
            if (existingInfo != null) {
                log.info("更新现有流程定义记录，流程KEY：{}", processDefinition.getKey());
                // 更新现有记录
                existingInfo.setDescription("文件部署");
                existingInfo.setProcessName(processName);
                existingInfo.setDeploymentId(deployment.getId());
                existingInfo.setProcessDefinitionId(processDefinition.getId());
                existingInfo.setVersion(processDefinition.getVersion());
                existingInfo.setStatus(1); // 激活状态
                definitionInfoMapper.updateById(existingInfo);
            } else {
                log.info("新增流程定义记录，流程KEY：{}", processDefinition.getKey());
                // 新建记录
                ProcessDefinitionInfo definitionInfo = new ProcessDefinitionInfo();
                definitionInfo.setProcessKey(processDefinition.getKey());
                definitionInfo.setProcessName(processName);
                definitionInfo.setDeploymentId(deployment.getId());
                definitionInfo.setProcessDefinitionId(processDefinition.getId());
                definitionInfo.setVersion(processDefinition.getVersion());
                definitionInfo.setStatus(1);
                // 根据流程 key 猜测分类
                if (processDefinition.getKey().contains("businessTrip") || processDefinition.getKey().contains("trip")) {
                    definitionInfo.setCategory("business_trip");
                } else if (processDefinition.getKey().contains("pettyCash") || processDefinition.getKey().contains("cash")) {
                    definitionInfo.setCategory("petty_cash");
                }
                definitionInfoMapper.insert(definitionInfo);
            }
            
            log.info("流程部署成功，流程KEY：{}，版本：{}", processDefinition.getKey(), processDefinition.getVersion());
            return deployment.getId();
        } catch (Exception e) {
            log.error("流程部署失败", e);
            throw new RuntimeException("流程部署失败：" + e.getMessage());
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String deployProcessByDesign(ProcessDeployRequest request) {
        try {
            // 1. 部署BPMN到Flowable引擎
            String bpmnXml = request.getBpmnXml();
            if (StrUtil.isBlank(bpmnXml)) {
                throw new RuntimeException("BPMN XML内容不能为空");
            }
            
            InputStream inputStream = new ByteArrayInputStream(bpmnXml.getBytes(StandardCharsets.UTF_8));
            String resourceName = request.getProcessKey() + ".bpmn20.xml";
            
            Deployment deployment = repositoryService.createDeployment()
                    .name(request.getProcessName())
                    .addInputStream(resourceName, inputStream)
                    .deploy();
            
            // 2. 获取流程定义信息
            ProcessDefinition processDefinition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId())
                    .singleResult();
            
            if (processDefinition == null) {
                throw new RuntimeException("流程定义获取失败");
            }
            
            // 3. 保存或更新流程定义扩展信息
            ProcessDefinitionInfo existingInfo = definitionInfoMapper.selectOne(
                    new LambdaQueryWrapper<ProcessDefinitionInfo>()
                            .eq(ProcessDefinitionInfo::getProcessKey, processDefinition.getKey())
            );
            
            if (existingInfo != null) {
                // 更新现有记录
                existingInfo.setProcessName(request.getProcessName());
                existingInfo.setCategory(request.getCategory());
                existingInfo.setDescription(request.getDescription());
                existingInfo.setDeploymentId(deployment.getId());
                existingInfo.setProcessDefinitionId(processDefinition.getId());
                existingInfo.setVersion(processDefinition.getVersion());
                existingInfo.setStatus(1); // 激活状态
                definitionInfoMapper.updateById(existingInfo);
            } else {
                // 新建记录
                ProcessDefinitionInfo definitionInfo = new ProcessDefinitionInfo();
                definitionInfo.setProcessKey(processDefinition.getKey());
                definitionInfo.setProcessName(request.getProcessName());
                definitionInfo.setCategory(request.getCategory());
                definitionInfo.setDescription(request.getDescription());
                definitionInfo.setDeploymentId(deployment.getId());
                definitionInfo.setProcessDefinitionId(processDefinition.getId());
                definitionInfo.setVersion(processDefinition.getVersion());
                definitionInfo.setStatus(1);
                definitionInfoMapper.insert(definitionInfo);
            }
            
            syncImportedNodes(processDefinition, request.getNodes());

            log.info("流程部署成功，流程KEY：{}，版本：{}", processDefinition.getKey(), processDefinition.getVersion());
            return deployment.getId();
            
        } catch (Exception e) {
            log.error("流程部署失败", e);
            throw new RuntimeException("流程部署失败：" + e.getMessage());
        }
    }
    
    // 以实际部署的模型为准，文件导入与在线设计共用同一套节点元数据。
    private void syncImportedNodes(ProcessDefinition definition, List<ProcessNodeDTO> options) {
        String key = definition.getKey();
        nodeMapper.delete(new LambdaQueryWrapper<ProcessNode>().eq(ProcessNode::getProcessKey, key));
        for (ProcessNode node : modelNodes(definition.getId(), key, options)) nodeMapper.insert(node);
    }

    private List<ProcessNode> modelNodes(String definitionId, String key, List<ProcessNodeDTO> options) {
        List<ProcessNode> result = new ArrayList<>();
        int order = 0;
        for (UserTask task : repositoryService.getBpmnModel(definitionId).getMainProcess()
                .findFlowElementsOfType(UserTask.class)) {
            ProcessNode node = new ProcessNode();
            if (options != null) {
                options.stream().filter(o -> task.getId().equals(o.getNodeKey())).findFirst()
                        .ifPresent(o -> BeanUtils.copyProperties(o, node, "id"));
            }
            node.setProcessKey(key);
            node.setNodeKey(task.getId());
            node.setNodeName(StringUtils.hasText(task.getName()) ? task.getName() : task.getId());
            node.setNodeType("user_task");
            node.setNodeOrder(++order);
            String assignee = task.getAssignee();
            if (assignee != null && node.getAssigneeType() == null) {
                node.setAssigneeType("${deptManager}".equals(assignee) ? "dept_leader"
                        : assignee.startsWith("${") ? "role" : "user");
                node.setAssigneeConfig(assignee);
            }
            result.add(node);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDeployment(String deploymentId, boolean cascade) {
        try {
            if (cascade) throw new IllegalArgumentException("请保留已有申请的流程记录，使用暂停功能");
            // 1. 删除流程部署
            repositoryService.deleteDeployment(deploymentId, cascade);
            
            // 2. 删除扩展信息
            ProcessDefinitionInfo info = definitionInfoMapper.selectOne(
                    new LambdaQueryWrapper<ProcessDefinitionInfo>()
                            .eq(ProcessDefinitionInfo::getDeploymentId, deploymentId)
            );
            
            if (info != null) {
                definitionInfoMapper.deleteById(info.getId());
            }
            
            log.info("流程部署删除成功，部署ID：{}", deploymentId);
        } catch (Exception e) {
            log.error("删除流程部署失败", e);
            throw new RuntimeException("删除流程部署失败：" + e.getMessage());
        }
    }
    
    @Override
    public Page<ProcessDefinitionDTO> getProcessDefinitionList(Integer current, Integer size, String category) {
        try {
            Page<ProcessDefinitionDTO> resultPage = new Page<>(current, size);
            
            // 1. 构建查询条件
            LambdaQueryWrapper<ProcessDefinitionInfo> wrapper = new LambdaQueryWrapper<>();
            if (StringUtils.hasText(category)) {
                wrapper.eq(ProcessDefinitionInfo::getCategory, category);
            }
            wrapper.orderByDesc(ProcessDefinitionInfo::getCreateTime);
            
            // 2. 分页查询
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<ProcessDefinitionInfo> page = 
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size);
            definitionInfoMapper.selectPage(page, wrapper);
            
            // 3. 转换为DTO
            List<ProcessDefinitionDTO> dtoList = page.getRecords().stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
            
            resultPage.setRecords(dtoList);
            resultPage.setTotal(page.getTotal());
            
            return resultPage;
        } catch (Exception e) {
            log.error("查询流程定义列表失败", e);
            throw new RuntimeException("查询流程定义列表失败：" + e.getMessage());
        }
    }
    
    @Override
    public ProcessDefinitionDTO getProcessDefinitionDetail(String processKey) {
        ProcessDefinitionInfo info = definitionInfoMapper.selectOne(
                new LambdaQueryWrapper<ProcessDefinitionInfo>()
                        .eq(ProcessDefinitionInfo::getProcessKey, processKey)
        );
        
        if (info == null) {
            throw new RuntimeException("流程定义不存在");
        }
        
        ProcessDefinitionDTO dto = convertToDTO(info);
        
        dto.setNodes(getProcessNodes(processKey));
        return dto;
    }
    
    @Override
    public List<ProcessNodeDTO> getProcessNodes(String processKey) {
        // 加载节点配置
        List<ProcessNode> nodes = nodeMapper.selectList(
                new LambdaQueryWrapper<ProcessNode>()
                        .eq(ProcessNode::getProcessKey, processKey)
                        .orderByAsc(ProcessNode::getNodeOrder)
        );
        
        if (nodes.isEmpty()) {
            var info = getProcessInfoByKey(processKey);
            nodes = modelNodes(info.getProcessDefinitionId(), processKey, List.of());
        }
        return nodes.stream()
                .map(this::convertNodeToDTO)
                .collect(Collectors.toList());
    }
    
    @Override
    public void activateProcess(String processKey) {
        ProcessDefinitionInfo info = getProcessInfoByKey(processKey);
        
        // 激活流程定义
        repositoryService.activateProcessDefinitionByKey(processKey, true, null);
        
        // 更新状态
        info.setStatus(1);
        definitionInfoMapper.updateById(info);
        
        log.info("流程已激活：{}", processKey);
    }
    
    @Override
    public void suspendProcess(String processKey) {
        ProcessDefinitionInfo info = getProcessInfoByKey(processKey);
        
        // 暂停流程定义
        repositoryService.suspendProcessDefinitionByKey(processKey, true, null);
        
        // 更新状态
        info.setStatus(0);
        definitionInfoMapper.updateById(info);
        
        log.info("流程已暂停：{}", processKey);
    }
    
    @Override
    public String getProcessXml(String processDefinitionId) {
        try {
            BpmnModel bpmnModel = repositoryService.getBpmnModel(processDefinitionId);
            if (bpmnModel == null) {
                throw new RuntimeException("获取BPMN模型失败");
            }
            
            BpmnXMLConverter converter = new BpmnXMLConverter();
            byte[] bytes = converter.convertToXML(bpmnModel);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("获取流程XML失败", e);
            throw new RuntimeException("获取流程XML失败：" + e.getMessage());
        }
    }
    
    @Override
    public byte[] exportProcessBpmn(String processDefinitionId) {
        try {
            String xml = getProcessXml(processDefinitionId);
            return xml.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("导出流程BPMN失败", e);
            throw new RuntimeException("导出流程BPMN失败：" + e.getMessage());
        }
    }
    
    @Override
    public List<ProcessDefinitionDTO> getProcessVersions(String processKey) {
        List<ProcessDefinition> definitions = repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey(processKey)
                .orderByProcessDefinitionVersion()
                .desc()
                .list();
        
        return definitions.stream()
                .map(def -> {
                    ProcessDefinitionDTO dto = new ProcessDefinitionDTO();
                    dto.setProcessKey(def.getKey());
                    dto.setProcessName(def.getName());
                    dto.setProcessDefinitionId(def.getId());
                    dto.setDeploymentId(def.getDeploymentId());
                    dto.setVersion(def.getVersion());
                    dto.setStatus(def.isSuspended() ? 0 : 1);
                    
                    // 获取部署时间
                    Deployment deployment = repositoryService.createDeploymentQuery()
                            .deploymentId(def.getDeploymentId())
                            .singleResult();
                    if (deployment != null) {
                        dto.setDeployTime(deployment.getDeploymentTime().toInstant()
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalDateTime());
                    }
                    
                    return dto;
                })
                .collect(Collectors.toList());
    }
    
    // 金额决定审批分支，读不到原单时必须回滚。
    private double applicationAmount(String key, String businessKey) {
        Long id = Long.valueOf(businessKey);
        return switch (key) {
            case "businessTripProcess" -> businessTripMapper.selectById(id).getTotalAmount().doubleValue();
            case "pettyCashProcess" -> pettyCashMapper.selectById(id).getAmount().doubleValue();
            default -> throw new IllegalArgumentException("未知申请类型");
        };
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String startProcess(String processKey, String businessKey, Long userId, Long deptId) {
        try {
            log.info("开始启动流程，流程KEY：{}，业务KEY：{}，用户ID：{}，部门ID：{}", 
                    processKey, businessKey, userId, deptId);
            
            // 1. 获取审批人信息
            // 部门经理（从用户所在部门获取）
            SysUser deptManager = null;
            if (deptId != null) {
                deptManager = sysUserMapper.selectManagerByDeptId(deptId);
            }
            
            if (deptManager != null) {
                log.info("设置部门经理：{}（{}）", deptManager.getId(), deptManager.getRealName());
            } else {
                log.warn("未找到部门经理，使用默认管理员");
            }
            
            // 财务经理
            SysUser financeManager = sysUserMapper.selectUserByRoleCode("FINANCE_MANAGER");
            if (financeManager != null) {
                log.info("设置财务经理：{}（{}）", financeManager.getId(), financeManager.getRealName());
            } else {
                log.warn("未找到财务经理，使用默认管理员");
            }
            
            // 总经理
            SysUser generalManager = sysUserMapper.selectUserByRoleCode("GENERAL_MANAGER");
            if (generalManager != null) {
                log.info("设置总经理：{}（{}）", generalManager.getId(), generalManager.getRealName());
            } else {
                log.warn("未找到总经理角色，使用默认管理员");
            }
            
            // 2. 设置流程变量
            java.util.Map<String, Object> variables = new java.util.HashMap<>();
            variables.put("initiator", userId.toString());
            variables.put("deptId", deptId != null ? deptId.toString() : "");
            
            // 设置审批人变量
            if (deptManager != null) {
                variables.put("deptManager", deptManager.getId().toString());
            } else {
                variables.put("deptManager", "1"); // 默认管理员
            }
            
            if (financeManager != null) {
                variables.put("financeManager", financeManager.getId().toString());
            } else {
                variables.put("financeManager", "1");
            }
            
            if (generalManager != null) {
                variables.put("generalManager", generalManager.getId().toString());
            } else {
                variables.put("generalManager", "1");
            }
            
            SysUser hr = sysUserMapper.selectUserByRoleCode("HR_MANAGER");
            variables.put("hrManager", hr == null ? "1" : hr.getId().toString());

            variables.put("amount", applicationAmount(processKey, businessKey));

            // 4. 启动流程实例
            org.flowable.engine.runtime.ProcessInstance processInstance = runtimeService
                    .startProcessInstanceByKey(processKey, businessKey, variables);
            
            log.info("流程实例启动成功，流程KEY：{}，实例ID：{}，业务KEY：{}，流程变量：{}", 
                    processKey, processInstance.getId(), businessKey, variables);
            
            return processInstance.getId();
            
        } catch (Exception e) {
            log.error("启动流程失败", e);
            throw new RuntimeException("启动流程失败：" + e.getMessage());
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeTask(String taskId, String comment, boolean approved, String expectedKey) {
        try {
            // 1. 获取任务信息
            org.flowable.task.api.Task task = taskService.createTaskQuery()
                    .taskId(taskId)
                    .taskAssignee(cn.dev33.satoken.stp.StpUtil.getLoginIdAsString())
                    .processDefinitionKey(expectedKey)
                    .active()
                    .singleResult();
            
            if (task == null) {
                throw new RuntimeException("当前用户没有此待办，任务可能已处理");
            }
            
            // 2. 获取当前用户信息
            Long currentUserId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong();
            SysUser currentUser = sysUserMapper.selectById(currentUserId);
            
            // 3. 获取业务KEY和流程实例
            org.flowable.engine.runtime.ProcessInstance processInstance = runtimeService
                    .createProcessInstanceQuery()
                    .processInstanceId(task.getProcessInstanceId())
                    .singleResult();
            
            String businessKey = processInstance.getBusinessKey();
            String processKey = task.getProcessDefinitionId().split(":")[0];
            
            if (!approved && !StringUtils.hasText(comment)) {
                throw new IllegalArgumentException("请填写驳回原因");
            }
            // 4. 保存审批意见
            ApprovalOpinion opinion = new ApprovalOpinion();
            opinion.setBusinessId(Long.parseLong(businessKey));
            opinion.setTaskId(taskId);
            opinion.setApproverId(currentUserId);
            opinion.setApproverName(currentUser.getRealName());
            opinion.setOpinion(comment);
            opinion.setAction(approved ? "APPROVE" : "REJECT");
            opinion.setCreateTime(LocalDateTime.now());
            
            // 根据流程定义KEY判断业务类型
            if (processKey.contains("businessTrip") || processKey.contains("trip")) {
                opinion.setBusinessType("business_trip");
            } else if (processKey.contains("pettyCash") || processKey.contains("cash")) {
                opinion.setBusinessType("petty_cash");
            }
            
            opinionMapper.insert(opinion);
            
            // 5. 设置流程变量
            java.util.Map<String, Object> variables = new java.util.HashMap<>();
            variables.put("approved", approved);
            variables.put("comment", comment);
            variables.put("approverId", currentUserId);
            
            // 设置审批人变量（确保后续节点可以使用）
            // 查找人事经理
            SysUser hrManager = sysUserMapper.selectUserByRoleCode("HR_MANAGER");
            if (hrManager != null) {
                variables.put("hrManager", hrManager.getId().toString());
            } else {
                variables.put("hrManager", "1");
            }
            
            // 查找财务经理
            SysUser financeManager = sysUserMapper.selectUserByRoleCode("FINANCE_MANAGER");
            if (financeManager != null) {
                variables.put("financeManager", financeManager.getId().toString());
            } else {
                variables.put("financeManager", "1");
            }
            
            // 查找总经理
            SysUser generalManager = sysUserMapper.selectUserByRoleCode("GENERAL_MANAGER");
            if (generalManager != null) {
                variables.put("generalManager", generalManager.getId().toString());
            } else {
                variables.put("generalManager", "1");
            }
            
            variables.put("amount", applicationAmount(processKey, businessKey));

            // 6. 完成任务
            taskService.complete(taskId, variables);
            
            // 打印流程变量用于调试
            log.info("任务完成后的流程变量：approved={}, amount={}, hrManager={}, financeManager={}, generalManager={}",
                    variables.get("approved"),
                    variables.get("amount"),
                    variables.get("hrManager"),
                    variables.get("financeManager"),
                    variables.get("generalManager"));
            
            // 7. 检查流程是否结束，更新业务状态
            org.flowable.engine.runtime.ProcessInstance updatedInstance = runtimeService
                    .createProcessInstanceQuery()
                    .processInstanceId(task.getProcessInstanceId())
                    .singleResult();
            
            if (updatedInstance == null) {
                // 流程已结束，更新业务状态
                updateBusinessStatus(businessKey, processKey, approved);
            }
            
            log.info("任务完成成功，任务ID：{}，审批结果：{}", taskId, approved ? "通过" : "驳回");
            
        } catch (Exception e) {
            log.error("完成任务失败", e);
            throw new RuntimeException("完成任务失败：" + e.getMessage());
        }
    }
    
    @Override
    public Map<String, Long> pendingCounts(Long userId) {
        return Map.of("trip", taskService.createTaskQuery().taskAssignee(userId.toString())
                        .processDefinitionKey("businessTripProcess").active().count(),
                "cash", taskService.createTaskQuery().taskAssignee(userId.toString())
                        .processDefinitionKey("pettyCashProcess").active().count());
    }

    @Override
    public Page<TaskVO> getUserTasks(Long userId, Integer current, Integer size, String filterKey) {
        try {
            Page<TaskVO> resultPage = new Page<>(current, size);
            
            // 1. 查询用户待办任务
            org.flowable.task.api.TaskQuery taskQuery = taskService.createTaskQuery()
                    .taskAssignee(userId.toString())
                    .active()
                    .orderByTaskCreateTime()
                    .desc();
            
            if (filterKey != null) taskQuery.processDefinitionKey(filterKey);
            long total = taskQuery.count();
            int firstResult = (current - 1) * size;
            List<org.flowable.task.api.Task> tasks = taskQuery.listPage(firstResult, size);
            
            // 2. 转换为VO
            List<TaskVO> taskVOList = new ArrayList<>();
            for (org.flowable.task.api.Task task : tasks) {
                TaskVO vo = new TaskVO();
                vo.setTaskId(task.getId());
                vo.setTaskName(task.getName());
                vo.setCreateTime(task.getCreateTime().toInstant()
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDateTime());
                
                // 获取流程实例信息
                org.flowable.engine.runtime.ProcessInstance processInstance = runtimeService
                        .createProcessInstanceQuery()
                        .processInstanceId(task.getProcessInstanceId())
                        .singleResult();
                
                if (processInstance != null) {
                    String businessKey = processInstance.getBusinessKey();
                    vo.setBusinessKey(businessKey);
                    
                    // 获取流程定义KEY
                    String processDefId = processInstance.getProcessDefinitionId();
                    String processKey = processDefId.split(":")[0];
                    vo.setProcessKey(processKey);
                    
                    // 获取流程名称
                    ProcessDefinitionInfo info = definitionInfoMapper.selectOne(
                            new LambdaQueryWrapper<ProcessDefinitionInfo>()
                                    .eq(ProcessDefinitionInfo::getProcessKey, processKey)
                    );
                    if (info != null) {
                        vo.setProcessName(info.getProcessName());
                    }
                    
                    // 填充业务信息
                    fillBusinessInfo(vo, businessKey, processKey);
                }
                
                taskVOList.add(vo);
            }
            
            resultPage.setRecords(taskVOList);
            resultPage.setTotal(total);
            
            return resultPage;
            
        } catch (Exception e) {
            log.error("查询用户待办任务失败", e);
            throw new RuntimeException("查询待办任务失败：" + e.getMessage());
        }
    }
    
    @Override
    public Page<TaskVO> getUserHistoryTasks(Long userId, Integer current, Integer size, String filterKey) {
        try {
            Page<TaskVO> resultPage = new Page<>(current, size);
            
            // 1. 查询用户已办任务历史
            var query = historyService.createHistoricTaskInstanceQuery()
                    .taskAssignee(userId.toString())
                    .finished()
                    .orderByHistoricTaskInstanceEndTime().desc();
            if (filterKey != null) query.processDefinitionKey(filterKey);
            long total = query.count();
            List<TaskVO> taskVOList = new ArrayList<>();
            for (HistoricTaskInstance task : query.listPage((current - 1) * size, size)) {
                TaskVO vo = new TaskVO();
                vo.setTaskId(task.getId());
                vo.setTaskName(task.getName());
                vo.setApproveTime(toLocalDateTime(task.getEndTime()));
                var instance = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(task.getProcessInstanceId()).singleResult();
                if (instance != null) {
                    String key = task.getProcessDefinitionId().split(":")[0];
                    vo.setBusinessKey(instance.getBusinessKey());
                    vo.setProcessKey(key);
                    vo.setProcessName(instance.getProcessDefinitionName());
                    fillBusinessInfo(vo, instance.getBusinessKey(), key);
                }
                taskVOList.add(vo);
            }

            resultPage.setRecords(taskVOList);
            resultPage.setTotal(total);
            
            return resultPage;
            
        } catch (Exception e) {
            log.error("查询用户已办任务失败", e);
            throw new RuntimeException("查询已办任务失败：" + e.getMessage());
        }
    }
    
    /**
     * 更新业务状态
     */
    private void updateBusinessStatus(String businessKey, String processKey, boolean approved) {
        Long id = Long.valueOf(businessKey);
        int status = approved ? 2 : 3;
        int changed;
        if ("businessTripProcess".equals(processKey)) {
            BusinessTrip update = new BusinessTrip();
            update.setStatus(status);
            changed = businessTripMapper.update(update, new LambdaQueryWrapper<BusinessTrip>()
                    .eq(BusinessTrip::getId, id).eq(BusinessTrip::getStatus, 1));
        } else {
            PettyCash update = new PettyCash();
            update.setStatus(status);
            changed = pettyCashMapper.update(update, new LambdaQueryWrapper<PettyCash>()
                    .eq(PettyCash::getId, id).eq(PettyCash::getStatus, 1));
        }
        if (changed != 1) throw new IllegalStateException("申请状态已变化，审批已回滚");
    }

    /**
     * 填充业务信息
     */
    private void fillBusinessInfo(TaskVO vo, String businessKey, String processKey) {
        try {
            Long businessId = Long.parseLong(businessKey);
            vo.setId(businessId); // 设置业务ID
            
            if (processKey.contains("businessTrip") || processKey.contains("trip")) {
                vo.setBusinessType("business_trip");
                BusinessTrip trip = businessTripMapper.selectById(businessId);
                if (trip != null) {
                    vo.setStatus(trip.getStatus());
                    vo.setApplyNo(trip.getApplyNo());
                    vo.setReason(trip.getReason());
                    vo.setApplicantId(trip.getUserId());
                    vo.setDestination(trip.getDestination());
                    vo.setStartDate(trip.getStartDate());
                    vo.setEndDate(trip.getEndDate());
                    vo.setTotalAmount(trip.getTotalAmount());
                    // 使用业务数据的创建时间，而不是任务创建时间
                    vo.setCreateTime(trip.getCreateTime());
                    
                    // 获取申请人信息
                    SysUser user = sysUserMapper.selectById(trip.getUserId());
                    if (user != null) {
                        vo.setApplicantName(user.getRealName());
                        vo.setUserName(user.getRealName()); // 设置别名
                    }
                    
                    // 获取部门信息
                    if (trip.getDeptId() != null) {
                        SysDept dept = sysDeptMapper.selectById(trip.getDeptId());
                        if (dept != null) {
                            vo.setDeptName(dept.getDeptName());
                        }
                    }
                }
            } else if (processKey.contains("pettyCash") || processKey.contains("cash")) {
                vo.setBusinessType("petty_cash");
                PettyCash cash = pettyCashMapper.selectById(businessId);
                if (cash != null) {
                    vo.setStatus(cash.getStatus());
                    vo.setApplyNo(cash.getApplyNo());
                    vo.setReason(cash.getReason());
                    vo.setApplicantId(cash.getUserId());
                    vo.setTotalAmount(cash.getAmount());
                    // 使用业务数据的创建时间，而不是任务创建时间
                    vo.setCreateTime(cash.getCreateTime());
                    
                    // 获取申请人信息
                    SysUser user = sysUserMapper.selectById(cash.getUserId());
                    if (user != null) {
                        vo.setApplicantName(user.getRealName());
                        vo.setUserName(user.getRealName()); // 设置别名
                    }
                    
                    // 获取部门信息
                    if (cash.getDeptId() != null) {
                        SysDept dept = sysDeptMapper.selectById(cash.getDeptId());
                        if (dept != null) {
                            vo.setDeptName(dept.getDeptName());
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("填充业务信息失败", e);
        }
    }
    
    private ProcessDefinitionInfo getProcessInfoByKey(String processKey) {
        ProcessDefinitionInfo info = definitionInfoMapper.selectOne(
                new LambdaQueryWrapper<ProcessDefinitionInfo>()
                        .eq(ProcessDefinitionInfo::getProcessKey, processKey)
        );
        
        if (info == null) {
            throw new RuntimeException("流程定义不存在");
        }
        
        return info;
    }
    
    private ProcessDefinitionDTO convertToDTO(ProcessDefinitionInfo info) {
        ProcessDefinitionDTO dto = new ProcessDefinitionDTO();
        dto.setProcessKey(info.getProcessKey());
        dto.setProcessName(info.getProcessName());
        dto.setCategory(info.getCategory());
        dto.setDescription(info.getDescription());
        dto.setDeploymentId(info.getDeploymentId());
        dto.setProcessDefinitionId(info.getProcessDefinitionId());
        dto.setVersion(info.getVersion());
        dto.setStatus(info.getStatus());
        
        // 从 Flowable Deployment 表中获取实际部署时间
        try {
            if (info.getDeploymentId() != null) {
                Deployment deployment = repositoryService.createDeploymentQuery()
                        .deploymentId(info.getDeploymentId())
                        .singleResult();
                if (deployment != null) {
                    dto.setDeployTime(deployment.getDeploymentTime().toInstant()
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDateTime());
                }
            }
        } catch (Exception e) {
            log.warn("获取部署时间失败", e);
        }
        
        return dto;
    }
    
    @Override
    public WorkflowProgressVO getProcessProgress(Long businessId, String businessType) {
        WorkflowProgressVO vo = new WorkflowProgressVO();
        vo.setBusinessId(businessId);
        vo.setBusinessType(businessType);
        vo.setDraft(false);

        String processKey;
        String processInstanceId;
        Integer status;
        String applyNo;

        if ("petty_cash".equals(businessType)) {
            processKey = "pettyCashProcess";
            PettyCash cash = pettyCashMapper.selectById(businessId);
            if (cash == null) {
                return vo;
            }
            access.requireReader(cash.getUserId(), cash.getProcessInstanceId());
            processInstanceId = cash.getProcessInstanceId();
            status = cash.getStatus();
            applyNo = cash.getApplyNo();
        } else {
            processKey = "businessTripProcess";
            BusinessTrip trip = businessTripMapper.selectById(businessId);
            if (trip == null) {
                return vo;
            }
            access.requireReader(trip.getUserId(), trip.getProcessInstanceId());
            processInstanceId = trip.getProcessInstanceId();
            status = trip.getStatus();
            applyNo = trip.getApplyNo();
        }

        vo.setApplyNo(applyNo);
        vo.setStatus(status);
        vo.setStatusText(getStatusText(status));
        vo.setProcessKey(processKey);

        // 流程名称（扩展信息表）
        try {
            ProcessDefinitionInfo defInfo = definitionInfoMapper.selectOne(
                    new LambdaQueryWrapper<ProcessDefinitionInfo>()
                            .eq(ProcessDefinitionInfo::getProcessKey, processKey)
            );
            if (defInfo != null) {
                vo.setProcessName(defInfo.getProcessName());
            }
        } catch (Exception e) {
            log.warn("获取流程名称失败: {}", processKey, e);
        }

        // 按 BPMN 顺序构建完整节点轨迹
        List<WorkflowProgressVO.ProgressNode> nodes = new ArrayList<>();
        List<UserTask> userTasks = getUserTasksInOrder(processKey, processInstanceId);
        for (int i = 0; i < userTasks.size(); i++) {
            UserTask userTask = userTasks.get(i);
            WorkflowProgressVO.ProgressNode node = new WorkflowProgressVO.ProgressNode();
            node.setNodeKey(userTask.getId());
            node.setNodeName(userTask.getName());
            node.setNodeOrder(i);
            node.setState("pending");
            nodes.add(node);
        }
        vo.setNodes(nodes);

        // 草稿尚未启动流程
        if (!StringUtils.hasText(processInstanceId)) {
            vo.setDraft(true);
            return vo;
        }
        vo.setProcessInstanceId(processInstanceId);

        // 当前活动任务（当前节点 + 当前待办人）
        Task currentTask = null;
        try {
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .list();
            if (!activeTasks.isEmpty()) {
                currentTask = activeTasks.get(0);
            }
        } catch (Exception e) {
            log.warn("查询当前任务失败: {}", processInstanceId, e);
        }

        // 已完成的 Flowable 历史任务
        List<HistoricTaskInstance> finishedTasks = new ArrayList<>();
        try {
            finishedTasks = historyService.createHistoricTaskInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .finished()
                    .orderByHistoricTaskInstanceEndTime().asc()
                    .list();
        } catch (Exception e) {
            log.warn("查询历史任务失败: {}", processInstanceId, e);
        }

        // 审批意见（按 taskId 关联）
        Map<String, ApprovalOpinion> opinionMap = new HashMap<>();
        List<ApprovalOpinion> opinions = opinionMapper.selectList(
                new LambdaQueryWrapper<ApprovalOpinion>()
                        .eq(ApprovalOpinion::getBusinessId, businessId)
                        .eq(ApprovalOpinion::getBusinessType, businessType)
                        .orderByAsc(ApprovalOpinion::getCreateTime)
        );
        for (ApprovalOpinion opinion : opinions) {
            if (StringUtils.hasText(opinion.getTaskId())) {
                opinionMap.put(opinion.getTaskId(), opinion);
            }
        }

        // 合并节点状态
        for (WorkflowProgressVO.ProgressNode node : nodes) {
            HistoricTaskInstance finishedTask = finishedTasks.stream()
                    .filter(t -> node.getNodeKey().equals(t.getTaskDefinitionKey()))
                    .findFirst()
                    .orElse(null);

            if (finishedTask != null) {
                ApprovalOpinion opinion = opinionMap.get(finishedTask.getId());
                node.setStartTime(toLocalDateTime(finishedTask.getStartTime()));
                node.setEndTime(toLocalDateTime(finishedTask.getEndTime()));
                node.setAssigneeId(finishedTask.getAssignee());
                node.setAssigneeName(resolveUserName(finishedTask.getAssignee(),
                        opinion == null ? null : opinion.getApproverName()));
                if (opinion != null) {
                    node.setAction(opinion.getAction());
                    node.setOpinion(opinion.getOpinion());
                    node.setState("REJECT".equalsIgnoreCase(opinion.getAction()) ? "rejected" : "done");
                } else {
                    node.setState("done");
                }
            } else if (currentTask != null && node.getNodeKey().equals(currentTask.getTaskDefinitionKey())) {
                node.setState("current");
                node.setAssigneeId(currentTask.getAssignee());
                node.setAssigneeName(resolveUserName(currentTask.getAssignee(), null));
                node.setStartTime(toLocalDateTime(currentTask.getCreateTime()));

                vo.setCurrentNodeKey(node.getNodeKey());
                vo.setCurrentNodeName(node.getNodeName());
                vo.setCurrentAssigneeId(node.getAssigneeId());
                vo.setCurrentAssigneeName(node.getAssigneeName());
                vo.setCurrentTaskCreateTime(node.getStartTime());
            }
        }

        // 驳回或流程结束后，未经过的节点标记为已跳过
        boolean rejected = false;
        for (WorkflowProgressVO.ProgressNode node : nodes) {
            if ("rejected".equals(node.getState())) {
                rejected = true;
            } else if ("pending".equals(node.getState()) && (rejected || Integer.valueOf(2).equals(status))) {
                node.setState("skipped");
            }
        }

        return vo;
    }

    /**
     * 从 BPMN 模型按流转顺序提取 userTask 节点
     */
    private List<UserTask> getUserTasksInOrder(String processKey, String instanceId) {
        List<UserTask> result = new ArrayList<>();
        try {
            // 已发起的申请始终按当时的流程版本展示。
            var query = repositoryService.createProcessDefinitionQuery();
            if (StringUtils.hasText(instanceId)) {
                var historic = historyService.createHistoricProcessInstanceQuery()
                        .processInstanceId(instanceId).singleResult();
                if (historic == null) return result;
                query.processDefinitionId(historic.getProcessDefinitionId());
            } else {
                query.processDefinitionKey(processKey).latestVersion();
            }
            ProcessDefinition definition = query.singleResult();
            if (definition == null) {
                return result;
            }
            BpmnModel bpmnModel = repositoryService.getBpmnModel(definition.getId());
            if (bpmnModel == null || bpmnModel.getMainProcess() == null) {
                return result;
            }
            StartEvent startEvent = bpmnModel.getMainProcess().getFlowElements().stream()
                    .filter(element -> element instanceof StartEvent)
                    .map(element -> (StartEvent) element)
                    .findFirst()
                    .orElse(null);
            if (startEvent != null) {
                collectUserTasks(startEvent, result, new HashSet<>());
            }
        } catch (Exception e) {
            log.warn("解析流程节点失败: {}", processKey, e);
        }
        return result;
    }

    private void collectUserTasks(FlowNode node, List<UserTask> result, Set<String> visited) {
        if (node == null || !visited.add(node.getId())) {
            return;
        }
        if (node instanceof UserTask) {
            result.add((UserTask) node);
        }
        for (SequenceFlow flow : node.getOutgoingFlows()) {
            FlowElement target = flow.getTargetFlowElement();
            if (target instanceof FlowNode) {
                collectUserTasks((FlowNode) target, result, visited);
            }
        }
    }

    private LocalDateTime toLocalDateTime(Date date) {
        return date == null ? null : date.toInstant()
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDateTime();
    }

    private String resolveUserName(String assigneeId, String fallbackName) {
        if (StringUtils.hasText(fallbackName)) {
            return fallbackName;
        }
        if (!StringUtils.hasText(assigneeId)) {
            return "待分配";
        }
        try {
            SysUser user = sysUserMapper.selectById(Long.valueOf(assigneeId));
            if (user != null && StringUtils.hasText(user.getRealName())) {
                return user.getRealName();
            }
        } catch (Exception e) {
            log.warn("解析审批人姓名失败: {}", assigneeId);
        }
        return assigneeId;
    }

    private String getStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case 0: return "草稿";
            case 1: return "审批中";
            case 2: return "已通过";
            case 3: return "已驳回";
            case 4: return "已撤回";
            default: return "未知";
        }
    }

    private ProcessNodeDTO convertNodeToDTO(ProcessNode node) {
        ProcessNodeDTO dto = new ProcessNodeDTO();
        dto.setId(node.getId());
        dto.setNodeKey(node.getNodeKey());
        dto.setNodeName(node.getNodeName());
        dto.setNodeType(node.getNodeType());
        dto.setAssigneeType(node.getAssigneeType());
        dto.setAssigneeConfig(node.getAssigneeConfig());
        dto.setAllowReject(node.getAllowReject());
        dto.setRequireAttachment(node.getRequireAttachment());
        dto.setTimeoutHours(node.getTimeoutHours());
        dto.setTimeoutReminder(node.getTimeoutReminder());
        dto.setNodeOrder(node.getNodeOrder());
        return dto;
    }
}