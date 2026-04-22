package org.example.ai.chat.config;

import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import org.example.ai.chat.service.ResearchAssistant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Configuration
@EnableConfigurationProperties(AiChatProperties.class)
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    public StreamingChatModel streamingChatModel(AiChatProperties properties) {
        logEffectiveConfig(properties);
        return OpenAiStreamingChatModel.builder()
                .httpClientBuilder(buildHttpClientBuilder(properties))
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .modelName(properties.getModelName())
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .build();
    }

    @Bean
    public ChatModel chatModel(AiChatProperties properties) {
        return OpenAiChatModel.builder()
                .httpClientBuilder(buildHttpClientBuilder(properties))
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .modelName(properties.getModelName())
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .build();
    }

    @Bean
    public ResearchAssistant researchAssistant(StreamingChatModel streamingChatModel) {
        return AiServices.builder(ResearchAssistant.class)
                .streamingChatModel(streamingChatModel)
                .build();
    }

    private void logEffectiveConfig(AiChatProperties properties) {
        log.info("AI config loaded. baseUrl={}, modelName={}, apiKey={}, proxy={}",
                properties.getBaseUrl(),
                properties.getModelName(),
                maskApiKey(properties.getApiKey()),
                describeProxy(properties));
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "<empty>";
        }
        if (apiKey.length() <= 10) {
            return "***";
        }
        return apiKey.substring(0, 6) + "..." + apiKey.substring(apiKey.length() - 4);
    }

    private JdkHttpClientBuilder buildHttpClientBuilder(AiChatProperties properties) {
        HttpClient.Builder builder = HttpClient.newBuilder();

        if (StringUtils.hasText(properties.getProxyHost()) && properties.getProxyPort() != null) {
            InetSocketAddress proxyAddress = new InetSocketAddress(properties.getProxyHost(), properties.getProxyPort());
            builder.proxy(ProxySelector.of(proxyAddress));
            return new JdkHttpClientBuilder().httpClientBuilder(builder);
        }

        if (properties.isUseSystemProxy()) {
            builder.proxy(ProxySelector.getDefault());
            return new JdkHttpClientBuilder().httpClientBuilder(builder);
        }

        builder.proxy(new DirectProxySelector());
        return new JdkHttpClientBuilder().httpClientBuilder(builder);
    }

    private String describeProxy(AiChatProperties properties) {
        if (StringUtils.hasText(properties.getProxyHost()) && properties.getProxyPort() != null) {
            return "manual(" + properties.getProxyHost() + ":" + properties.getProxyPort() + ")";
        }
        if (properties.isUseSystemProxy()) {
            return "system";
        }
        return "direct";
    }

    private static final class DirectProxySelector extends ProxySelector {

        @Override
        public List<Proxy> select(URI uri) {
            return List.of(Proxy.NO_PROXY);
        }

        @Override
        public void connectFailed(URI uri, java.net.SocketAddress sa, IOException ioe) {
        }
    }
}
