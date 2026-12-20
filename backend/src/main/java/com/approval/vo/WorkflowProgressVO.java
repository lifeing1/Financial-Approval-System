package com.approval.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 申请审批流程进度 VO
 */
@Data
public class WorkflowProgressVO {

    /**
     * 业务ID
     */
    private Long businessId;

    /**
     * 业务类型：business_trip / petty_cash
     */
    private String businessType;

    /**
     * 申请编号
     */
    private String applyNo;

    /**
     * 流程实例ID，草稿未提交时为空
     */
    private String processInstanceId;

    /**
     * 流程定义KEY
     */
    private String processKey;

    /**
     * 流程名称
     */
    private String processName;

    /**
     * 业务状态：0-草稿 1-审批中 2-已通过 3-已驳回 4-已撤回
     */
    private Integer status;

    /**
     * 业务状态文案
     */
    private String statusText;

    /**
     * 是否草稿（未启动流程）
     */
    private Boolean draft;

    /**
     * 当前节点KEY
     */
    private String currentNodeKey;

    /**
     * 当前节点名称
     */
    private String currentNodeName;

    /**
     * 当前待办人ID
     */
    private String currentAssigneeId;

    /**
     * 当前待办人姓名
     */
    private String currentAssigneeName;

    /**
     * 到达当前节点的时间
     */
    private LocalDateTime currentTaskCreateTime;

    /**
     * 完整节点轨迹
     */
    private List<ProgressNode> nodes;

    /**
     * 单个审批节点
     */
    @Data
    public static class ProgressNode {

        /**
         * 节点KEY（与 BPMN userTask id 对应）
         */
        private String nodeKey;

        /**
         * 节点名称
         */
        private String nodeName;

        /**
         * 节点顺序
         */
        private Integer nodeOrder;

        /**
         * 状态：done-已通过 current-审批中 rejected-已驳回 pending-待审批 skipped-已跳过
         */
        private String state;

        /**
         * 审批人ID
         */
        private String assigneeId;

        /**
         * 审批人姓名
         */
        private String assigneeName;

        /**
         * 审批动作：APPROVE / REJECT
         */
        private String action;

        /**
         * 审批意见
         */
        private String opinion;

        /**
         * 到达节点时间
         */
        private LocalDateTime startTime;

        /**
         * 离开节点时间
         */
        private LocalDateTime endTime;
    }
}
