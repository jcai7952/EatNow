package com.eatnow.module.upload.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.eatnow.common.BusinessException;
import com.eatnow.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;

/** 本地磁盘存储：{upload-dir}/yyyyMM/uuid.ext，访问路径 /upload/yyyyMM/uuid.ext */
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");

    private final AppProperties appProperties;

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择文件");
        }
        String ext = FileUtil.extName(file.getOriginalFilename());
        ext = StrUtil.isBlank(ext) ? "png" : ext.toLowerCase();
        if (!IMAGE_EXT.contains(ext)) {
            throw new BusinessException("仅支持图片格式：" + String.join("/", IMAGE_EXT));
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String filename = IdUtil.fastSimpleUUID() + "." + ext;
        Path dir = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize().resolve(month);
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new BusinessException("文件保存失败：" + e.getMessage());
        }
        return "/upload/" + month + "/" + filename;
    }
}
