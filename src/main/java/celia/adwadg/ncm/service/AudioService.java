package celia.adwadg.ncm.service;

import audio.javazoom.jl.jl.player.*;
import celia.adwadg.ncm.audio.EqualizerAudioDevice;
import celia.adwadg.ncm.audio.VolumeControlledAudioDevice;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import celia.adwadg.ncm.util.HttpClientUtil;
import celia.adwadg.ncm.util.AudioCacheManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AudioService {
    private ExecutorService executorService;
    private final Map<String, Player> activePlayers;
    private Player currentPlayer;
    private AudioDevice currentAudioDevice;
    private String currentSongId;
    private boolean isPlaying;
    private float volume = 1.0f;
    private Thread currentPlaybackThread;
    private int pausePosition = 0; // 暂停位置（毫秒）
    private AudioCacheManager audioCacheManager;

    public AudioService() {
        this.executorService = Executors.newCachedThreadPool();
        this.activePlayers = new ConcurrentHashMap<>();
        this.isPlaying = false;
        
        // 音频缓存管理器将在配置加载后延迟初始化
    }

    public JsonObject playSong(long songId, int br, ServerPlayer player) throws IOException {
        JsonObject urlResult = getSongUrl(songId, br);
        
        // 调试：打印API响应
        System.out.println("歌曲URL响应: " + urlResult.toString());
        
        if (urlResult.has("code") && urlResult.get("code").getAsInt() == 200 && 
            urlResult.has("data")) {
            
            JsonElement dataElement = urlResult.get("data");
            if (dataElement.isJsonArray()) {
                JsonArray dataArray = dataElement.getAsJsonArray();
                if (dataArray.size() > 0) {
                    JsonObject firstSong = dataArray.get(0).getAsJsonObject();
                    if (firstSong.has("url")) {
                        String url = firstSong.get("url").getAsString();
                        if (!url.isEmpty()) {
                            // 获取歌曲详细信息用于BossBar显示
                            JsonObject songDetail = getSongDetail(songId);
                            
                            // 加载歌词
                            if (player != null) {
                                loadLyricsForPlayer(player, songId);
                            }
                            
                            return playFromUrl(url, String.valueOf(songId), songDetail, player);
                        }
                    }
                }
            }
        }
        
        return createErrorResult("无法获取歌曲播放链接");
    }
    
    public JsonObject playSong(long songId, int br) throws IOException {
        // 获取当前服务器所有在线玩家并为启用了歌词显示的玩家加载歌词
        try {
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    // 只对启用了歌词显示的玩家加载歌词
                    if (celia.adwadg.ncm.NeteaseCloudMusicAPI.getLyricsService().isLyricsEnabled(player)) {
                        loadLyricsForPlayer(player, songId);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("自动加载歌词失败: " + e.getMessage());
        }
        return playSong(songId, br, null);
    }
    
    private void loadLyricsForPlayer(ServerPlayer player, long songId) {
        try {
            // 使用LyricsService加载歌词
            LyricsService.loadAndDisplayLyrics(player, songId);
        } catch (Exception e) {
            System.err.println("加载歌词失败: " + e.getMessage());
        }
    }

    public JsonObject playFromUrl(String audioUrl, String trackId, JsonObject songDetail, ServerPlayer player) {
        return playFromUrl(audioUrl, trackId, songDetail, player, 0);
    }
    
    public JsonObject playFromUrl(String audioUrl, String trackId, JsonObject songDetail, ServerPlayer player, int startPosition) {
        System.out.println("Request to play: " + trackId + " from URL: " + audioUrl + " at position: " + startPosition + "ms");
        stopCurrentPlayback(); // 停止当前播放
        BossBarService.updateFromAudioService();
        
        // 设置加载状态
        BossBarService.setLoadingState(true);
        
        executorService.submit(() -> {
            try {
                InputStream audioStream;
                
                // 延迟初始化音频缓存管理器
                if (audioCacheManager == null) {
                    try {
                        audioCacheManager = new AudioCacheManager(
                            celia.adwadg.ncm.config.ModConfig.CACHE_MAX_SIZE_MB.get(),
                            celia.adwadg.ncm.config.ModConfig.CACHE_EXPIRE_HOURS.get()
                        );
                    } catch (Exception e) {
                        System.err.println("音频缓存管理器初始化失败: " + e.getMessage());
                        audioCacheManager = null;
                    }
                }
                
                // 检查是否启用缓存
                boolean useCache = celia.adwadg.ncm.config.ModConfig.ENABLE_AUDIO_CACHE.get() && 
                                  audioCacheManager != null;
                
                if (useCache) {
                    try {
                        long songId = Long.parseLong(trackId);
                        String cacheKey = AudioCacheManager.generateCacheKey(songId, 128000);
                        
                        // 首先尝试从缓存获取
                        InputStream cachedStream = audioCacheManager.getCachedAudio(cacheKey);
                        if (cachedStream != null) {
                            System.out.println("从缓存播放歌曲: " + trackId);
                            audioStream = cachedStream;
                        } else {
                            // 从网络下载并缓存
                            System.out.println("下载并缓存歌曲: " + trackId);
                            URL url = new URL(audioUrl);
                            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                            
                            // 创建临时文件流用于缓存
                            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                            try (InputStream networkStream = new BufferedInputStream(connection.getInputStream())) {
                                byte[] data = new byte[8192];
                                int bytesRead;
                                while ((bytesRead = networkStream.read(data)) != -1) {
                                    buffer.write(data, 0, bytesRead);
                                }
                            }
                            
                            // 缓存音频数据
                            byte[] audioData = buffer.toByteArray();
                            try (InputStream dataStream = new ByteArrayInputStream(audioData)) {
                                audioCacheManager.cacheAudio(cacheKey, dataStream, audioData.length);
                            }
                            
                            // 使用缓存的数据播放
                            audioStream = new ByteArrayInputStream(audioData);
                        }
                    } catch (Exception e) {
                        System.err.println("缓存处理失败，使用原始URL: " + e.getMessage());
                        // 缓存失败时回退到原始URL
                        URL url = new URL(audioUrl);
                        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                        audioStream = new BufferedInputStream(connection.getInputStream());
                    }
                } else {
                    // 不使用缓存，直接从URL获取
                    URL url = new URL(audioUrl);
                    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                    audioStream = new BufferedInputStream(connection.getInputStream());
                }
                
                // 直接使用JavaZoom播放器，跳过Java标准音频API（不支持MP3格式）
                try {
                    // 创建支持均衡器和音量控制的音频设备
                    AudioDevice device;
                    if (player != null) {
                        // 如果有玩家信息，使用支持均衡器的设备
                        EqualizerAudioDevice eqDevice = new EqualizerAudioDevice(player);
                        eqDevice.setVolume(volume);
                        device = eqDevice;
                        System.out.println("Created equalizer audio device for player: " + player.getName().getString());
                    } else {
                        // 如果没有玩家信息，使用普通音量控制设备
                        VolumeControlledAudioDevice volDevice = new VolumeControlledAudioDevice();
                        volDevice.setVolume(volume);
                        device = volDevice;
                        System.out.println("Created volume controlled audio device");
                    }
                    
                    // 测试音频设备
                    try {
                        device.open(null); // 测试打开设备
                        System.out.println("Audio device opened successfully");
                        device.close();
                    } catch (Exception e) {
                        System.err.println("Audio device test failed: " + e.getMessage());
                        e.printStackTrace();
                    }
                    
                    Player audioPlayer = new Player(audioStream, device);
                    
                    synchronized (this) {
                        currentPlayer = audioPlayer;
                        currentAudioDevice = device;
                        currentSongId = trackId;
                        activePlayers.put(trackId, audioPlayer);
                        isPlaying = true;
                        System.out.println("Now playing: " + trackId + ", active players: " + activePlayers.size() + ", isPlaying: " + isPlaying);
                    }
                    
                    // 取消加载状态
                    celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().setLoadingState(false);
                    
                    try {
                        System.out.println("Starting playback...");
                        
                        // 在单独线程中播放，避免阻塞Minecraft主线程
                        Thread playbackThread = new Thread(() -> {
                            try {
                                long startTime = System.currentTimeMillis();
                                
                                // 创建实时进度更新线程
                                Thread progressThread = new Thread(() -> {
                                    while (!Thread.currentThread().isInterrupted() && isPlaying) {
                                        try {
                                            Thread.sleep(1000); // 每秒更新一次
                                            if (isPlaying && currentPlayer != null) {
                                                int currentPos = currentPlayer.getPosition() + startPosition;
                                                // 实时同步播放位置到BossBar（歌曲信息由BossBarService自动检测）
                                                BossBarService.syncWithAudioService(
                                                    currentPos, true
                                                );
                                                // 实时同步到歌词服务
                                                if (currentSongId != null) {
                                                    try {
                                                        long songId = Long.parseLong(currentSongId);
                                                        LyricsService.syncWithAudioService(
                                                            currentPos, true, songId
                                                        );
                                                    } catch (NumberFormatException e) {
                                                        System.err.println("无效的歌曲ID格式: " + currentSongId);
                                                    }
                                                }
                                            }
                                        } catch (InterruptedException e) {
                                            break;
                                        } catch (Exception e) {
                                            System.err.println("进度更新错误: " + e.getMessage());
                                        }
                                    }
                                });
                                progressThread.setDaemon(true);
                                progressThread.start();
                                
                                audioPlayer.play();
                                System.out.println("Playback completed");
                                
                                // 播放完成后清理状态
                                synchronized (AudioService.this) {
                                    if (currentPlayer == audioPlayer) {
                                        isPlaying = false;
                                        currentPlayer = null;
                                        currentAudioDevice = null;
                                        
                                        // 在清除currentSongId之前检查是否需要自动播放下一首
                                        if (currentSongId != null) {
                                            try {
                                                // 尝试自动播放下一首（如果有歌单正在播放）
                                                var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
                                                if (server != null) {
                                                    for (ServerPlayer onlinePlayer : server.getPlayerList().getPlayers()) {
                                                        PlaylistPlayerService.autoPlayNext(onlinePlayer);
                                                    }
                                                }
                                            } catch (Exception e) {
                                                System.err.println("自动播放下一首失败: " + e.getMessage());
                                            }
                                        }
                                        
                                        currentSongId = null;
                                        System.out.println("Playback finished and reset: " + trackId + ", isPlaying: " + isPlaying);
                                        
                                        // 清除BossBar信息
                                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                                            "", "", 0, 0, false
                                        );
                                    }
                                    activePlayers.remove(trackId);
                                    System.out.println("Playback finished: " + trackId + ", active players: " + activePlayers.size() + ", isPlaying: " + isPlaying);
                                }
                                
                            } catch (Exception e) {
                                System.err.println("播放过程中发生错误: " + e.getMessage());
                                e.printStackTrace();
                                
                                // 出错时也清理状态
                                synchronized (AudioService.this) {
                                    if (currentPlayer == audioPlayer) {
                                        isPlaying = false;
                                        currentPlayer = null;
                                        currentAudioDevice = null;
                                        currentSongId = null;
                                        
                                        // 清除BossBar信息
                                        BossBarService.updateSongInfo(
                                            "", "", 0, 0, false
                                        );
                                    }
                                    activePlayers.remove(trackId);
                                }
                            }
                        });
                        playbackThread.setDaemon(true); // 设置为守护线程
                        
                        synchronized (this) {
                            currentPlaybackThread = playbackThread;
                        }
                        
                        playbackThread.start();
                        
                        // 等待一段时间让播放开始
                        Thread.sleep(1000);
                        
                    } catch (Exception e) {
                        System.err.println("播放过程中发生错误: " + e.getMessage());
                        e.printStackTrace();
                    }
                    
                } catch (Exception e) {
                    System.err.println("JavaZoom播放器也失败: " + e.getMessage());
                    synchronized (this) {
                        isPlaying = false;
                        currentPlayer = null;
                        currentSongId = null;
                        activePlayers.remove(trackId);
                        
                        // 清除BossBar信息
                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                            "", "", 0, 0, false
                        );
                    }
                }
                
            } catch (Exception e) {
                System.err.println("播放失败: " + e.getMessage());
                synchronized (this) {
                    isPlaying = false;
                    currentPlayer = null;
                    currentSongId = null;
                    activePlayers.remove(trackId);
                    
                    // 清除BossBar信息
                    celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                        "", "", 0, 0, false
                    );
                }
            }
        });
        
        return createSuccessResult("开始播放: " + trackId);
    }
    

    public JsonObject pause() {
        synchronized (this) {
            System.out.println("Pause requested - currentPlayer: " + currentPlayer + ", isPlaying: " + isPlaying + ", playbackThread: " + currentPlaybackThread + ", activePlayers: " + activePlayers.size());
            
            // 只要有活跃的播放器就尝试暂停
            if ((currentPlayer != null && isPlaying) || !activePlayers.isEmpty()) {
                System.out.println("Pausing playback");
                
                // 先中断播放线程
                if (currentPlaybackThread != null) {
                    try {
                        currentPlaybackThread.interrupt();
                        System.out.println("Playback thread interrupted");
                    } catch (Exception e) {
                        System.err.println("Error interrupting playback thread: " + e.getMessage());
                    }
                    currentPlaybackThread = null;
                }
                
                // 然后关闭当前播放器（但不清除歌曲ID，以便恢复）
                if (currentPlayer != null) {
                    try {
                        // 记录暂停位置

                        // 同步歌词服务暂停状态
                        if (currentSongId != null) {
                            try {
                                long songId = Long.parseLong(currentSongId);
                                LyricsService.syncWithAudioService(
                                    pausePosition, false, songId
                                );
                            } catch (NumberFormatException e) {
                                System.err.println("无效的歌曲ID格式: " + currentSongId);
                            }
                        }
                        System.out.println("Paused at position: " + pausePosition + "ms");
                        pausePosition = currentPlayer.getPosition();
                        currentPlayer.close();
                        System.out.println("Current player closed successfully");
                    } catch (Exception e) {
                        System.err.println("Error closing current player: " + e.getMessage());
                    }
                    currentPlayer = null;
                }
                
                // 关闭所有活跃播放器
                for (Player player : activePlayers.values()) {
                    try {
                        player.close();
                        System.out.println("Active player closed");
                    } catch (Exception e) {
                        System.err.println("Error closing active player: " + e.getMessage());
                    }
                }
                activePlayers.clear();
                
                isPlaying = false;
                // 暂停时不清除currentSongId，以便恢复
                
                // 更新BossBar为暂停状态（保持当前信息，只改变播放状态）
                String currentStatus = BossBarService.getCurrentStatus();
                if (!currentStatus.equals("无歌曲播放")) {
                    String[] parts = currentStatus.split(" - ");
                    if (parts.length >= 2) {
                        String songName = parts[0];
                        String artistAndTime = parts[1];
                        String artist = artistAndTime.split(" \\[")[0];
                        
                        BossBarService.updateSongInfo(
                            songName, artist, pausePosition, 180000, false
                        );
                    }
                }
                
                return createSuccessResult("播放已暂停");
            }
            return createErrorResult("没有正在播放的音频");
        }
    }

    public JsonObject resume() {
        synchronized (this) {
            System.out.println("Resume requested - currentSongId: " + currentSongId + ", isPlaying: " + isPlaying + ", pausePosition: " + pausePosition + "ms");
            
            // 只要有歌曲ID且当前没有播放，就可以恢复
            if (currentSongId != null && !isPlaying) {
                System.out.println("Resuming playback: " + currentSongId + " from position: " + pausePosition + "ms");
                BossBarService.updateFromAudioService();
                // 如果暂停位置为0（刚开始播放就暂停），则从头播放
                if (pausePosition <= 0) {
                    System.out.println("Resuming from beginning (pause position is 0)");
                    try {
                        JsonObject urlResult = getSongUrl(Long.parseLong(currentSongId), 128000);
                        
                        if (urlResult.has("code") && urlResult.get("code").getAsInt() == 200 && 
                            urlResult.has("data")) {
                            
                            JsonElement dataElement = urlResult.get("data");
                            if (dataElement.isJsonArray()) {
                                JsonArray dataArray = dataElement.getAsJsonArray();
                                if (dataArray.size() > 0) {
                                    JsonObject firstSong = dataArray.get(0).getAsJsonObject();
                                    if (firstSong.has("url")) {
                                        String url = firstSong.get("url").getAsString();
                                        if (!url.isEmpty()) {
                                            return playFromUrl(url, currentSongId, null, null, pausePosition);
                                        }
                                    }
                                }
                            }
                        }
                        return createErrorResult("无法获取歌曲链接");
                    } catch (Exception e) {
                        return createErrorResult("恢复播放失败: " + e.getMessage());
                    }
                }
                
                // 暂停位置不为0，实现基于缓存和字节跳过的恢复播放
                System.out.println("从位置恢复播放: " + pausePosition + "ms");
                try {
                    // 在恢复播放前强制刷新BossBar信息
                    BossBarService.syncWithAudioService(pausePosition, true);
                    JsonObject urlResult = getSongUrl(Long.parseLong(currentSongId), 128000);
                    
                    if (urlResult.has("code") && urlResult.get("code").getAsInt() == 200 && 
                        urlResult.has("data")) {
                        
                        JsonElement dataElement = urlResult.get("data");
                        if (dataElement.isJsonArray()) {
                            JsonArray dataArray = dataElement.getAsJsonArray();
                            if (!dataArray.isEmpty()) {
                                JsonObject firstSong = dataArray.get(0).getAsJsonObject();
                                if (firstSong.has("url")) {
                                    String url = firstSong.get("url").getAsString();
                                    if (!url.isEmpty()) {
                                        // 创建支持seek的输入流
                                        URL audioUrl = new URL(url);
                                        HttpURLConnection connection = (HttpURLConnection) audioUrl.openConnection();
                                        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                                        
                                        // 计算需要跳过的字节数（假设128kbps MP3，约16KB/s）
                                        // 注意：这是近似计算，实际MP3文件可能有帧头等额外数据
                                        long bytesToSkip = (pausePosition * 16 * 1024) / 1000;
                                        System.out.println("需要跳过 " + bytesToSkip + " 字节");
                                        
                                        InputStream originalStream = new BufferedInputStream(connection.getInputStream());
                                        
                                        // 跳过指定字节数
                                        long skipped = 0;
                                        while (skipped < bytesToSkip) {
                                            long remaining = bytesToSkip - skipped;
                                            long actuallySkipped = originalStream.skip(remaining);
                                            if (actuallySkipped == 0) {
                                                break; // 无法跳过更多字节
                                            }
                                            skipped += actuallySkipped;
                                        }
                                        
                                        System.out.println("实际跳过 " + skipped + " 字节");
                                        
                                        // 使用跳过的流播放
                                        return playFromInputStream(originalStream, currentSongId, null, null, pausePosition);
                                    }
                                }
                            }
                        }
                    }
                    return createErrorResult("无法获取歌曲链接");
                } catch (Exception e) {
                    System.err.println("恢复播放失败: " + e.getMessage());
                    e.printStackTrace();
                    // 失败时回退到从头播放
                    try {
                        JsonObject urlResult = getSongUrl(Long.parseLong(currentSongId), 128000);
                        if (urlResult.has("code") && urlResult.get("code").getAsInt() == 200 && 
                            urlResult.has("data")) {
                            JsonElement dataElement = urlResult.get("data");
                            if (dataElement.isJsonArray()) {
                                JsonArray dataArray = dataElement.getAsJsonArray();
                                if (dataArray.size() > 0) {
                                    JsonObject firstSong = dataArray.get(0).getAsJsonObject();
                                    if (firstSong.has("url")) {
                                        String url = firstSong.get("url").getAsString();
                                        if (!url.isEmpty()) {
                                            return playFromUrl(url, currentSongId, null, null, pausePosition);
                                        }
                                    }
                                }
                            }
                        }
                    } catch (Exception ex) {
                        return createErrorResult("恢复播放失败: " + ex.getMessage());
                    }
                    return createErrorResult("恢复播放失败: " + e.getMessage());
                }
            }
            return createErrorResult("无法恢复播放");
        }
    }

    public JsonObject stop() {
        System.out.println("Stopping all playback and clearing song ID");
        synchronized (this) {
            stopCurrentPlayback();
            currentSongId = null; // 停止时清除歌曲ID
        }
        return createSuccessResult("播放已停止");
    }

    public JsonObject setVolume(float volume) {
        float newVolume = Math.max(0.0f, Math.min(1.0f, volume));
        this.volume = newVolume;
        
        // 如果正在播放，实时调整音量
        synchronized (this) {
            if (currentAudioDevice != null && isPlaying && currentAudioDevice instanceof VolumeControlledAudioDevice) {
                VolumeControlledAudioDevice device = (VolumeControlledAudioDevice) currentAudioDevice;
                device.setVolume(newVolume);
                System.out.println("Volume changed to: " + newVolume + " (real-time adjustment applied)");
            }
        }
        
        return createSuccessResult("音量设置为: " + this.volume);
    }

    public JsonObject getPlaybackStatus() {
        synchronized (this) {
            JsonObject status = new JsonObject();
            status.addProperty("isPlaying", isPlaying);
            status.addProperty("currentSongId", currentSongId != null ? currentSongId : "无");
            status.addProperty("volume", volume);
            status.addProperty("activePlayers", activePlayers.size());
            status.addProperty("currentPosition", getCurrentPosition());
            return createSuccessResult(status);
        }
    }
    
    public int getCurrentPosition() {
        synchronized (this) {
            if (currentPlayer != null && isPlaying) {
                return currentPlayer.getPosition();
            }
            return pausePosition;
        }
    }

    public JsonObject getSongUrl(long id, int br) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("br", String.valueOf(br));
        
        return HttpClientUtil.get("song/url", params);
    }
    
    public JsonObject getSongDetail(long id) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("ids", String.valueOf(id));
        
        return HttpClientUtil.get("song/detail", params);
    }

    public JsonObject downloadSong(long songId, int br, String savePath) {
        return createErrorResult("下载功能暂未实现");
    }

    public JsonObject preloadSong(long songId, int br) {
        return createErrorResult("预加载功能暂未实现");
    }

    private void stopCurrentPlayback() {
        synchronized (this) {
            System.out.println("Stopping current playback, active players: " + activePlayers.size() + ", playbackThread: " + currentPlaybackThread);
            
            // 中断播放线程
            if (currentPlaybackThread != null) {
                try {
                    currentPlaybackThread.interrupt();
                    System.out.println("Playback thread interrupted");
                } catch (Exception e) {
                    System.err.println("Error interrupting playback thread: " + e.getMessage());
                }
                currentPlaybackThread = null;
            }
            
            if (currentPlayer != null) {
                currentPlayer.close();
                currentPlayer = null;
            }
            isPlaying = false;
            // 同步歌词服务停止状态
            if (currentSongId != null) {
                try {
                    long songId = Long.parseLong(currentSongId);
                    celia.adwadg.ncm.NeteaseCloudMusicAPI.getLyricsService().syncWithAudioService(
                        0, false, songId
                    );
                } catch (NumberFormatException e) {
                    System.err.println("无效的歌曲ID格式: " + currentSongId);
                }
            }
            // 注意：不要清除currentSongId，以便恢复播放
            
            for (Player player : activePlayers.values()) {
                try {
                    player.close();
                } catch (Exception e) {
                    System.err.println("关闭播放器失败: " + e.getMessage());
                }
            }
            activePlayers.clear();
        }
    }

    public void shutdown() {
        stopCurrentPlayback();
        executorService.shutdown();
    }

    public void init() {
        // 如果线程池已关闭，重新创建
        if (executorService.isShutdown() || executorService.isTerminated()) {
            executorService = Executors.newCachedThreadPool();
            System.out.println("AudioService线程池已重新初始化");
        }
    }

    private JsonObject playFromInputStream(InputStream audioStream, String trackId, JsonObject songDetail, ServerPlayer player, int startPosition) {
        System.out.println("Playing from input stream: " + trackId + " from position: " + startPosition + "ms");
        stopCurrentPlayback(); // 停止当前播放

        // 更新BossBar信息，设置起始位置
        BossBarService.updateFromAudioService();

        executorService.submit(() -> {
            try {
                // 直接使用JavaZoom播放器，跳过Java标准音频API（不支持MP3格式）
                try {
                    // 创建支持均衡器和音量控制的音频设备
                    AudioDevice device;
                    if (player != null) {
                        // 如果有玩家信息，使用支持均衡器的设备
                        EqualizerAudioDevice eqDevice = new EqualizerAudioDevice(player);
                        eqDevice.setVolume(volume);
                        device = eqDevice;
                        System.out.println("Created equalizer audio device for player: " + player.getName().getString());
                    } else {
                        // 如果没有玩家信息，使用普通音量控制设备
                        VolumeControlledAudioDevice volDevice = new VolumeControlledAudioDevice();
                        volDevice.setVolume(volume);
                        device = volDevice;
                        System.out.println("Created volume controlled audio device");
                    }

                    // 测试音频设备
                    try {
                        device.open(null); // 测试打开设备
                        System.out.println("Audio device opened successfully");
                        device.close();
                    } catch (Exception e) {
                        System.err.println("Audio device test failed: " + e.getMessage());
                        e.printStackTrace();
                    }

                    Player audioPlayer = new Player(audioStream, device);

                    synchronized (this) {
                        currentPlayer = audioPlayer;
                        currentAudioDevice = device;
                        currentSongId = trackId;
                        activePlayers.put(trackId, audioPlayer);
                        isPlaying = true;
                        System.out.println("Now playing: " + trackId + ", active players: " + activePlayers.size() + ", isPlaying: " + isPlaying);
                    }

                    try {
                        System.out.println("Starting playback from position: " + startPosition + "ms...");

                        // 在单独线程中播放，避免阻塞Minecraft主线程
                        Thread playbackThread = new Thread(() -> {
                            try {
                                long startTime = System.currentTimeMillis();

                                // 创建实时进度更新线程
                                Thread progressThread = new Thread(() -> {
                                    while (!Thread.currentThread().isInterrupted() && isPlaying) {
                                        try {
                                            Thread.sleep(1000); // 每秒更新一次
                                            if (isPlaying && currentPlayer != null) {
                                                int currentPos = currentPlayer.getPosition() + startPosition;
                                                // 实时同步播放位置到BossBar（歌曲信息由BossBarService自动检测）
                                                celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().syncWithAudioService(
                                                    currentPos, true
                                                );
                                                // 实时同步到歌词服务
                                                if (currentSongId != null) {
                                                    try {
                                                        long songId = Long.parseLong(currentSongId);
                                                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getLyricsService().syncWithAudioService(
                                                            currentPos, true, songId
                                                        );
                                                    } catch (NumberFormatException e) {
                                                        System.err.println("无效的歌曲ID格式: " + currentSongId);
                                                    }
                                                }
                                            }
                                        } catch (InterruptedException e) {
                                            break;
                                        } catch (Exception e) {
                                            System.err.println("进度更新错误: " + e.getMessage());
                                        }
                                    }
                                });
                                progressThread.setDaemon(true);
                                progressThread.start();

                                audioPlayer.play();
                                System.out.println("Playback completed");

                                // 播放完成后清理状态
                                synchronized (AudioService.this) {
                                    if (currentPlayer == audioPlayer) {
                                        isPlaying = false;
                                        currentPlayer = null;
                                        currentAudioDevice = null;

                                        // 在清除currentSongId之前检查是否需要自动播放下一首
                                        if (currentSongId != null) {
                                            try {
                                                // 尝试自动播放下一首（如果有歌单正在播放）
                                                var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
                                                if (server != null) {
                                                    for (ServerPlayer onlinePlayer : server.getPlayerList().getPlayers()) {
                                                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getPlaylistPlayerService().autoPlayNext(onlinePlayer);
                                                    }
                                                }
                                            } catch (Exception e) {
                                                System.err.println("自动播放下一首失败: " + e.getMessage());
                                            }
                                        }

                                        currentSongId = null;
                                        System.out.println("Playback finished and reset: " + trackId + ", isPlaying: " + isPlaying);

                                        // 清除BossBar信息
                                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                                            "", "", 0, 0, false
                                        );
                                    }
                                    activePlayers.remove(trackId);
                                    System.out.println("Playback finished: " + trackId + ", active players: " + activePlayers.size() + ", isPlaying: " + isPlaying);
                                }

                            } catch (Exception e) {
                                System.err.println("播放过程中发生错误: " + e.getMessage());
                                e.printStackTrace();

                                // 出错时也清理状态
                                synchronized (AudioService.this) {
                                    if (currentPlayer == audioPlayer) {
                                        isPlaying = false;
                                        currentPlayer = null;
                                        currentAudioDevice = null;
                                        currentSongId = null;

                                        // 清除BossBar信息
                                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                                            "", "", 0, 0, false
                                        );
                                    }
                                    activePlayers.remove(trackId);
                                }
                            }
                        });
                        playbackThread.setDaemon(true); // 设置为守护线程

                        synchronized (this) {
                            currentPlaybackThread = playbackThread;
                        }

                        playbackThread.start();

                        // 等待一段时间让播放开始
                        Thread.sleep(1000);

                    } catch (Exception e) {
                        System.err.println("播放过程中发生错误: " + e.getMessage());
                        e.printStackTrace();
                    }

                } catch (Exception e) {
                    System.err.println("JavaZoom播放器也失败: " + e.getMessage());
                    synchronized (this) {
                        isPlaying = false;
                        currentPlayer = null;
                        currentSongId = null;
                        activePlayers.remove(trackId);

                        // 清除BossBar信息
                        celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                            "", "", 0, 0, false
                        );
                    }
                }

            } catch (Exception e) {
                System.err.println("播放失败: " + e.getMessage());
                synchronized (this) {
                    isPlaying = false;
                    currentPlayer = null;
                    currentSongId = null;
                    activePlayers.remove(trackId);

                    // 清除BossBar信息
                    celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                        "", "", 0, 0, false
                    );
                }
            }
        });

        return createSuccessResult("从位置 " + startPosition + "ms 开始播放: " + trackId);
    }

    private JsonObject createSuccessResult(String message) {
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", message);
        return result;
    }

    private JsonObject createSuccessResult(JsonObject data) {
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.add("data", data);
        return result;
    }

    private JsonObject createErrorResult(String message) {
        JsonObject result = new JsonObject();
        result.addProperty("code", 500);
        result.addProperty("error", message);
        return result;
    }
}