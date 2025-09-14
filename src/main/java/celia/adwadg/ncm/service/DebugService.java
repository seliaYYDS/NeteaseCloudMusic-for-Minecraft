package celia.adwadg.ncm.service;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import com.google.gson.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class DebugService {
    
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static boolean debugMode = false;
    
    public static JsonObject testApiCall(String apiPath, Map<String, String> params) throws IOException {
        // 使用模组中现有的服务进行测试
        JsonObject result = null;
        
        try {
            // 根据API路径选择相应的服务方法
            switch (apiPath) {
                case "cloudsearch":
                    String keywords = params.get("keywords");
                    int limit = Integer.parseInt(params.get("limit"));
                    int type = Integer.parseInt(params.get("type"));
                    result = NeteaseCloudMusicAPI.getMusicService().search(keywords, limit, 0, type);
                    break;
                case "song/detail":
                    long songId = Long.parseLong(params.get("ids"));
                    result = NeteaseCloudMusicAPI.getMusicService().getSongDetail(songId);
                    break;
                case "song/url":
                    long urlSongId = Long.parseLong(params.get("id"));
                    int br = Integer.parseInt(params.get("br"));
                    result = NeteaseCloudMusicAPI.getMusicService().getSongUrl(urlSongId, br);
                    break;
                case "playlist/detail":
                    // PlaylistService 没有 getPlaylistDetail 方法，使用其他方法测试
                    throw new IOException("PlaylistService.getPlaylistDetail 方法不存在");
                default:
                    throw new IOException("不支持的API路径: " + apiPath);
            }
            
            if (debugMode) {
                System.out.println("=== API调试信息 ===");
                System.out.println("API路径: " + apiPath);
                System.out.println("请求参数: " + params);
                System.out.println("响应结果:");
                System.out.println(gson.toJson(result));
                System.out.println("===================");
            }
            
        } catch (Exception e) {
            System.err.println("API测试调用失败: " + e.getMessage());
            throw new IOException("API测试调用失败", e);
        }
        
        return result;
    }
    
    public static String getApiResponseStructure(String apiPath, Map<String, String> params) throws IOException {
        JsonObject result = testApiCall(apiPath, params);
        return analyzeJsonStructure(result, "");
    }
    
    public static String analyzeJsonStructure(JsonElement element, String indent) {
        StringBuilder structure = new StringBuilder();
        
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            structure.append(indent).append("Object: {\n");
            
            for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                structure.append(indent).append("  ").append(entry.getKey()).append(": ");
                structure.append(analyzeJsonStructure(entry.getValue(), indent + "  ").trim());
                structure.append(",\n");
            }
            
            if (!obj.entrySet().isEmpty()) {
                structure.setLength(structure.length() - 2); // 移除最后的逗号和换行
                structure.append("\n");
            }
            structure.append(indent).append("}");
            
        } else if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            structure.append(indent).append("Array: [\n");
            
            if (!array.isEmpty()) {
                // 分析第一个元素的结构作为数组元素类型
                structure.append(analyzeJsonStructure(array.get(0), indent + "  ")).append("\n");
                structure.append(indent).append("]");
            } else {
                structure.append(indent).append("  (empty array)\n");
                structure.append(indent).append("]");
            }
            
        } else if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isString()) {
                structure.append("String: \"").append(primitive.getAsString()).append("\"");
            } else if (primitive.isNumber()) {
                structure.append("Number: ").append(primitive.getAsNumber());
            } else if (primitive.isBoolean()) {
                structure.append("Boolean: ").append(primitive.getAsBoolean());
            }
            
        } else if (element.isJsonNull()) {
            structure.append("null");
        }
        
        return structure.toString();
    }
    
    public static void sendDebugInfo(ServerPlayer player, String message) {
        if (player != null) {
            player.sendSystemMessage(Component.literal("§6[调试] §f" + message));
        }
        System.out.println("[调试] " + message);
    }
    
    public static void logApiCall(String apiPath, Map<String, String> params, JsonObject result) {
        if (debugMode) {
            String logMessage = String.format("API调用: %s, 参数: %s, 结果代码: %d", 
                apiPath, params, result.has("code") ? result.get("code").getAsInt() : -1);
            System.out.println(logMessage);
        }
    }
    
    public static void setDebugMode(boolean enabled) {
        debugMode = enabled;
        System.out.println("调试模式: " + (enabled ? "已启用" : "已禁用"));
    }
    
    public static boolean isDebugMode() {
        return debugMode;
    }
    
    // 常用API测试方法 - 使用模组服务
    public static JsonObject testSongSearch(String keywords, int limit) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().search(keywords, limit, 0, 1);
    }
    
    public static JsonObject testSongDetail(long songId) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().getSongDetail(songId);
    }
    
    public static JsonObject testSongUrl(long songId, int br) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().getSongUrl(songId, br);
    }
    
    public static JsonObject testCheckMusic(long songId, int br) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().checkMusicAvailable(songId, br);
    }
    
    public static JsonObject testLyric(long songId) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().getLyric(songId);
    }
    
    public static JsonObject testAlbum(long albumId) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().getAlbum(albumId);
    }
    
    public static JsonObject testArtist(long artistId) throws IOException {
        return NeteaseCloudMusicAPI.getMusicService().getArtist(artistId);
    }
    
    public static JsonObject testPlaylistDetail(long playlistId) throws IOException {
        // PlaylistService 没有 getPlaylistDetail 方法
        throw new IOException("PlaylistService.getPlaylistDetail 方法不存在");
    }
    
    public static JsonObject testUserPlaylist(long userId) throws IOException {
        // UserService 没有 getUserPlaylist 方法
        throw new IOException("UserService.getUserPlaylist 方法不存在");
    }
    
    public static JsonObject testUserDetail(long userId) throws IOException {
        // UserService 没有 getUserDetail 方法
        throw new IOException("UserService.getUserDetail 方法不存在");
    }
    
    public static JsonObject testComments(long songId) throws IOException {
        // CommentService 方法签名不匹配
        throw new IOException("CommentService.getComments 方法签名不匹配");
    }
    
    public static JsonObject testMvDetail(long mvId) throws IOException {
        // MvService 没有 getMvDetail 方法
        throw new IOException("MvService.getMvDetail 方法不存在");
    }
    
    public static JsonObject testDjProgram(long djId) throws IOException {
        // DjService 没有 getDjProgram 方法
        throw new IOException("DjService.getDjProgram 方法不存在");
    }
    
    // 认证服务测试
    public static JsonObject testPhoneLogin(String phone, String password) throws IOException {
        return NeteaseCloudMusicAPI.getAuthService().phoneLogin(phone, password);
    }
    
    public static JsonObject testEmailLogin(String email, String password) throws IOException {
        return NeteaseCloudMusicAPI.getAuthService().emailLogin(email, password);
    }
    
    public static JsonObject testQrCodeLogin() throws IOException {
        return NeteaseCloudMusicAPI.getAuthService().qrCodeLogin();
    }
    
    public static JsonObject testLoginStatus() throws IOException {
        return NeteaseCloudMusicAPI.getAuthService().getLoginStatus();
    }
    
    public static String getApiStructureExample(String apiName) {
        switch (apiName.toLowerCase()) {
            case "search":
                return "音乐搜索\n方法: MusicService.search(keywords, limit, offset, type)\n示例: getMusicService().search(\"周杰伦\", 10, 0, 1)";
            case "detail":
                return "歌曲详情\n方法: MusicService.getSongDetail(songId)\n示例: getMusicService().getSongDetail(347230)";
            case "url":
                return "歌曲URL\n方法: MusicService.getSongUrl(songId, br)\n示例: getMusicService().getSongUrl(347230, 128000)";
            case "lyric":
                return "歌词获取\n方法: MusicService.getLyric(songId)\n示例: getMusicService().getLyric(347230)";
            case "album":
                return "专辑信息\n方法: MusicService.getAlbum(albumId)\n示例: getMusicService().getAlbum(32311)";
            case "artist":
                return "艺人信息\n方法: MusicService.getArtist(artistId)\n示例: getMusicService().getArtist(6452)";
            case "playlist":
                return "歌单详情\n方法: PlaylistService.getPlaylistDetail(playlistId)\n示例: getPlaylistService().getPlaylistDetail(156934569)";
            case "user":
                return "用户信息\n方法: UserService.getUserDetail(userId)\n示例: getUserService().getUserDetail(123456)";
            case "comments":
                return "歌曲评论\n方法: CommentService.getComments(songId, offset, limit)\n示例: getCommentService().getComments(347230, 0, 20)";
            case "mv":
                return "MV详情\n方法: MvService.getMvDetail(mvId)\n示例: getMvService().getMvDetail(5436712)";
            case "dj":
                return "电台节目\n方法: DjService.getDjProgram(djId)\n示例: getDjService().getDjProgram(336355127)";
            case "login":
                return "手机登录\n方法: AuthService.phoneLogin(phone, password)\n示例: getAuthService().phoneLogin(\"13800138000\", \"password\")";
            default:
                return "未知API: " + apiName + "\n可用API: search, detail, url, lyric, album, artist, playlist, user, comments, mv, dj, login";
        }
    }
}