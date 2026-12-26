package com.master.chat.framework.util;

import com.master.chat.common.config.dto.ExtraInfoDTO;
import com.master.chat.common.constant.StringPoolConstant;
import com.master.chat.common.enums.OssEnum;
import com.master.chat.common.exception.UpdateFailedException;
import com.master.chat.framework.util.file.FileInfo;
import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileStorageProperties;
import org.dromara.x.file.storage.core.FileStorageProperties.AliyunOssConfig;
import org.dromara.x.file.storage.core.FileStorageProperties.TencentCosConfig;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.FileStorageServiceBuilder;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 云存储上传工具类
 * 基于 x-file-storage 统一阿里云 OSS / 腾讯云 COS 等存储平台，
 * 存储配置仍由系统参数（ExtraInfoDTO）动态提供，按配置缓存 FileStorageService 实例
 *
 * @author: Yang
 * @date: 2023/01/31
 * @version: 2.0.0
 * https://chatmaster.top
 * Copyright Ⓒ 2023 熊扬软件开发工作室 Limited All rights reserved.
 */
@Slf4j
public class FileStorageUtil {

    /**
     * 存储平台标识
     */
    private static final String PLATFORM_ALIYUN_OSS = "aliyun-oss";
    private static final String PLATFORM_TENCENT_COS = "tencent-cos";

    /**
     * FileStorageService 缓存，key 为存储配置
     */
    private static final Map<String, FileStorageService> SERVICE_CACHE = new ConcurrentHashMap<>();

    /**
     * 上传文件到系统配置的云存储
     *
     * @param ossInfo  云存储配置
     * @param file     上传的文件
     * @param pathName 上传到存储上的路径，例如 default/
     * @return 文件信息
     */
    public static FileInfo upload(ExtraInfoDTO ossInfo, MultipartFile file, String pathName) {
        if (ossInfo == null || file == null) {
            throw new UpdateFailedException();
        }
        String originalFilename = file.getOriginalFilename();
        try (InputStream inputStream = file.getInputStream()) {
            FileStorageService service = getFileStorageService(ossInfo);
            org.dromara.x.file.storage.core.FileInfo upload = service
                    .of(inputStream, originalFilename, file.getContentType(), file.getSize())
                    .setPath(normalizePath(pathName))
                    .upload();
            if (upload == null || upload.getUrl() == null) {
                log.error("文件上传失败 fileName={}", originalFilename);
                throw new UpdateFailedException();
            }
            return new FileInfo(originalFilename, upload.getUrl(), file.getSize());
        } catch (UpdateFailedException e) {
            throw e;
        } catch (Exception e) {
            log.error("文件上传失败 fileName={}", originalFilename, e);
            throw new UpdateFailedException();
        }
    }

    /**
     * 获取（或创建）对应配置的 FileStorageService
     */
    private static FileStorageService getFileStorageService(ExtraInfoDTO ossInfo) {
        String cacheKey = ossInfo.getOssType() + "|" + ossInfo.getEndpoint() + "|" + ossInfo.getBucketName()
                + "|" + ossInfo.getOssKeyId() + "|" + Integer.toHexString(String.valueOf(ossInfo.getOssKeySecret()).hashCode());
        return SERVICE_CACHE.computeIfAbsent(cacheKey, key -> createFileStorageService(ossInfo));
    }

    /**
     * 根据系统配置创建 FileStorageService
     */
    private static FileStorageService createFileStorageService(ExtraInfoDTO ossInfo) {
        FileStorageProperties properties = new FileStorageProperties();
        if (OssEnum.ALI.getValue().equals(ossInfo.getOssType())) {
            String endPoint = String.format("oss-%s.aliyuncs.com", ossInfo.getEndpoint());
            AliyunOssConfig config = new AliyunOssConfig();
            config.setPlatform(PLATFORM_ALIYUN_OSS);
            config.setEndPoint(endPoint);
            config.setBucketName(ossInfo.getBucketName());
            config.setAccessKey(ossInfo.getOssKeyId());
            config.setSecretKey(ossInfo.getOssKeySecret());
            config.setDomain(StringPoolConstant.HTTPS + ossInfo.getBucketName() + StringPoolConstant.DOT + endPoint + StringPoolConstant.SLASH);
            properties.setDefaultPlatform(PLATFORM_ALIYUN_OSS);
            properties.setAliyunOss(Collections.singletonList(config));
        } else if (OssEnum.TECENT.getValue().equals(ossInfo.getOssType())) {
            String region = ossInfo.getEndpoint();
            TencentCosConfig config = new TencentCosConfig();
            config.setPlatform(PLATFORM_TENCENT_COS);
            config.setRegion(region);
            config.setBucketName(ossInfo.getBucketName());
            config.setSecretId(ossInfo.getOssKeyId());
            config.setSecretKey(ossInfo.getOssKeySecret());
            config.setDomain(StringPoolConstant.HTTPS + ossInfo.getBucketName() + ".cos." + region + ".myqcloud.com/");
            properties.setDefaultPlatform(PLATFORM_TENCENT_COS);
            properties.setTencentCos(Collections.singletonList(config));
        } else {
            throw new UpdateFailedException();
        }
        return FileStorageServiceBuilder.create(properties)
                .setDefaultFileRecorder()
                .setDefaultTikaFactory()
                .setTikaContentTypeDetect()
                .addAllFileWrapperAdapter()
                .build();
    }

    /**
     * 规范化路径：去掉开头的 /，保证以 / 结尾
     */
    private static String normalizePath(String pathName) {
        if (pathName == null || pathName.isEmpty()) {
            return "";
        }
        if (pathName.startsWith(StringPoolConstant.SLASH)) {
            pathName = pathName.substring(1);
        }
        if (!pathName.endsWith(StringPoolConstant.SLASH)) {
            pathName = pathName + StringPoolConstant.SLASH;
        }
        return pathName;
    }

}
