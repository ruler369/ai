package org.example.ai.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai")
public class AiChatProperties {

    /**
     * OpenAI 或 DeepSeek 兼容接口的 API Key。
     */
    private String apiKey;

    /**
     * OpenAI 兼容接口地址，例如：
     * OpenAI: https://api.openai.com/v1
     * DeepSeek: https://api.deepseek.com/v1
     */
    private String baseUrl;

    /**
     * 模型名称，例如 gpt-4o-mini 或 deepseek-chat。
     */
    private String modelName;

    /**
     * 上游 AI 请求超时时间（秒）。
     */
    private int requestTimeoutSeconds = 30;

    /**
     * 是否使用系统代理设置（Windows Internet Settings / JVM 默认代理选择器）。
     */
    private boolean useSystemProxy = false;

    /**
     * 显式 HTTPS 代理主机。为空时不启用显式代理。
     */
    private String proxyHost;

    /**
     * 显式 HTTPS 代理端口。为空时不启用显式代理。
     */
    private Integer proxyPort;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public int getRequestTimeoutSeconds() {
        return requestTimeoutSeconds;
    }

    public void setRequestTimeoutSeconds(int requestTimeoutSeconds) {
        this.requestTimeoutSeconds = requestTimeoutSeconds;
    }

    public boolean isUseSystemProxy() {
        return useSystemProxy;
    }

    public void setUseSystemProxy(boolean useSystemProxy) {
        this.useSystemProxy = useSystemProxy;
    }

    public String getProxyHost() {
        return proxyHost;
    }

    public void setProxyHost(String proxyHost) {
        this.proxyHost = proxyHost;
    }

    public Integer getProxyPort() {
        return proxyPort;
    }

    public void setProxyPort(Integer proxyPort) {
        this.proxyPort = proxyPort;
    }
}
