package com.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出差费用明细 DTO
 */
@Data
public class TripExpenseDTO {
    
    @NotBlank(message = "费用类型不能为空")
    private String expenseType;
    
    @NotNull(message = "金额不能为空")
    @jakarta.validation.constraints.Digits(integer = 8, fraction = 2, message = "金额最多八位整数、两位小数")
    @jakarta.validation.constraints.PositiveOrZero
    private BigDecimal amount;
    
    private String remark;
    
    /**
     * 附件列表（包含文件名和URL）
     */
    @jakarta.validation.constraints.Size(max = 3, message = "每项费用最多三个附件")
    private List<@NotNull @jakarta.validation.Valid AttachmentDTO> attachments;
}
