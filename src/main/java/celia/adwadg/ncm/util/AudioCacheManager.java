package celia.adwadg.ncm.util;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class AudioCacheManager {
    private static final String CACHE_DIR = "ncm_cache";
    private static final String META_FILE = "cache_meta.json";
    private static final Gson GSON = new Gson();
    
    private final Path cacheDirectory;
    private final Path metaFilePath;
    private final Map<String, CacheMetaInfo> cacheMeta;
    private final long maxCacheSize;
    private final long cacheExpireTime;
    
    public AudioCacheManager(long maxCacheSizeMB, long cacheExpireHours) {
        this.maxCacheSize = maxCacheSizeMB * 1024 * 1024; // 转换为字节
        this.cacheExpireTime = TimeUnit.HOURS.toMillis(cacheExpireHours);
        
        // 创建缓存目录
        this.cacheDirectory = Paths.get(".", CACHE_DIR);
        try {
            Files.createDirectories(cacheDirectory);
        } catch (IOException e) {
            System.err.println("无法创建缓存目录: " + e.getMessage());
        }
        
        this.metaFilePath = cacheDirectory.resolve(META_FILE);
        this.cacheMeta = new ConcurrentHashMap<>();
        
        loadCacheMeta();
        cleanupExpiredCache();
    }
    
    private void loadCacheMeta() {
        if (Files.exists(metaFilePath)) {
            try (Reader reader = Files.newBufferedReader(metaFilePath)) {
                JsonObject metaJson = GSON.fromJson(reader, JsonObject.class);
                for (String key : metaJson.keySet()) {
                    JsonObject metaInfo = metaJson.getAsJsonObject(key);
                    cacheMeta.put(key, new CacheMetaInfo(
                        metaInfo.get("size").getAsLong(),
                        metaInfo.get("lastAccess").getAsLong(),
                        metaInfo.get("createTime").getAsLong()
                    ));
                }
            } catch (IOException e) {
                System.err.println("加载缓存元数据失败: " + e.getMessage());
            }
        }
    }
    
    private void saveCacheMeta() {
        try (Writer writer = Files.newBufferedWriter(metaFilePath)) {
            JsonObject metaJson = new JsonObject();
            for (Map.Entry<String, CacheMetaInfo> entry : cacheMeta.entrySet()) {
                JsonObject metaInfo = new JsonObject();
                metaInfo.addProperty("size", entry.getValue().size);
                metaInfo.addProperty("lastAccess", entry.getValue().lastAccess);
                metaInfo.addProperty("createTime", entry.getValue().createTime);
                metaJson.add(entry.getKey(), metaInfo);
            }
            GSON.toJson(metaJson, writer);
        } catch (IOException e) {
            System.err.println("保存缓存元数据失败: " + e.getMessage());
        }
    }
    
    public boolean isCached(String cacheKey) {
        Path cacheFile = getCacheFilePath(cacheKey);
        return Files.exists(cacheFile) && !isExpired(cacheKey);
    }
    
    public InputStream getCachedAudio(String cacheKey) throws IOException {
        if (!isCached(cacheKey)) {
            return null;
        }
        
        // 更新最后访问时间
        CacheMetaInfo metaInfo = cacheMeta.get(cacheKey);
        if (metaInfo != null) {
            metaInfo.lastAccess = System.currentTimeMillis();
            saveCacheMeta();
        }
        
        return Files.newInputStream(getCacheFilePath(cacheKey));
    }
    
    public void cacheAudio(String cacheKey, InputStream audioStream, long contentLength) throws IOException {
        Path cacheFile = getCacheFilePath(cacheKey);
        
        // 检查缓存空间
        ensureCacheSpace(contentLength);
        
        // 写入缓存文件
        try (OutputStream out = Files.newOutputStream(cacheFile)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytes = 0;
            
            while ((bytesRead = audioStream.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            
            // 更新元数据
            long currentTime = System.currentTimeMillis();
            cacheMeta.put(cacheKey, new CacheMetaInfo(totalBytes, currentTime, currentTime));
            saveCacheMeta();
        }
    }
    
    private void ensureCacheSpace(long requiredSpace) throws IOException {
        final long[] currentSize = {getCurrentCacheSize()};
        
        if (currentSize[0] + requiredSpace > maxCacheSize) {
            // 按LRU顺序删除最旧的缓存文件
            cacheMeta.entrySet().stream()
                .sorted((e1, e2) -> Long.compare(e1.getValue().lastAccess, e2.getValue().lastAccess))
                .forEachOrdered(entry -> {
                    if (currentSize[0] + requiredSpace > maxCacheSize) {
                        try {
                            Files.deleteIfExists(getCacheFilePath(entry.getKey()));
                            cacheMeta.remove(entry.getKey());
                            currentSize[0] -= entry.getValue().size;
                        } catch (IOException e) {
                            System.err.println("删除缓存文件失败: " + e.getMessage());
                        }
                    }
                });
            
            saveCacheMeta();
        }
    }
    
    private long getCurrentCacheSize() {
        return cacheMeta.values().stream()
            .mapToLong(meta -> meta.size)
            .sum();
    }
    
    private boolean isExpired(String cacheKey) {
        CacheMetaInfo metaInfo = cacheMeta.get(cacheKey);
        if (metaInfo == null) {
            return true;
        }
        return System.currentTimeMillis() - metaInfo.createTime > cacheExpireTime;
    }
    
    public void cleanupExpiredCache() {
        cacheMeta.entrySet().removeIf(entry -> {
            if (isExpired(entry.getKey())) {
                try {
                    Files.deleteIfExists(getCacheFilePath(entry.getKey()));
                    return true;
                } catch (IOException e) {
                    System.err.println("删除过期缓存文件失败: " + e.getMessage());
                    return false;
                }
            }
            return false;
        });
        saveCacheMeta();
    }
    
    public void clearCache() {
        try {
            Files.walk(cacheDirectory)
                .filter(path -> !path.equals(cacheDirectory) && !path.equals(metaFilePath))
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException e) {
                        System.err.println("删除缓存文件失败: " + e.getMessage());
                    }
                });
            cacheMeta.clear();
            saveCacheMeta();
        } catch (IOException e) {
            System.err.println("清理缓存失败: " + e.getMessage());
        }
    }
    
    public JsonObject getCacheStatus() {
        JsonObject status = new JsonObject();
        status.addProperty("enabled", true);
        status.addProperty("totalFiles", cacheMeta.size());
        status.addProperty("totalSizeMB", getCurrentCacheSize() / (1024 * 1024));
        status.addProperty("maxSizeMB", maxCacheSize / (1024 * 1024));
        status.addProperty("expireHours", TimeUnit.MILLISECONDS.toHours(cacheExpireTime));
        
        // 添加内存使用信息
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        long maxMemory = runtime.maxMemory();
        status.addProperty("usedMemoryMB", usedMemory / (1024 * 1024));
        status.addProperty("maxMemoryMB", maxMemory / (1024 * 1024));
        status.addProperty("memoryUsagePercent", (int) ((usedMemory * 100) / maxMemory));
        
        return status;
    }
    
    private Path getCacheFilePath(String cacheKey) {
        return cacheDirectory.resolve(cacheKey + ".mp3");
    }
    
    private static class CacheMetaInfo {
        long size;
        long lastAccess;
        long createTime;
        
        CacheMetaInfo(long size, long lastAccess, long createTime) {
            this.size = size;
            this.lastAccess = lastAccess;
            this.createTime = createTime;
        }
    }
    
    public static String generateCacheKey(long songId, int bitrate) {
        return "song_" + songId + "_" + bitrate;
    }
}