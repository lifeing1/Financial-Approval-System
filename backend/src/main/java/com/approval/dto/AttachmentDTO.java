package com.approval.dto;

import lombok.Data;

/**
 * 附件 DTO
 */
@Data
public class AttachmentDTO {
    
    /**
     * 文件名（原始文件名）
     */
    @jakarta.validation.constraints.NotBlank
    @jakarta.validation.constraints.Size(max = 200)
    private String fileName;
    
    /**
     * 文件URL（OSS存储路径）
     */
    @jakarta.validation.constraints.NotBlank
    @jakarta.validation.constraints.Size(max = 500)
    @jakarta.validation.constraints.Pattern(regexp = "https?://[^\\s]+", message = "附件地址无效")
    private String url;
}
