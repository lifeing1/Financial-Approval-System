package com.approval.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.approval.common.exception.BusinessException;
import com.approval.entity.Attachment;
import com.approval.mapper.AttachmentMapper;
import com.approval.mapper.TripExpenseMapper;
import com.approval.mapper.BusinessTripMapper;
import com.approval.mapper.PettyCashMapper;
import com.approval.service.ApprovalAccess;
import com.approval.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 文件服务实现
 */
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {
    
    private final AttachmentMapper attachmentMapper;
    private final TripExpenseMapper expenses;
    private final BusinessTripMapper trips;
    private final PettyCashMapper cash;
    private final ApprovalAccess access;

    private void checkApplication(String type, Long id, boolean write) {
        Long owner;
        Integer status;
        String instance;
        if ("petty_cash".equals(type)) {
            var application = cash.selectById(id);
            if (application == null) throw new BusinessException("申请不存在");
            owner = application.getUserId();
            status = application.getStatus();
            instance = application.getProcessInstanceId();
        } else {
            if ("trip_expense".equals(type)) {
                var expense = expenses.selectById(id);
                if (expense == null) throw new BusinessException("费用不存在");
                id = expense.getTripId();
            } else if (!"business_trip".equals(type)) {
                throw new BusinessException("不支持的附件类型");
            }
            var application = trips.selectById(id);
            if (application == null) throw new BusinessException("申请不存在");
            owner = application.getUserId();
            status = application.getStatus();
            instance = application.getProcessInstanceId();
        }
        if (!write) access.requireReader(owner, instance);
        else if (!java.util.Objects.equals(owner, StpUtil.getLoginIdAsLong()) || !Integer.valueOf(0).equals(status)) {
            throw new BusinessException(403, "仅可修改本人草稿的附件");
        }
    }

    private Path localPath(Attachment attachment) {
        Path root = Paths.get(uploadPath).toAbsolutePath().normalize();
        String name = attachment.getFilePath();
        if (name == null || !name.matches("[0-9]{4}/[0-9]{2}/[0-9]{2}/[a-f0-9-]{36}[.][a-z]+")) {
            throw new BusinessException("非本地上传文件");
        }
        return root.resolve(name);
    }
    
    @Value("${file.upload-path}")
    private String uploadPath;
    
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
            ".doc", ".docx", ".pdf", ".png", ".jpg", ".jpeg"
    );
    
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    
    @Override
    public String uploadFile(MultipartFile file, String businessType, Long businessId) {
        checkApplication(businessType, businessId, true);
        if (file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        
        // 检查文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("文件大小不能超过10MB");
        }
        
        // 检查文件类型
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) throw new BusinessException("缺少文件后缀");
        String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("不支持的文件格式，仅支持：doc、docx、pdf、png、jpg");
        }
        
        try {
            // 创建日期目录
            String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String dirPath = uploadPath + File.separator + dateDir;
            File dir = new File(dirPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            // 生成新文件名
            String newFilename = UUID.randomUUID().toString() + extension;
            String filePath = dateDir + File.separator + newFilename;
            String fullPath = uploadPath + File.separator + filePath;
            
            // 保存文件
            Path path = Paths.get(fullPath);
            Files.copy(file.getInputStream(), path);
            
            // 保存文件信息到数据库
            Attachment attachment = new Attachment();
            attachment.setBusinessId(businessId);
            attachment.setBusinessType(businessType);
            attachment.setFileName(originalFilename);
            attachment.setFilePath(filePath);
            attachment.setFileSize(file.getSize());
            attachment.setFileType(extension);
            attachment.setUploadUserId(StpUtil.getLoginIdAsLong());
            
            attachmentMapper.insert(attachment);
            
            return filePath;
        } catch (IOException e) {
            throw new BusinessException("文件上传失败：" + e.getMessage());
        }
    }
    
    @Override
    public void deleteFile(Long id) {
        Attachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw new BusinessException("文件不存在");
        }
        
        checkApplication(attachment.getBusinessType(), attachment.getBusinessId(), true);
        File file = localPath(attachment).toFile();
        if (file.exists()) {
            file.delete();
        }
        
        // 删除数据库记录
        attachmentMapper.deleteById(id);
    }
    
    @Override
    public String getFilePath(Long id) {
        Attachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw new BusinessException("文件不存在");
        }
        checkApplication(attachment.getBusinessType(), attachment.getBusinessId(), false);
        return localPath(attachment).toString();
    }
}
