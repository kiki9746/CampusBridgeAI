package com.example.whucs_mentorguide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 上传文件元数据：二进制落盘，库内只存路径与属性 */
@Data
@TableName("uploaded_files")
public class UploadedFile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fileName;
    private String storedName;
    private String filePath;
    private Long fileSize;
    private String contentType;
    private Integer uploaderId;
    private LocalDateTime createdAt;
}
