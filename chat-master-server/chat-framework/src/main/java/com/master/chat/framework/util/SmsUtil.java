package com.master.chat.framework.util;

import com.master.chat.common.config.dto.ExtraInfoDTO;
import com.master.chat.common.enums.SmsEnum;
import com.master.chat.framework.validator.ValidatorUtil;
import lombok.extern.slf4j.Slf4j;
import org.dromara.sms4j.aliyun.config.AlibabaConfig;
import org.dromara.sms4j.api.SmsBlend;
import org.dromara.sms4j.api.entity.SmsResponse;
import org.dromara.sms4j.core.factory.SmsFactory;
import org.dromara.sms4j.tencent.config.TencentConfig;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 短信发送工具类
 * 基于 SMS4J 统一阿里云 / 腾讯云短信，配置由系统参数（ExtraInfoDTO）动态提供
 *
 * @author: Yang
 * @date: 2023/01/31
 * @version: 2.0.0
 * https://chatmaster.top
 * Copyright Ⓒ 2023 熊扬软件开发工作室 Limited All rights reserved.
 */
@Slf4j
public class SmsUtil {

    /**
     * 短信配置ID（同一配置ID重复注册会覆盖旧实例）
     */
    private static final String CONFIG_ID_ALI = "chat-master-aliyun";
    private static final String CONFIG_ID_TENCENT = "chat-master-tencent";

    /**
     * 发送短信
     *
     * @param smsInfo    短信配置
     * @param tel        手机号
     * @param templateId 短信模板
     * @param params     模板参数（如 code）
     * @return 是否发送成功
     */
    public static boolean sendSms(ExtraInfoDTO smsInfo, String tel, String templateId, Map<String, String> params) {
        if (smsInfo == null || ValidatorUtil.isNull(templateId)) {
            log.error("短信配置或模板为空，发送失败 tel={}", tel);
            return false;
        }
        LinkedHashMap<String, String> paramMap = new LinkedHashMap<>();
        if (params != null) {
            paramMap.putAll(params);
        }
        String configId;
        if (SmsEnum.ALI.getValue().equals(smsInfo.getSmsType())) {
            AlibabaConfig config = new AlibabaConfig();
            config.setConfigId(CONFIG_ID_ALI);
            config.setAccessKeyId(smsInfo.getSmsKeyId());
            config.setAccessKeySecret(smsInfo.getSmsKeySecret());
            config.setSignature(smsInfo.getSmsSign());
            config.setTemplateId(templateId);
            if (ValidatorUtil.isNotNull(smsInfo.getSmsRegionId())) {
                config.setRegionId(smsInfo.getSmsRegionId());
            }
            SmsFactory.createSmsBlend(config);
            configId = CONFIG_ID_ALI;
        } else if (SmsEnum.TECENT.getValue().equals(smsInfo.getSmsType())) {
            TencentConfig config = new TencentConfig();
            config.setConfigId(CONFIG_ID_TENCENT);
            config.setAccessKeyId(smsInfo.getSmsKeyId());
            config.setAccessKeySecret(smsInfo.getSmsKeySecret());
            config.setSdkAppId(smsInfo.getSmsAppId());
            config.setSignature(smsInfo.getSmsSign());
            config.setTemplateId(templateId);
            if (ValidatorUtil.isNotNull(smsInfo.getSmsRegionId())) {
                config.setTerritory(smsInfo.getSmsRegionId());
            }
            SmsFactory.createSmsBlend(config);
            configId = CONFIG_ID_TENCENT;
        } else {
            log.error("未知的短信方式，发送失败 tel={}", tel);
            return false;
        }
        try {
            SmsBlend smsBlend = SmsFactory.getSmsBlend(configId);
            SmsResponse response = smsBlend.sendMessage(tel, templateId, paramMap);
            if (response != null && response.isSuccess()) {
                log.info("{}短信发送成功！", tel);
                return true;
            }
            log.error("{}短信发送失败！{}", tel, response == null ? "" : response.getData());
            return false;
        } catch (Exception e) {
            log.error("发送短信异常 tel={}", tel, e);
            return false;
        }
    }

}
