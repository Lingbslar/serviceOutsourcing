package com.ruoyi.system.service.impl;

import java.util.Base64;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.BizLlmModelConfigMapper;
import com.ruoyi.system.domain.BizLlmModelConfig;
import com.ruoyi.system.service.IBizLlmModelConfigService;

/**
 * 大模型接口配置Service业务层处理
 *
 * @author ruoyi
 * @date 2026-04-19
 */
@Service
public class BizLlmModelConfigServiceImpl implements IBizLlmModelConfigService
{
    /**
     * AES 加密密钥 (16字节 = AES-128)
     * 生产环境应从配置文件或环境变量中读取，此处为简化演示
     */
    private static final String AES_KEY = "RuoYi@LlmKey2026";

    private static final String AES_ALGORITHM = "AES";

    /** API Key 脱敏掩码标识，前端传入该值表示"未修改" */
    private static final String MASK_PLACEHOLDER = "******";

    @Autowired
    private BizLlmModelConfigMapper bizLlmModelConfigMapper;

    /**
     * 查询单条配置（返回解密后的 API Key，仅内部使用）
     */
    @Override
    public BizLlmModelConfig selectBizLlmModelConfigByConfigId(Long configId)
    {
        BizLlmModelConfig config = bizLlmModelConfigMapper.selectBizLlmModelConfigByConfigId(configId);
        if (config != null)
        {
            config.setApiKey(decryptApiKey(config.getApiKey()));
        }
        return config;
    }

    /**
     * 查询配置列表（API Key 脱敏，用于前端展示）
     */
    @Override
    public List<BizLlmModelConfig> selectBizLlmModelConfigList(BizLlmModelConfig bizLlmModelConfig)
    {
        List<BizLlmModelConfig> list = bizLlmModelConfigMapper.selectBizLlmModelConfigList(bizLlmModelConfig);
        for (BizLlmModelConfig config : list)
        {
            config.setApiKey(maskApiKey(decryptApiKey(config.getApiKey())));
        }
        return list;
    }

    /**
     * 查询配置列表（API Key 解密后返回明文，仅供内部服务调用，如评测/对话时读取真实Key）
     */
    @Override
    public List<BizLlmModelConfig> selectBizLlmModelConfigListDecrypted(BizLlmModelConfig bizLlmModelConfig)
    {
        List<BizLlmModelConfig> list = bizLlmModelConfigMapper.selectBizLlmModelConfigList(bizLlmModelConfig);
        for (BizLlmModelConfig config : list)
        {
            config.setApiKey(decryptApiKey(config.getApiKey()));
        }
        return list;
    }

    /**
     * 新增大模型接口配置
     */
    @Override
    public int insertBizLlmModelConfig(BizLlmModelConfig bizLlmModelConfig)
    {
        bizLlmModelConfig.setCreateBy(SecurityUtils.getUsername());
        bizLlmModelConfig.setCreateTime(DateUtils.getNowDate());
        // 加密 API Key 后存入数据库
        bizLlmModelConfig.setApiKey(encryptApiKey(bizLlmModelConfig.getApiKey()));

        // 如果设为默认，先重置其他所有配置
        if ("Y".equals(bizLlmModelConfig.getIsDefault()))
        {
            bizLlmModelConfigMapper.resetAllDefault();
        }

        return bizLlmModelConfigMapper.insertBizLlmModelConfig(bizLlmModelConfig);
    }

    /**
     * 修改大模型接口配置
     */
    @Override
    public int updateBizLlmModelConfig(BizLlmModelConfig bizLlmModelConfig)
    {
        bizLlmModelConfig.setUpdateBy(SecurityUtils.getUsername());
        bizLlmModelConfig.setUpdateTime(DateUtils.getNowDate());

        // 判断前端是否修改了 API Key：如果传入的是掩码或空值，则不更新该字段
        String apiKey = bizLlmModelConfig.getApiKey();
        if (apiKey == null || apiKey.isEmpty() || apiKey.contains(MASK_PLACEHOLDER))
        {
            // 前端未修改 API Key，置空以跳过 MyBatis 动态 SQL 的 if 判断
            bizLlmModelConfig.setApiKey(null);
        }
        else
        {
            // 前端提交了新的 API Key，加密后存储
            bizLlmModelConfig.setApiKey(encryptApiKey(apiKey));
        }

        // 如果设为默认，先重置其他所有配置
        if ("Y".equals(bizLlmModelConfig.getIsDefault()))
        {
            bizLlmModelConfigMapper.resetAllDefault();
        }

        return bizLlmModelConfigMapper.updateBizLlmModelConfig(bizLlmModelConfig);
    }

    /**
     * 批量删除大模型接口配置（软删除）
     */
    @Override
    public int deleteBizLlmModelConfigByConfigIds(Long[] configIds)
    {
        return bizLlmModelConfigMapper.deleteBizLlmModelConfigByConfigIds(configIds);
    }

    /**
     * 删除大模型接口配置（软删除）
     */
    @Override
    public int deleteBizLlmModelConfigByConfigId(Long configId)
    {
        return bizLlmModelConfigMapper.deleteBizLlmModelConfigByConfigId(configId);
    }

    // =================== AES 加密/解密工具方法 ===================

    /**
     * 使用 AES 加密 API Key
     */
    private String encryptApiKey(String plainText)
    {
        if (plainText == null || plainText.isEmpty())
        {
            return plainText;
        }
        try
        {
            SecretKeySpec keySpec = new SecretKeySpec(AES_KEY.getBytes("UTF-8"), AES_ALGORITHM);
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(encrypted);
        }
        catch (Exception e)
        {
            throw new RuntimeException("API Key 加密失败", e);
        }
    }

    /**
     * 使用 AES 解密 API Key
     */
    private String decryptApiKey(String encryptedText)
    {
        if (encryptedText == null || encryptedText.isEmpty())
        {
            return encryptedText;
        }
        try
        {
            SecretKeySpec keySpec = new SecretKeySpec(AES_KEY.getBytes("UTF-8"), AES_ALGORITHM);
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            byte[] decoded = Base64.getDecoder().decode(encryptedText);
            byte[] decrypted = cipher.doFinal(decoded);
            return new String(decrypted, "UTF-8");
        }
        catch (Exception e)
        {
            // 如果解密失败（例如旧数据未加密），返回原文
            return encryptedText;
        }
    }

    /**
     * 脱敏 API Key：仅显示前4位和后4位，中间用 ****** 替代
     */
    private String maskApiKey(String apiKey)
    {
        if (apiKey == null || apiKey.length() <= 8)
        {
            return MASK_PLACEHOLDER;
        }
        return apiKey.substring(0, 4) + MASK_PLACEHOLDER + apiKey.substring(apiKey.length() - 4);
    }
}
