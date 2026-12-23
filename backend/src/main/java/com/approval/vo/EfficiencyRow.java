package com.approval.vo;

import lombok.Data;

/** 按完成日期、业务、节点汇总。保留总耗时，便于前端计算加权平均值。 */
@Data
public class EfficiencyRow {
    private String day;
    private String businessType;
    private String nodeName;
    private long completed;
    private long durationMs;
    private long withinDay;
    private long rejected;
}
