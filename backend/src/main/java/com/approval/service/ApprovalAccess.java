package com.approval.service;

import cn.dev33.satoken.stp.StpUtil;
import com.approval.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.flowable.engine.HistoryService;
import org.flowable.engine.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ApprovalAccess {
    private final TaskService tasks;
    private final HistoryService history;

    public void requireReader(Long owner, String instanceId) {
        Long user = StpUtil.getLoginIdAsLong();
        if (user.equals(owner) || StpUtil.hasRole("SUPER_ADMIN")) return;
        if (StringUtils.hasText(instanceId)) {
            if (tasks.createTaskQuery().processInstanceId(instanceId)
                    .taskAssignee(user.toString()).count() > 0) return;
            if (history.createHistoricTaskInstanceQuery().processInstanceId(instanceId)
                    .taskAssignee(user.toString()).finished().count() > 0) return;
        }
        throw new BusinessException(403, "无权查看此申请");
    }
}
