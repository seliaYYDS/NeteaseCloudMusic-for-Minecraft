package celia.adwadg.ncm.service;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import celia.adwadg.ncm.util.LyricsParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber
public class LyricsService {
    
    private static final Map<UUID, LyricsDisplay> playerLyrics = new HashMap<>();
    private static final Map<UUID, Boolean> playerLyricsEnabled = new HashMap<>();
    private static final Map<UUID, String> lastChatLyric = new HashMap<>(); // 跟踪每个玩家最后显示的聊天歌词
    private static DisplayMode displayMode = DisplayMode.INVENTORY;
    
    public enum DisplayMode {
        INVENTORY,  // 物品栏上方显示
        CHAT        // 聊天框逐句显示
    }
    
    public static class LyricsDisplay {
        private List<LyricsParser.LyricLine> lyrics;
        private List<LyricsParser.WordLyric> wordLyrics;
        private String currentLyric = "";
        private String previousLyric = "";
        private long songId;
        private int currentPosition = 0;
        
        public LyricsDisplay(long songId, List<LyricsParser.LyricLine> lyrics, List<LyricsParser.WordLyric> wordLyrics) {
            this.songId = songId;
            this.lyrics = lyrics;
            this.wordLyrics = wordLyrics;
        }
        
        public void updatePosition(int position) {
            this.currentPosition = position;
            String newLyric = LyricsParser.getCurrentLyric(lyrics, position);
            
            if (!newLyric.equals(currentLyric)) {
                previousLyric = currentLyric;
                currentLyric = newLyric;
            }
        }
        
        public String getCurrentLyric() {
            return currentLyric;
        }
        
        public String getPreviousLyric() {
            return previousLyric;
        }
        
        public List<String> getCurrentWords() {
            return LyricsParser.getCurrentWords(wordLyrics, currentPosition);
        }
        
        public boolean hasLyrics() {
            return lyrics != null && !lyrics.isEmpty();
        }
    }
    
    public static void setLyricsForPlayer(ServerPlayer player, long songId, 
                                         List<LyricsParser.LyricLine> lyrics, 
                                         List<LyricsParser.WordLyric> wordLyrics) {
        LyricsDisplay display = new LyricsDisplay(songId, lyrics, wordLyrics);
        playerLyrics.put(player.getUUID(), display);
        
        if (displayMode == DisplayMode.INVENTORY) {
            updateInventoryDisplay(player, display);
        }
    }
    
    public static void clearLyricsForPlayer(ServerPlayer player) {
        UUID playerId = player.getUUID();
        playerLyrics.remove(playerId);
        lastChatLyric.remove(playerId); // 清除聊天歌词跟踪
        
        if (displayMode == DisplayMode.INVENTORY) {
            clearInventoryDisplay(player);
        }
    }
    
    public static void setDisplayMode(DisplayMode mode) {
        displayMode = mode;
        
        // 切换模式时清除所有显示
        for (UUID playerId : playerLyrics.keySet()) {
            ServerPlayer player = getPlayerById(playerId);
            if (player != null) {
                clearInventoryDisplay(player);
            }
        }
    }
    
    public static DisplayMode getDisplayMode() {
        return displayMode;
    }

    public static void setLyricsEnabled(ServerPlayer player, boolean enabled) {
        playerLyricsEnabled.put(player.getUUID(), enabled);
        if (!enabled) {
            clearLyricsForPlayer(player);
        }
    }

