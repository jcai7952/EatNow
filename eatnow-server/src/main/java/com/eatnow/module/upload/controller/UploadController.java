package com.eatnow.module.upload.controller;

import com.eatnow.common.Result;
import com.eatnow.module.upload.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "上传图片（任一登录身份），返回 {url}")
    @PostMapping("/image")
    public Result<Map<String, String>> image(@RequestPart("file") MultipartFile file) {
        return Result.ok(Map.of("url", fileStorageService.storeImage(file)));
    }
}
