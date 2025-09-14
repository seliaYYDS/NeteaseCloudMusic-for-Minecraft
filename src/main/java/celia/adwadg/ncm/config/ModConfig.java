package celia.adwadg.ncm.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> API_ENDPOINT;
    public static final ForgeConfigSpec.ConfigValue<Integer> CONNECT_TIMEOUT;
    public static final ForgeConfigSpec.ConfigValue<Integer> READ_TIMEOUT;
    public static final ForgeConfigSpec.ConfigValue<Boolean> ENABLE_RETRY;
    public static final ForgeConfigSpec.ConfigValue<Integer> MAX_RETRIES;
    public static final ForgeConfigSpec.ConfigValue<String> PROXY_URL;
    public static final ForgeConfigSpec.ConfigValue<Boolean> ENABLE_AUDIO_CACHE;
    public static final ForgeConfigSpec.ConfigValue<Integer> CACHE_MAX_SIZE_MB;
    public static final ForgeConfigSpec.ConfigValue<Integer> CACHE_EXPIRE_HOURS;

    static {
        BUILDER.push("NeteaseCloudMusicAPI Configuration");

        API_ENDPOINT = BUILDER.comment("网易云音乐API端点地址")
                .define("apiEndpoint", "https://zm.i9mr.com/");

        CONNECT_TIMEOUT = BUILDER.comment("连接超时时间(毫秒)")
                .defineInRange("connectTimeout", 10000, 1000, 30000);

        READ_TIMEOUT = BUILDER.comment("读取超时时间(毫秒)")
                .defineInRange("readTimeout", 15000, 1000, 60000);

        ENABLE_RETRY = BUILDER.comment("是否启用重试机制")
                .define("enableRetry", true);

        MAX_RETRIES = BUILDER.comment("最大重试次数")
                .defineInRange("maxRetries", 3, 1, 10);

        PROXY_URL = BUILDER.comment("代理服务器地址(可选)")
                .define("proxyUrl", "");

        ENABLE_AUDIO_CACHE = BUILDER.comment("是否启用音频缓存功能")
                .define("enableAudioCache", false);

        CACHE_MAX_SIZE_MB = BUILDER.comment("音频缓存最大大小(MB)")
                .defineInRange("cacheMaxSizeMB", 500, 100, 5000);

        CACHE_EXPIRE_HOURS = BUILDER.comment("缓存文件过期时间(小时)")
                .defineInRange("cacheExpireHours", 168, 1, 720);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}