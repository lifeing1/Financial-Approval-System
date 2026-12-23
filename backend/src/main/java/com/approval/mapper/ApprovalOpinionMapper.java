package com.approval.mapper;

import com.approval.entity.ApprovalOpinion;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.approval.vo.EfficiencyRow;
import java.time.LocalDate;
import java.util.List;

/**
 * 审批意见 Mapper
 */
@Mapper
public interface ApprovalOpinionMapper extends BaseMapper<ApprovalOpinion> {
    @Select("""
            SELECT DATE_FORMAT(t.END_TIME_, '%Y-%m-%d') AS day,
                   o.business_type AS businessType, t.NAME_ AS nodeName,
                   COUNT(*) AS completed, SUM(t.DURATION_) AS durationMs,
                   SUM(t.DURATION_ <= 86400000) AS withinDay,
                   SUM(UPPER(o.action) = 'REJECT') AS rejected
            FROM ACT_HI_TASKINST t
            JOIN biz_approval_opinion o ON o.task_id = t.ID_
            LEFT JOIN biz_business_trip b ON o.business_type = 'business_trip' AND b.id = o.business_id
            LEFT JOIN biz_petty_cash c ON o.business_type = 'petty_cash' AND c.id = o.business_id
            WHERE t.END_TIME_ >= #{start} AND t.END_TIME_ < #{until}
              AND t.DURATION_ >= 0 AND UPPER(o.action) IN ('APPROVE','REJECT')
              AND COALESCE(b.deleted, c.deleted) = 0
              AND (#{deptId} IS NULL OR COALESCE(b.dept_id, c.dept_id) = #{deptId})
            GROUP BY DATE_FORMAT(t.END_TIME_, '%Y-%m-%d'), o.business_type, t.NAME_
            ORDER BY day
            """)
    List<EfficiencyRow> efficiency(@Param("start") LocalDate start, @Param("until") LocalDate until,
                                   @Param("deptId") Long deptId);
}
