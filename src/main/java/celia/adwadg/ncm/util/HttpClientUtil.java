package celia.adwadg.ncm.util;

import celia.adwadg.ncm.config.ModConfig;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import java.io.IOException;
import java.util.Map;

public class HttpClientUtil {
    private static final Gson GSON = new Gson();
    private static CloseableHttpClient httpClient;

    static {
        RequestConfig config = RequestConfig.custom()
                .setConnectTimeout(ModConfig.CONNECT_TIMEOUT.get())
                .setSocketTimeout(ModConfig.READ_TIMEOUT.get())
                .build();
        
        httpClient = HttpClients.custom()
                .setDefaultRequestConfig(config)
                .build();
    }

    public static JsonObject get(String path, Map<String, String> params) throws IOException {
        String url = buildUrl(path, params);
        HttpGet request = new HttpGet(url);
        return executeRequest(request);
    }

    public static JsonObject post(String path, Map<String, String> params, Object data) throws IOException {
        String url = buildUrl(path, params);
        HttpPost request = new HttpPost(url);
        
        if (data != null) {
            String json = GSON.toJson(data);
            request.setEntity(new StringEntity(json, "UTF-8"));
            request.setHeader("Content-Type", "application/json; charset=UTF-8");
        }
        
        return executeRequest(request);
    }

    private static String buildUrl(String path, Map<String, String> params) {
        StringBuilder urlBuilder = new StringBuilder(ModConfig.API_ENDPOINT.get());
        if (!ModConfig.API_ENDPOINT.get().endsWith("/") && !path.startsWith("/")) {
            urlBuilder.append("/");
        }
        urlBuilder.append(path);

        if (params != null && !params.isEmpty()) {
            urlBuilder.append("?");
            params.forEach((key, value) -> {
                urlBuilder.append(key).append("=").append(value).append("&");
            });
            urlBuilder.deleteCharAt(urlBuilder.length() - 1);
        }

        return urlBuilder.toString();
    }

    private static JsonObject executeRequest(HttpRequestBase request) throws IOException {
        int retries = 0;
        int maxRetries = ModConfig.ENABLE_RETRY.get() ? ModConfig.MAX_RETRIES.get() : 0;

        while (true) {
            try {
                // 检查HTTP客户端是否可用，如果不可用则重新初始化
                if (httpClient == null) {
                    init();
                }
                
                System.out.println("Making API request to: " + request.getURI());
                HttpResponse response = httpClient.execute(request);
                HttpEntity entity = response.getEntity();
                
                if (entity != null) {
                    String result = EntityUtils.toString(entity, "UTF-8");
                    System.out.println("API response: " + result);
                    return GSON.fromJson(result, JsonObject.class);
                }
                
                return new JsonObject();
            } catch (IllegalStateException e) {
                // 连接池关闭异常，重新初始化HTTP客户端
                if (e.getMessage().contains("Connection pool shut down")) {
                    System.out.println("HTTP连接池已关闭，重新初始化...");
                    init();
                    retries++;
                    if (retries > maxRetries) {
                        throw new IOException("HTTP请求失败，重试次数超过限制", e);
                    }
                    continue;
                }
                throw new IOException("HTTP请求失败", e);
            } catch (IOException e) {
                if (retries >= maxRetries) {
                    throw e;
                }
                retries++;
                try {
                    Thread.sleep(1000 * retries);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Request interrupted", e);
                }
            }
        }
    }

    public static void close() throws IOException {
        if (httpClient != null) {
            httpClient.close();
        }
    }

    public static void init() {
        // 总是重新创建HTTP客户端，这是最安全的方式
        try {
            if (httpClient != null) {
                try {
                    httpClient.close();
                } catch (Exception e) {
                    System.out.println("关闭旧HTTP客户端时出错: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.out.println("清理旧HTTP客户端时出错: " + e.getMessage());
        }
        
        // 创建新的HTTP客户端
        RequestConfig config = RequestConfig.custom()
                .setConnectTimeout(ModConfig.CONNECT_TIMEOUT.get())
                .setSocketTimeout(ModConfig.READ_TIMEOUT.get())
                .build();
        
        httpClient = HttpClients.custom()
                .setDefaultRequestConfig(config)
                .build();
        
        System.out.println("HTTP客户端已重新初始化");
    }
}