package celia.adwadg.ncm.service;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.server.MinecraftServer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber
public class BossBarService {
    
    private static final Map<UUID, CustomBossEvent> activeBossBars = new HashMap<>();
    private static String currentSongName = "";
    private static String currentArtists = "";
    private static int currentPosition = 0;
    private static int totalDuration = 0;
    private static boolean isPlaying = false;
    private static String lastSongId = "";
    private static boolean isLoading = false;
    private static long animationTick = 0;
    
    public static void updateSongInfo(String songName, String artists, int position, int duration, boolean playing) {
        currentSongName = songName != null ? songName : "";
        currentArtists = artists != null ? artists : "";
        currentPosition = Math.max(0, position);
        totalDuration = Math.max(1, duration);
        isPlaying = playing;
        isLoading = false; // 重置加载状态
        
        updateAllBossBars();
    }
    
    public static void setLoadingState(boolean loading) {
        isLoading = loading;
        updateAllBossBars();
    }
    
    public static void showBossBar(ServerPlayer player) {
        hideBossBar(player);
        
        String title = createBossBarTitle();
        float progress = calculateProgress();
        
        CustomBossEvent bossEvent = player.getServer().getCustomBossEvents().create(
            ResourceLocation.fromNamespaceAndPath("neteasecloudmusic", "song_info"),
            Component.literal(title)
        );
        
        bossEvent.setProgress(progress);
        bossEvent.setColor(isPlaying ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.RED);
        bossEvent.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        
        player.getServer().execute(() -> {
            bossEvent.addPlayer(player);
        });
        
        activeBossBars.put(player.getUUID(), bossEvent);
    }
    
    public static void hideBossBar(ServerPlayer player) {
        CustomBossEvent bossEvent = activeBossBars.remove(player.getUUID());
        if (bossEvent != null) {
            player.getServer().execute(() -> {
                bossEvent.removePlayer(player);
            });
        }
    }
    
    public static void updateAllBossBars() {
        if (activeBossBars.isEmpty()) {
            return;
        }
        
        String title = createBossBarTitle();
        float progress = calculateProgress();
        
        for (Map.Entry<UUID, CustomBossEvent> entry : activeBossBars.entrySet()) {
            CustomBossEvent bossEvent = entry.getValue();
            bossEvent.setName(Component.literal(title));
            bossEvent.setProgress(progress);
            // 根据播放状态设置颜色
            BossEvent.BossBarColor color = isPlaying ? 
                BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.RED;
            bossEvent.setColor(color);
        }
    }
    
    public static void clearAllBossBars() {
        for (CustomBossEvent bossEvent : activeBossBars.values()) {
            bossEvent.removeAllPlayers();
        }
        activeBossBars.clear();
    }

    public static void resetSongInfo() {
        currentSongName = "";
        currentArtists = "";
        currentPosition = 0;
        totalDuration = 0;
        isPlaying = false;
        lastSongId = "";
        clearAllBossBars();
    }
    
    private static String createBossBarTitle() {
        if (currentSongName.isEmpty()) {
            return "§a网易云音乐播放器 §7- §c无歌曲播放";
        }
        
        // 加载动画效果
        String statusIcon;
        if (isLoading) {
            // 旋转加载动画
            String[] spinner = {"⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏"};
            int spinnerIndex = (int) (animationTick % spinner.length);
            statusIcon = "§e" + spinner[spinnerIndex];
        } else {
            // 播放/暂停状态图标
            statusIcon = isPlaying ? "§a▶" : "§c⏸";
        }
        
        // 时间信息
        String timeInfo;
        if (isLoading) {
            timeInfo = "§7加载中...";
        } else {
            timeInfo = "§6" + formatTime(currentPosition) + " §7/ §f" + formatTime(totalDuration);
        }
        
        // 使用原始歌曲名称和艺人名称（移除动画效果）
        String animatedSongName = currentSongName;
        String animatedArtists = currentArtists.isEmpty() ? "" : "§6" + currentArtists;
        
        return String.format("%s §b%s §7- %s §8(%s)", 
            statusIcon, animatedSongName, animatedArtists, timeInfo);
    }
    
    private static float calculateProgress() {
        if (totalDuration <= 0) {
            return 0.0f;
        }
        return Math.min(1.0f, (float) currentPosition / totalDuration);
    }
    
