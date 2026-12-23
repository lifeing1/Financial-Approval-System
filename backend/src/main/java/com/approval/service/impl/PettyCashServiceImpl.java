package com.approval.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.approval.common.exception.BusinessException;
import com.approval.dto.PettyCashDTO;
import com.approval.entity.ApprovalOpinion;
import com.approval.entity.PettyCash;
import com.approval.entity.SysUser;
import com.approval.entity.SysDept;
import com.approval.mapper.*;
import com.approval.service.PettyCashService;
import com.approval.service.WorkflowService;
import com.approval.service.ApprovalAccess;
import com.approval.vo.PettyCashVO;
import com.approval.vo.TaskVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 备用金申请服务实现
 */
@Service
@RequiredArgsConstructor
public class PettyCashServiceImpl implements PettyCashService {
    
    private final PettyCashMapper pettyCashMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper sysDeptMapper;
    private final WorkflowService workflowService;
    private final ApprovalOpinionMapper approvalOpinionMapper;
    private final ApprovalAccess access;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDraft(PettyCashDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        
        PettyCash pettyCash = new PettyCash();
        pettyCash.setId(dto.getId());
        pettyCash.setUserId(userId);
        pettyCash.setDeptId(user.getDeptId());
        pettyCash.setApplyDate(LocalDate.now());
        pettyCash.setReason(dto.getReason());
        pettyCash.setAmount(dto.getAmount());
        pettyCash.setUsePeriod(dto.getUsePeriod());
        pettyCash.setRepaymentPlan(dto.getRepaymentPlan());
        pettyCash.setRemark(dto.getRemark());
        pettyCash.setStatus(0); // 草稿
        
        if (pettyCash.getId() == null) {
            // 生成申请编号
            pettyCash.setApplyNo("PC" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + Long.toString(cn.hutool.core.util.IdUtil.getSnowflakeNextId(), 36).toUpperCase(java.util.Locale.ROOT));
            pettyCash.setCreateTime(LocalDateTime.now());
            pettyCash.setUpdateTime(LocalDateTime.now());
            pettyCashMapper.insert(pettyCash);
        } else {
            pettyCash.setUpdateTime(LocalDateTime.now());
            int changed = pettyCashMapper.update(pettyCash, new LambdaQueryWrapper<PettyCash>()
                    .eq(PettyCash::getId, pettyCash.getId())
                    .eq(PettyCash::getUserId, userId)
                    .eq(PettyCash::getStatus, 0));
            if (changed != 1) throw new BusinessException("只能修改本人尚未提交的草稿");
        }
        
        return pettyCash.getId();
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitApply(Long id) {
        PettyCash pettyCash = pettyCashMapper.selectOne(new LambdaQueryWrapper<PettyCash>()
                .eq(PettyCash::getId, id).last("FOR UPDATE"));
        
        if (pettyCash == null) {
            throw new BusinessException("申请不存在");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        if (!pettyCash.getUserId().equals(userId)) {
            throw new BusinessException("无权操作");
        }
        
        if (pettyCash.getStatus() != 0) {
            throw new BusinessException("只有草稿状态才能提交");
        }
        
        if (pettyCash.getAmount() == null || pettyCash.getAmount().signum() <= 0) {
            throw new BusinessException("申请金额必须大于零");
        }

        // 启动工作流（如果失败，事务会自动回滚）
        try {
            String processKey = "pettyCashProcess"; // 备用金申请流程定义KEY
            String businessKey = pettyCash.getId().toString();
            String processInstanceId = workflowService.startProcess(processKey, businessKey, userId, pettyCash.getDeptId());
            
            // 更新流程实例 ID 和状态
            pettyCash.setProcessInstanceId(processInstanceId);
            pettyCash.setStatus(1); // 审批中
            pettyCash.setUpdateTime(LocalDateTime.now());
            pettyCashMapper.updateById(pettyCash);
        } catch (Exception e) {
            throw new BusinessException("启动审批流程失败：" + e.getMessage());
        }
    }
    
    @Override
    public IPage<PettyCash> getMyApplyList(Page<PettyCash> page, Integer status, String keyword) {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<PettyCash> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PettyCash::getUserId, userId);
        if (status != null) {
            wrapper.eq(PettyCash::getStatus, status);
        }
        if (org.springframework.util.StringUtils.hasText(keyword)) {
            String term = keyword.trim();
            wrapper.and(q -> q.like(PettyCash::getApplyNo, term)
                    .or().like(PettyCash::getReason, term));
        }
        wrapper.orderByDesc(PettyCash::getCreateTime, PettyCash::getId);
        return pettyCashMapper.selectPage(page, wrapper);
    }
    
    @Override
    public IPage<TaskVO> getTodoList(Page<PettyCash> page) {
        return workflowService.getUserTasks(StpUtil.getLoginIdAsLong(),
                (int) page.getCurrent(), (int) page.getSize(), "pettyCashProcess");
    }

    @Override
    public IPage<TaskVO> getDoneList(Page<PettyCash> page) {
        return workflowService.getUserHistoryTasks(StpUtil.getLoginIdAsLong(),
                (int) page.getCurrent(), (int) page.getSize(), "pettyCashProcess");
    }

    @Override
    public PettyCash getDetail(Long id) {
        PettyCash cash = pettyCashMapper.selectById(id);
        if (cash == null) throw new BusinessException("申请不存在");
        access.requireReader(cash.getUserId(), cash.getProcessInstanceId());
        return cash;
    }
    
    @Override
    public PettyCashVO getDetailWithUserInfo(Long id) {
        // 查询备用金申请基本信息
        PettyCash pettyCash = pettyCashMapper.selectById(id);
        if (pettyCash == null) {
            throw new BusinessException("申请不存在");
        }
        
        access.requireReader(pettyCash.getUserId(), pettyCash.getProcessInstanceId());
        PettyCashVO vo = new PettyCashVO();
        BeanUtils.copyProperties(pettyCash, vo);
        
        // 查询申请人信息
        SysUser user = userMapper.selectById(pettyCash.getUserId());
        if (user != null) {
            vo.setUserName(user.getRealName());
        }
        
        // 查询部门信息
        if (pettyCash.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(pettyCash.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
        }

        ApprovalOpinion latest = approvalOpinionMapper.selectOne(new LambdaQueryWrapper<ApprovalOpinion>()
                .eq(ApprovalOpinion::getBusinessId, id)
                .eq(ApprovalOpinion::getBusinessType, "petty_cash")
                .eq(ApprovalOpinion::getApproverId, StpUtil.getLoginIdAsLong())
                .orderByDesc(ApprovalOpinion::getCreateTime).last("LIMIT 1"));
        vo.setUpdateTime(latest == null ? null : latest.getCreateTime());
        return vo;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String taskId, String opinion) {
        // 完成审批操作
        if (taskId == null || taskId.trim().isEmpty()) {
            throw new BusinessException("任务ID不能为空");
        }
        
        try {
            // 调用工作流服务完成任务
            workflowService.completeTask(taskId, opinion, true, "pettyCashProcess");
        } catch (Exception e) {
            throw new BusinessException("审批失败：" + e.getMessage());
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(String taskId, String opinion) {
        // 完成驳回操作
        if (taskId == null || taskId.trim().isEmpty()) {
            throw new BusinessException("任务ID不能为空");
        }
        
        try {
            // 调用工作流服务完成任务（驳回）
            workflowService.completeTask(taskId, opinion, false, "pettyCashProcess");
        } catch (Exception e) {
            throw new BusinessException("驳回失败：" + e.getMessage());
        }
    }
    
    @Override
    public List<com.approval.entity.ApprovalOpinion> getApprovalHistory(Long id) {
        PettyCash application = pettyCashMapper.selectById(id);
        if (application == null) throw new BusinessException("申请不存在");
        access.requireReader(application.getUserId(), application.getProcessInstanceId());
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.approval.entity.ApprovalOpinion> wrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(com.approval.entity.ApprovalOpinion::getBusinessId, id)
               .eq(com.approval.entity.ApprovalOpinion::getBusinessType, "petty_cash")
               .orderByAsc(com.approval.entity.ApprovalOpinion::getCreateTime);
        
        return approvalOpinionMapper.selectList(wrapper);
    }
}
