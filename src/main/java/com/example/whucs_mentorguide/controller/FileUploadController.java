package com.example.whucs_mentorguide.controller;

import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.UploadedFile;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.UploadedFileMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 真实二进制文件上传：落盘到项目 uploads/ 目录，库内只存元数据。
 * 通过 WebMvcConfig 暴露 /uploads/** 静态访问。
 */
@RestController
public class FileUploadController {

    /** 允许的文件扩展名，防止上传可执行文件 */
    private static final Set<String> ALLOWED = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "txt", "md", "xls", "xlsx",
            "png", "jpg", "jpeg", "gif", "webp", "zip", "py", "java", "json");
    private static final long MAX_SIZE = 10L * 1024 * 1024;

    @Resource private AuthContext authContext;
    @Resource private UploadedFileMapper fileMapper;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping("/files/upload")
    public Result<?> upload(@RequestParam("file") MultipartFile file,
                            @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        if (file == null || file.isEmpty()) throw new BusinessException("400", "请选择要上传的文件");
        if (file.getSize() > MAX_SIZE) throw new BusinessException("400", "文件大小不能超过 10MB");

        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED.contains(ext)) throw new BusinessException("400", "不支持的文件类型：" + ext);

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException("500", "文件保存失败：" + e.getMessage());
        }

        UploadedFile record = new UploadedFile();
        record.setFileName(original);
        record.setStoredName(storedName);
        record.setFilePath("/uploads/" + storedName);
        record.setFileSize(file.getSize());
        record.setContentType(file.getContentType());
        record.setUploaderId(user.getId());
        record.setCreatedAt(LocalDateTime.now());
        fileMapper.insert(record);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", record.getId());
        out.put("fileName", original);
        out.put("url", record.getFilePath());
        out.put("size", record.getFileSize());
        out.put("contentType", record.getContentType());
        return Result.success(out);
    }

    @GetMapping("/files/my")
    public Result<?> myFiles(@RequestHeader(value = "Authorization", required = false) String auth) {
        User user = authContext.requireUser(auth);
        return Result.success(fileMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UploadedFile>()
                        .eq(UploadedFile::getUploaderId, user.getId())
                        .orderByDesc(UploadedFile::getCreatedAt)));
    }
}
