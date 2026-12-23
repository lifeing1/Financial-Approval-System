package com.approval.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.approval.common.exception.BusinessException;
import com.approval.dto.AttachmentDTO;
import com.approval.dto.BusinessTripDTO;
import com.approval.dto.TripExpenseDTO;
import com.approval.entity.*;
import com.approval.mapper.*;
import com.approval.vo.BusinessTripVO;
import com.approval.vo.TripExpenseVO;
import com.approval.vo.AttachmentVO;
import com.approval.service.BusinessTripService;
import com.approval.service.WorkflowService;
import com.approval.service.ApprovalAccess;
import com.approval.vo.TaskVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 出差申请服务实现
 */
@Service
@RequiredArgsConstructor
public class BusinessTripServiceImpl implements BusinessTripService {
    
    private final BusinessTripMapper businessTripMapper;
    private final TripExpenseMapper tripExpenseMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper sysDeptMapper;
    private final WorkflowService workflowService;
    private final ApprovalOpinionMapper approvalOpinionMapper;
    private final AttachmentMapper attachmentMapper;
    private final ApprovalAccess access;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDraft(BusinessTripDTO dto) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);

        if (dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new BusinessException("结束日期不能早于开始日期");
        }
        BusinessTrip trip = new BusinessTrip();
        trip.setId(dto.getId());
        trip.setUserId(userId);
        trip.setDeptId(user.getDeptId());
        trip.setApplyDate(LocalDate.now());
        trip.setReason(dto.getReason());
        trip.setStartPlace(dto.getStartPlace());
        trip.setDestination(dto.getDestination());
        trip.setStartDate(dto.getStartDate());
        trip.setEndDate(dto.getEndDate());
        trip.setTransportModes(dto.getTransportModes());
        trip.setRemark(dto.getRemark());
        trip.setStatus(0); // 草稿

        // 计算总金额
        BigDecimal totalAmount = BigDecimal.ZERO;
        if (dto.getExpenses() != null && !dto.getExpenses().isEmpty()) {
            for (TripExpenseDTO expense : dto.getExpenses()) {
                totalAmount = totalAmount.add(expense.getAmount());
            }
        }
        if (totalAmount.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new BusinessException("总费用超过可保存的金额上限");
        }
        trip.setTotalAmount(totalAmount);

        if (trip.getId() == null) {
            // 生成申请编号
            trip.setApplyNo("BT" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + Long.toString(cn.hutool.core.util.IdUtil.getSnowflakeNextId(), 36).toUpperCase(java.util.Locale.ROOT));
            trip.setCreateTime(LocalDateTime.now());
            trip.setUpdateTime(LocalDateTime.now());
            businessTripMapper.insert(trip);
        } else {
            trip.setUpdateTime(LocalDateTime.now());
            int changed = businessTripMapper.update(trip, new LambdaQueryWrapper<BusinessTrip>()
                    .eq(BusinessTrip::getId, trip.getId())
                    .eq(BusinessTrip::getUserId, userId)
                    .eq(BusinessTrip::getStatus, 0));
            if (changed != 1) throw new BusinessException("只能修改本人尚未提交的草稿");
            // 删除旧的费用明细和关联的附件
            List<TripExpense> oldExpenses = tripExpenseMapper.selectList(
                    new LambdaQueryWrapper<TripExpense>().eq(TripExpense::getTripId, trip.getId()));
            if (!CollectionUtils.isEmpty(oldExpenses)) {
                // 删除费用明细关联的附件
                for (TripExpense expense : oldExpenses) {
                    attachmentMapper.delete(new LambdaQueryWrapper<Attachment>()
                            .eq(Attachment::getBusinessId, expense.getId())
                            .eq(Attachment::getBusinessType, "trip_expense"));
                }
                // 删除费用明细
                tripExpenseMapper.delete(new LambdaQueryWrapper<TripExpense>()
                        .eq(TripExpense::getTripId, trip.getId()));
            }
        }

        // 保存费用明细和附件
        if (dto.getExpenses() != null && !dto.getExpenses().isEmpty()) {
            Long userIds = StpUtil.getLoginIdAsLong();
            for (TripExpenseDTO expenseDTO : dto.getExpenses()) {
                // 保存费用明细
                TripExpense expense = new TripExpense();
                expense.setTripId(trip.getId());
                expense.setExpenseType(expenseDTO.getExpenseType());
                expense.setAmount(expenseDTO.getAmount());
                expense.setRemark(expenseDTO.getRemark());
                tripExpenseMapper.insert(expense);

                // 保存费用明细的附件
                if (!CollectionUtils.isEmpty(expenseDTO.getAttachments())) {
                    for (AttachmentDTO attachmentDTO : expenseDTO.getAttachments()) {
                        Attachment attachment = new Attachment();
                        attachment.setBusinessId(expense.getId());
                        attachment.setBusinessType("trip_expense");
                        attachment.setFilePath(attachmentDTO.getUrl());
                        attachment.setFileName(attachmentDTO.getFileName());
                        attachment.setUploadUserId(userIds);
                        attachmentMapper.insert(attachment);
                    }
                }
            }
        }

        return trip.getId();
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitApply(BusinessTripDTO dto) {
        // 同一事务内复用草稿及其编号，更新草稿时持有行锁直到流程启动完成。
        Long id = saveDraft(dto);
        BusinessTrip trip = businessTripMapper.selectById(id);
        Long userId = trip.getUserId();
        trip.setStatus(1);

        // 启动工作流（如果失败，事务会自动回滚，不会保存数据）
        try {
            String processKey = "businessTripProcess"; // 出差申请流程定义KEY
            String businessKey = trip.getId().toString();
            String processInstanceId = workflowService.startProcess(processKey, businessKey, userId, trip.getDeptId());

            // 更新流程实例ID
            trip.setProcessInstanceId(processInstanceId);
            businessTripMapper.updateById(trip);
        } catch (Exception e) {
            throw new BusinessException("启动审批流程失败：" + e.getMessage());
        }
    }
    
    @Override
    public IPage<BusinessTripVO> getMyApplyList(Page<BusinessTrip> page, Integer status, String keyword) {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<BusinessTrip> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessTrip::getUserId, userId);
        if (status != null) {
            wrapper.eq(BusinessTrip::getStatus, status);
        }
        if (org.springframework.util.StringUtils.hasText(keyword)) {
            String term = keyword.trim();
            wrapper.and(q -> q.like(BusinessTrip::getApplyNo, term)
                    .or().like(BusinessTrip::getReason, term)
                    .or().like(BusinessTrip::getStartPlace, term)
                    .or().like(BusinessTrip::getDestination, term));
        }
        wrapper.orderByDesc(BusinessTrip::getCreateTime, BusinessTrip::getId);
        
        IPage<BusinessTrip> tripPage = businessTripMapper.selectPage(page, wrapper);
        
        // 转换为VO，填充用户名和部门名
        IPage<BusinessTripVO> voPage = new Page<>(tripPage.getCurrent(), tripPage.getSize(), tripPage.getTotal());
        List<BusinessTripVO> voList = new ArrayList<>();
        
        SysUser applicant = userMapper.selectById(userId);
        var deptIds = tripPage.getRecords().stream().map(BusinessTrip::getDeptId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<Long, String> departments = deptIds.isEmpty() ? java.util.Map.of()
                : sysDeptMapper.selectBatchIds(deptIds).stream()
                        .collect(Collectors.toMap(SysDept::getId, SysDept::getDeptName));
        for (BusinessTrip trip : tripPage.getRecords()) {
            BusinessTripVO vo = new BusinessTripVO();
            BeanUtils.copyProperties(trip, vo);
            if (applicant != null) vo.setUserName(applicant.getRealName());
            if (trip.getDeptId() != null) vo.setDeptName(departments.get(trip.getDeptId()));
            voList.add(vo);
        }

        voPage.setRecords(voList);
        return voPage;
    }
    
    @Override
    public IPage<TaskVO> getTodoList(Page<BusinessTrip> page) {
        return workflowService.getUserTasks(StpUtil.getLoginIdAsLong(),
                (int) page.getCurrent(), (int) page.getSize(), "businessTripProcess");
    }

    @Override
    public IPage<TaskVO> getDoneList(Page<BusinessTrip> page) {
        return workflowService.getUserHistoryTasks(StpUtil.getLoginIdAsLong(),
                (int) page.getCurrent(), (int) page.getSize(), "businessTripProcess");
    }

    @Override
    public BusinessTripVO getDetailWithExpenses(Long id) {
        // 查询出差申请基本信息
        BusinessTrip trip = businessTripMapper.selectById(id);
        if (trip == null) {
            throw new BusinessException("申请不存在");
        }
        
        access.requireReader(trip.getUserId(), trip.getProcessInstanceId());
        BusinessTripVO vo = new BusinessTripVO();
        BeanUtils.copyProperties(trip, vo);
        
        // 查询费用明细
        LambdaQueryWrapper<TripExpense> expenseWrapper = new LambdaQueryWrapper<>();
        expenseWrapper.eq(TripExpense::getTripId, id);
        List<TripExpense> expenses = tripExpenseMapper.selectList(expenseWrapper);
        
        // 转换费用明细为VO并填充附件信息
        List<TripExpenseVO> expenseVOs = new ArrayList<>();
        java.util.Map<Long, List<Attachment>> grouped = expenses.isEmpty() ? java.util.Map.of()
                : attachmentMapper.selectList(new LambdaQueryWrapper<Attachment>()
                        .eq(Attachment::getBusinessType, "trip_expense")
                        .in(Attachment::getBusinessId, expenses.stream().map(TripExpense::getId).toList()))
                    .stream().collect(Collectors.groupingBy(Attachment::getBusinessId));
        for (TripExpense expense : expenses) {
            TripExpenseVO expenseVO = new TripExpenseVO();
            BeanUtils.copyProperties(expense, expenseVO);
            List<Attachment> attachments = grouped.getOrDefault(expense.getId(), List.of());

            // 转换附件为VO
            List<AttachmentVO> attachmentVOs = attachments.stream().map(attachment -> {
                AttachmentVO attachmentVO = new AttachmentVO();
                BeanUtils.copyProperties(attachment, attachmentVO);
                return attachmentVO;
            }).collect(Collectors.toList());
            
            expenseVO.setAttachments(attachmentVOs);
            expenseVOs.add(expenseVO);
        }
        
        vo.setExpenses(expenseVOs);
        
        // 查询申请人信息
        SysUser user = userMapper.selectById(trip.getUserId());
        if (user != null) {
            vo.setUserName(user.getRealName());
        }
        
        // 查询部门信息
        if (trip.getDeptId() != null) {
            SysDept dept = sysDeptMapper.selectById(trip.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
        }

        //查询审批时间
        ApprovalOpinion latest = approvalOpinionMapper.selectOne(new LambdaQueryWrapper<ApprovalOpinion>()
                .eq(ApprovalOpinion::getBusinessId, id)
                .eq(ApprovalOpinion::getBusinessType, "business_trip")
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
            workflowService.completeTask(taskId, opinion, true, "businessTripProcess");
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
            workflowService.completeTask(taskId, opinion, false, "businessTripProcess");
        } catch (Exception e) {
            throw new BusinessException("驳回失败：" + e.getMessage());
        }
    }
    
    @Override
    public List<com.approval.entity.ApprovalOpinion> getApprovalHistory(Long id) {
        BusinessTrip application = businessTripMapper.selectById(id);
        if (application == null) throw new BusinessException("申请不存在");
        access.requireReader(application.getUserId(), application.getProcessInstanceId());
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.approval.entity.ApprovalOpinion> wrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(com.approval.entity.ApprovalOpinion::getBusinessId, id)
               .eq(com.approval.entity.ApprovalOpinion::getBusinessType, "business_trip")
               .orderByAsc(com.approval.entity.ApprovalOpinion::getCreateTime);
        
        return approvalOpinionMapper.selectList(wrapper);
    }
}