    public static boolean isLyricsEnabled(ServerPlayer player) {
        return playerLyricsEnabled.getOrDefault(player.getUUID(), false);
    }
    
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            for (Map.Entry<UUID, LyricsDisplay> entry : playerLyrics.entrySet()) {
                ServerPlayer player = getPlayerById(entry.getKey());
                LyricsDisplay display = entry.getValue();
                
                if (player != null && display != null && playerLyricsEnabled.getOrDefault(player.getUUID(), false)) {
                    // 根据显示模式更新显示
                    if (displayMode == DisplayMode.INVENTORY) {
                        updateInventoryDisplay(player, display);
                    }
                    // 聊天模式由专门的聊天更新方法处理，避免重复输出
                }
            }
        }
    }
    
    private static void updateInventoryDisplay(ServerPlayer player, LyricsDisplay display) {
        if (display.hasLyrics()) {
            String currentLyric = display.getCurrentLyric();
            if (!currentLyric.isEmpty()) {
                // 使用ActionBar在物品栏上方显示歌词
                Component lyricComponent = Component.literal("§6♪ §e" + currentLyric + " §6♪");
                player.displayClientMessage(lyricComponent, true);
            }
        }
    }
    
    private static void clearInventoryDisplay(ServerPlayer player) {
        // 清除ActionBar上的歌词显示（发送空消息）
        player.displayClientMessage(Component.empty(), true);
    }
    
    private static void updateChatDisplay(ServerPlayer player, LyricsDisplay display) {
        if (display.hasLyrics()) {
            String currentLyric = display.getCurrentLyric();
            String previousLyric = display.getPreviousLyric();
            
            if (!currentLyric.isEmpty() && !currentLyric.equals(previousLyric)) {
                // 只在歌词变化时发送到聊天框
                player.sendSystemMessage(Component.literal("§a♪ §f" + currentLyric + " §a♪"));
            }
        }
    }
    
    private static ServerPlayer getPlayerById(UUID playerId) {
        // 通过MinecraftServer获取玩家实例
        try {
            // 在1.20.1中，需要通过ServerLifecycleHooks获取服务器实例
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                return server.getPlayerList().getPlayer(playerId);
            }
        } catch (Exception e) {
            System.err.println("获取玩家实例失败: " + e.getMessage());
        }
        return null;
    }
    
    public static void syncWithAudioService(int position, boolean playing, long songId) {
        // 由AudioService调用，实时同步播放位置
        // 只同步给启用了歌词显示且正在播放相同歌曲的玩家
        for (Map.Entry<UUID, LyricsDisplay> entry : playerLyrics.entrySet()) {
            UUID playerId = entry.getKey();
            LyricsDisplay display = entry.getValue();
            
            // 检查玩家是否启用了歌词显示且正在播放相同歌曲
            if (playerLyricsEnabled.getOrDefault(playerId, false) && 
                display.songId == songId && playing) {
                
                // 保存当前歌词用于变化检测
                String currentLyricBeforeUpdate = display.getCurrentLyric();
                
                // 更新歌词位置（内部会处理歌词变化检测）
                display.updatePosition(position);
                
                // 获取更新后的歌词
                String currentLyricAfterUpdate = display.getCurrentLyric();
                
                // 如果处于聊天模式且歌词有变化，更新聊天显示
                if (displayMode == DisplayMode.CHAT && 
                    !currentLyricAfterUpdate.equals(currentLyricBeforeUpdate)) {
                    
                    ServerPlayer player = getPlayerById(playerId);
                    if (player != null) {
                        // 检查是否与上次显示的聊天歌词相同，避免重复
                        String lastDisplayed = lastChatLyric.get(playerId);
                        if (!currentLyricAfterUpdate.equals(lastDisplayed)) {
                            updateChatDisplay(player, display);
                            lastChatLyric.put(playerId, currentLyricAfterUpdate);
                        }
                    }
                }
            }
        }
    }
    
    public static void updateAllDisplays() {
        for (Map.Entry<UUID, LyricsDisplay> entry : playerLyrics.entrySet()) {
            ServerPlayer player = getPlayerById(entry.getKey());
            LyricsDisplay display = entry.getValue();
            
            if (player != null && display != null) {
                if (displayMode == DisplayMode.INVENTORY) {
                    updateInventoryDisplay(player, display);
                }
            }
        }
    }
    
    // 从MusicService获取歌词并设置显示
    public static void loadAndDisplayLyrics(ServerPlayer player, long songId) {
        try {
            MusicService musicService = NeteaseCloudMusicAPI.getMusicService();
            if (musicService != null) {
                var lyricResult = musicService.getLyric(songId);
                if (lyricResult.has("code") && lyricResult.get("code").getAsInt() == 200) {
                    
                    String lrcContent = "";
                    String yrcContent = "";
                    
                    if (lyricResult.has("lrc") && lyricResult.get("lrc").isJsonObject()) {
                        var lrc = lyricResult.get("lrc").getAsJsonObject();
                        if (lrc.has("lyric")) {
                            lrcContent = lrc.get("lyric").getAsString();
                        }
                    }
                    
                    if (lyricResult.has("yrc") && lyricResult.get("yrc").isJsonObject()) {
                        var yrc = lyricResult.get("yrc").getAsJsonObject();
                        if (yrc.has("lyric")) {
                            yrcContent = yrc.get("lyric").getAsString();
                        }
                    }
                    
                    List<LyricsParser.LyricLine> standardLyrics = LyricsParser.parseStandardLyrics(lrcContent);
                    List<LyricsParser.WordLyric> wordLyrics = LyricsParser.parseWordLyrics(yrcContent);
                    
                    setLyricsForPlayer(player, songId, standardLyrics, wordLyrics);
                }
            }
        } catch (Exception e) {
            System.err.println("加载歌词失败: " + e.getMessage());
            player.sendSystemMessage(Component.literal("§c加载歌词失败"));
        }
    }
}