    private static String formatTime(int milliseconds) {
        int seconds = milliseconds / 1000;
        int minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
    
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !activeBossBars.isEmpty()) {
            // 更新动画tick
            animationTick++;
            
            // 每20个tick（1秒）自动更新一次BossBar信息
            if (event.getServer().getTickCount() % 20 == 0) {
                autoUpdateFromAudioService();
            }
            
            // 实时更新BossBar动画效果
            updateAllBossBars();
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            hideBossBar(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        clearAllBossBars();
    }
    
    private static boolean isGamePaused() {
        // 检查游戏是否暂停（打开菜单等情况）
        // 在Minecraft 1.20.1中，服务器暂停状态需要通过其他方式判断
        // 暂时返回false，后续可以根据实际需求实现
        return false;
    }
    
    // 从AudioService获取实时播放位置
    public static void syncWithAudioService(int position, boolean playing) {
        currentPosition = position;
        isPlaying = playing;
        updateAllBossBars();
    }
    
    // 自动从AudioService获取当前歌曲信息并更新BossBar
    public static void autoUpdateFromAudioService() {
        try {
            // 从AudioService获取当前播放状态
            AudioService audioService =
                NeteaseCloudMusicAPI.getAudioService();
            com.google.gson.JsonObject status = audioService.getPlaybackStatus();
            
            if (status.has("data") && status.get("code").getAsInt() == 200) {
                JsonObject data = status.getAsJsonObject("data");
                boolean playing = data.get("isPlaying").getAsBoolean();
                String songId = data.get("currentSongId").getAsString();
                int position = data.get("currentPosition").getAsInt();
                
                // 只有当歌曲ID确实发生变化时才获取歌曲详情
                boolean songChanged = !songId.equals(lastSongId) && !songId.equals("无") && !songId.equals("null");
                
                if (songChanged) {
                    System.out.println("开始自动更新bossbar");
                    try {
                        com.google.gson.JsonObject songDetail = audioService.getSongDetail(Long.parseLong(songId));
                        if (songDetail.has("songs")) {
                            com.google.gson.JsonArray songs = songDetail.getAsJsonArray("songs");
                            if (songs.size() > 0) {
                                com.google.gson.JsonObject song = songs.get(0).getAsJsonObject();
                                String songName = song.has("name") ? song.get("name").getAsString() : "未知歌曲";
                                String artists = "未知艺人";
                                
                                if (song.has("ar")) {
                                    com.google.gson.JsonArray artistsArray = song.getAsJsonArray("ar");
                                    StringBuilder artistsBuilder = new StringBuilder();
                                    for (com.google.gson.JsonElement artist : artistsArray) {
                                        if (artistsBuilder.length() > 0) artistsBuilder.append(", ");
                                        artistsBuilder.append(artist.getAsJsonObject().get("name").getAsString());
                                    }
                                    artists = artistsBuilder.toString();
                                }
                                
                                int duration = song.has("dt") ? song.get("dt").getAsInt() : 180000;
                                
                                // 更新歌曲信息并记录当前歌曲ID
                                updateSongInfo(songName, artists, position, duration, playing);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("获取歌曲详情失败: " + e.getMessage());
                        // 即使获取详情失败，也记录当前歌曲ID避免重复尝试
                        lastSongId = songId;
                    }
                }
                
                // 只更新播放状态和位置（歌曲信息未变化）
                syncWithAudioService(position, playing);
            }
        } catch (Exception e) {
            System.err.println("自动更新BossBar失败: " + e.getMessage());
        }
    }
    public static void updateFromAudioService() {
        try {
            // 从AudioService获取当前播放状态
            AudioService audioService =
                    NeteaseCloudMusicAPI.getAudioService();
            com.google.gson.JsonObject status = audioService.getPlaybackStatus();

            if (status.has("data") && status.get("code").getAsInt() == 200) {
                System.out.println("开始更新bossbar");
                JsonObject data = status.getAsJsonObject("data");
                boolean playing = data.get("isPlaying").getAsBoolean();
                String songId = data.get("currentSongId").getAsString();
                int position = data.get("currentPosition").getAsInt();
                try {
                    com.google.gson.JsonObject songDetail = audioService.getSongDetail(Long.parseLong(songId));
                    if (songDetail.has("songs")) {
                        com.google.gson.JsonArray songs = songDetail.getAsJsonArray("songs");
                        if (!songs.isEmpty()) {
                            com.google.gson.JsonObject song = songs.get(0).getAsJsonObject();
                            String songName = song.has("name") ? song.get("name").getAsString() : "未知歌曲";
                            String artists = "未知艺人";

                            if (song.has("ar")) {
                                com.google.gson.JsonArray artistsArray = song.getAsJsonArray("ar");
                                StringBuilder artistsBuilder = new StringBuilder();
                                for (com.google.gson.JsonElement artist : artistsArray) {
                                    if (!artistsBuilder.isEmpty()) artistsBuilder.append(", ");
                                    artistsBuilder.append(artist.getAsJsonObject().get("name").getAsString());
                                }
                                artists = artistsBuilder.toString();
                            }

                            int duration = song.has("dt") ? song.get("dt").getAsInt() : 180000;

                            // 更新歌曲信息并记录当前歌曲ID
                            updateSongInfo(songName, artists, position, duration, playing);
                            return;
                        }
                    }
                } catch (Exception e) {
                    System.err.println("获取歌曲详情失败: " + e.getMessage());
                    // 即使获取详情失败，也记录当前歌曲ID避免重复尝试
                    lastSongId = songId;
                }

                // 只更新播放状态和位置（歌曲信息未变化）
                syncWithAudioService(position, playing);
            }
        } catch (Exception e) {
            System.err.println("更新BossBar失败: " + e.getMessage());
        }
    }
    
    // 获取当前播放状态信息
    public static String getCurrentStatus() {
        if (currentSongName.isEmpty()) {
            return "无歌曲播放";
        }
        
        return String.format("%s - %s (%s/%s) [%s]", 
            currentSongName, currentArtists, 
            formatTime(currentPosition), formatTime(totalDuration),
            isPlaying ? "播放中" : "已暂停");
    }
}