package com.yu.petrescue.config.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;
import java.util.Map;

@Configuration
@EnableCaching
@RequiredArgsConstructor
public class RedisConfig {
    private final RedisConnectionFactory connectionFactory;

    // ================= 1. RedisTemplate 配置（供手动操作） =================
    @Bean("redisTemplate")
    public RedisTemplate<String, Object> redisTemplate() {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // Key 用 String 序列化
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());

        // Value 用 JSON 序列化（与 CacheManager 保持一致）
        template.setValueSerializer(RedisSerializer.json());
        template.setHashValueSerializer(RedisSerializer.json());

        template.afterPropertiesSet();
        return template;
    }

    // ================= 2. Spring CacheManager 配置（供 @Cacheable） =================
    @Bean
    public RedisCacheManager cacheManager() {
        // 1. 官方推荐序列化器（Spring Data Redis 3.4+）
        RedisSerializer<Object> jsonSerializer = RedisSerializer.json();

        // 2. 默认配置（链式调用，返回新实例）
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer)
                );

        // 3. 按业务域覆盖 TTL
        Map<String, RedisCacheConfiguration> configs = Map.of(
                // 鉴权域：30分钟
                "auth", defaultConfig.entryTtl(Duration.ofMinutes(30)),
                // 用户/机构域：30分钟
                "user", defaultConfig.entryTtl(Duration.ofMinutes(30)),
                "org", defaultConfig.entryTtl(Duration.ofMinutes(30)),
                // 核心业务域：5~10分钟
                "animal", defaultConfig.entryTtl(Duration.ofMinutes(10)),
                "adoption", defaultConfig.entryTtl(Duration.ofMinutes(5)),
                "event", defaultConfig.entryTtl(Duration.ofMinutes(5)),
                // 辅助业务域
                "donation", defaultConfig.entryTtl(Duration.ofMinutes(30)),
                "volunteer", defaultConfig.entryTtl(Duration.ofMinutes(10)),
                "recommend", defaultConfig.entryTtl(Duration.ofHours(1)),
                // 字典域：2小时
                "dict", defaultConfig.entryTtl(Duration.ofHours(2))
        );

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(configs)
                .transactionAware()  // 支持 @Transactional 提交后再写缓存
                .build();
    }
}
