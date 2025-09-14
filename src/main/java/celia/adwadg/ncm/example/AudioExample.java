package celia.adwadg.ncm.example;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import celia.adwadg.ncm.service.AudioService;
import com.google.gson.JsonObject;

/**
 * 音频服务使用示例
 * 演示如何调用音频播放服务的各种功能
 */
public class AudioExample {
    
    public static void main(String[] args) {
        // 获取音频服务实例
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        
        // 示例1: 播放指定歌曲
        playSongExample(audioService, 33894312); // 示例歌曲ID
        
        // 示例2: 控制播放
        controlPlaybackExample(audioService);
        
        // 示例3: 获取播放状态
        getStatusExample(audioService);
    }
    
    private static void playSongExample(AudioService audioService, long songId) {
        try {
            System.out.println("正在播放歌曲: " + songId);
            
            // 播放歌曲（128kbps音质）
            JsonObject result = audioService.playSong(songId, 128000);
            
            if (result.get("code").getAsInt() == 200) {
                System.out.println("播放命令已发送: " + result.get("message").getAsString());
            } else {
                System.out.println("播放失败: " + result.get("error").getAsString());
            }
            
            // 等待一段时间让音乐播放
            Thread.sleep(5000);
            
        } catch (Exception e) {
            System.err.println("播放示例出错: " + e.getMessage());
        }
    }
    
    private static void controlPlaybackExample(AudioService audioService) {
        try {
            // 暂停播放
            JsonObject pauseResult = audioService.pause();
            System.out.println("暂停结果: " + pauseResult);
            
            Thread.sleep(2000);
            
            // 恢复播放
            JsonObject resumeResult = audioService.resume();
            System.out.println("恢复结果: " + resumeResult);
            
            Thread.sleep(3000);
            
            // 调整音量
            JsonObject volumeResult = audioService.setVolume(0.7f);
            System.out.println("音量设置: " + volumeResult);
            
            Thread.sleep(2000);
            
            // 停止播放
            JsonObject stopResult = audioService.stop();
            System.out.println("停止结果: " + stopResult);
            
        } catch (Exception e) {
            System.err.println("控制示例出错: " + e.getMessage());
        }
    }
    
    private static void getStatusExample(AudioService audioService) {
        try {
            // 获取播放状态
            JsonObject statusResult = audioService.getPlaybackStatus();
            
            if (statusResult.get("code").getAsInt() == 200) {
                JsonObject data = statusResult.getAsJsonObject("data");
                System.out.println("播放状态:");
                System.out.println("  正在播放: " + data.get("isPlaying").getAsBoolean());
                System.out.println("  当前歌曲: " + data.get("currentSongId").getAsString());
                System.out.println("  音量: " + data.get("volume").getAsFloat());
                System.out.println("  活跃播放器: " + data.get("activePlayers").getAsInt());
            }
            
        } catch (Exception e) {
            System.err.println("状态查询出错: " + e.getMessage());
        }
    }
    
    /**
     * 直接从URL播放音频的示例
     */
    public static void playFromUrlExample(AudioService audioService, String audioUrl) {
        try {
            System.out.println("从URL播放音频: " + audioUrl);
            
            JsonObject result = audioService.playFromUrl(audioUrl, "custom_track", null, null);
            
            if (result.get("code").getAsInt() == 200) {
                System.out.println("URL播放开始: " + result.get("message").getAsString());
            }
            
        } catch (Exception e) {
            System.err.println("URL播放出错: " + e.getMessage());
        }
    }
}