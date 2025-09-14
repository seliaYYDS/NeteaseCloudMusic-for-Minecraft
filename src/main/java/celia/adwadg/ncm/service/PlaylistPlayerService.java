package celia.adwadg.ncm.service;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PlaylistPlayerService {
    
    private static final Map<UUID, PlaylistState> playerPlaylists = new ConcurrentHashMap<>();
    
    public enum PlayOrder {
        SEQUENTIAL,    // 顺序播放
        SHUFFLE,       // 随机播放
        REPEAT_ONE,    // 单曲循环
        REPEAT_ALL     // 列表循环
    }
    
    public static class PlaylistState {
        public long playlistId;
        public List<Long> songIds;
        private int currentIndex;
        private PlayOrder playOrder;
        private boolean isPlaying;
        
        public PlaylistState(long playlistId, List<Long> songIds) {
            this.playlistId = playlistId;
            this.songIds = new ArrayList<>(songIds);
            this.currentIndex = 0;
            this.playOrder = PlayOrder.SEQUENTIAL;
            this.isPlaying = false;
        }
        
        public long getCurrentSongId() {
            if (songIds.isEmpty() || currentIndex < 0 || currentIndex >= songIds.size()) {
                return -1;
            }
            return songIds.get(currentIndex);
        }
        
        public boolean hasNext() {
            if (songIds.isEmpty()) return false;
            
            switch (playOrder) {
                case REPEAT_ONE:
                    return true;
                case SEQUENTIAL:
                case REPEAT_ALL:
                    return currentIndex < songIds.size() - 1 || playOrder == PlayOrder.REPEAT_ALL;
                case SHUFFLE:
                    return songIds.size() > 1;
                default:
                    return false;
            }
        }
        
        public boolean hasPrevious() {
            if (songIds.isEmpty()) return false;
            
            switch (playOrder) {
                case REPEAT_ONE:
                    return true;
                case SEQUENTIAL:
                case REPEAT_ALL:
                    return currentIndex > 0 || playOrder == PlayOrder.REPEAT_ALL;
                case SHUFFLE:
                    return songIds.size() > 1;
                default:
                    return false;
            }
        }
        
        public long getNextSong() {
            if (songIds.isEmpty()) return -1;
            
            switch (playOrder) {
                case REPEAT_ONE:
                    return getCurrentSongId();
                case SEQUENTIAL:
                    currentIndex++;
                    if (currentIndex >= songIds.size()) {
                        currentIndex = 0; // 循环到开头
                    }
                    break;
                case REPEAT_ALL:
                    currentIndex = (currentIndex + 1) % songIds.size();
                    break;
                case SHUFFLE:
                    if (songIds.size() > 1) {
                        int newIndex;
                        do {
                            newIndex = new Random().nextInt(songIds.size());
                        } while (newIndex == currentIndex);
                        currentIndex = newIndex;
                    }
                    break;
            }
            
            return getCurrentSongId();
        }
        
        public long getPreviousSong() {
            if (songIds.isEmpty()) return -1;
            
            switch (playOrder) {
                case REPEAT_ONE:
                    return getCurrentSongId();
                case SEQUENTIAL:
                    currentIndex--;
                    if (currentIndex < 0) {
                        currentIndex = songIds.size() - 1; // 循环到末尾
                    }
                    break;
                case REPEAT_ALL:
                    currentIndex = (currentIndex - 1 + songIds.size()) % songIds.size();
                    break;
                case SHUFFLE:
                    if (songIds.size() > 1) {
                        int newIndex;
                        do {
                            newIndex = new Random().nextInt(songIds.size());
                        } while (newIndex == currentIndex);
                        currentIndex = newIndex;
                    }
                    break;
            }
            
            return getCurrentSongId();
        }
        
        public void setPlayOrder(PlayOrder order) {
            this.playOrder = order;
        }
        
        public PlayOrder getPlayOrder() {
            return playOrder;
        }
        
        public void shuffle() {
            if (songIds.size() > 1) {
                Collections.shuffle(songIds);
                // 保持当前歌曲在播放列表中的位置不变
                long currentSong = getCurrentSongId();
                if (currentSong != -1) {
                    int newIndex = songIds.indexOf(currentSong);
                    if (newIndex != -1) {
                        currentIndex = newIndex;
                    }
                }
            }
        }
        
        public void sortById() {
            Collections.sort(songIds);
            // 更新当前索引
            long currentSong = getCurrentSongId();
            if (currentSong != -1) {
                currentIndex = songIds.indexOf(currentSong);
            }
        }
        
        public int getTotalSongs() {
            return songIds.size();
        }
        
        public int getCurrentPosition() {
            return currentIndex + 1;
        }
        
        public boolean isPlaying() {
            return isPlaying;
        }
        
        public void setPlaying(boolean playing) {
            isPlaying = playing;
        }
        
        public void setCurrentSong(long songId) {
            int index = songIds.indexOf(songId);
            if (index != -1) {
                this.currentIndex = index;
            }
        }
    }
    
    public static JsonObject loadPlaylist(ServerPlayer player, long playlistId) throws IOException {
        MusicService musicService = NeteaseCloudMusicAPI.getMusicService();
        JsonObject playlistDetail = musicService.getPlaylistDetail(playlistId);
        
        if (playlistDetail.has("code") && playlistDetail.get("code").getAsInt() == 200 &&
            playlistDetail.has("playlist")) {
            
            JsonObject playlist = playlistDetail.getAsJsonObject("playlist");
            if (playlist.has("trackIds")) {
                JsonArray trackIds = playlist.getAsJsonArray("trackIds");
                List<Long> songIds = new ArrayList<>();
                
                for (JsonElement track : trackIds) {
                    if (track.isJsonObject()) {
                        JsonObject trackObj = track.getAsJsonObject();
                        if (trackObj.has("id")) {
                            songIds.add(trackObj.get("id").getAsLong());
                        }
                    }
                }
                
                PlaylistState state = new PlaylistState(playlistId, songIds);
                playerPlaylists.put(player.getUUID(), state);
                
                // 自动播放第一首歌曲
                if (!songIds.isEmpty()) {
                    AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
                    JsonObject playResult = audioService.playSong(songIds.get(0), 128000, player);
                    
                    if (playResult.get("code").getAsInt() == 200) {
                        state.setPlaying(true);
                        JsonObject result = new JsonObject();
                        result.addProperty("code", 200);
                        result.addProperty("message", "歌单加载成功，正在播放第一首歌曲");
                        result.addProperty("playlistName", playlist.has("name") ? playlist.get("name").getAsString() : "未知歌单");
                        result.addProperty("totalSongs", songIds.size());
                        result.addProperty("currentSongId", songIds.get(0));
                        return result;
                    }
                }
                
                JsonObject result = new JsonObject();
                result.addProperty("code", 200);
                result.addProperty("message", "歌单加载成功，共 " + songIds.size() + " 首歌曲");
                result.addProperty("playlistName", playlist.has("name") ? playlist.get("name").getAsString() : "未知歌单");
                result.addProperty("totalSongs", songIds.size());
                return result;
            }
        }
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 500);
        result.addProperty("error", "无法加载歌单或歌单为空");
        return result;
    }
    
    public static PlaylistState getPlayerPlaylist(ServerPlayer player) {
        return playerPlaylists.get(player.getUUID());
    }
    
    public static void clearPlaylist(ServerPlayer player) {
        playerPlaylists.remove(player.getUUID());
    }
    
    public static JsonObject playSongFromPlaylist(ServerPlayer player, long songId) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "请先加载歌单");
            return result;
        }
        
        // 检查歌曲是否在歌单中
        if (!state.songIds.contains(songId)) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "歌曲不在当前歌单中");
            return result;
        }
        
        // 设置当前播放位置
        state.setCurrentSong(songId);
        
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        
        try {
            JsonObject playResult = audioService.playSong(songId, 128000, player);
            if (playResult.get("code").getAsInt() == 200) {
                state.setPlaying(true);
                JsonObject result = new JsonObject();
                result.addProperty("code", 200);
                result.addProperty("message", "正在播放歌曲: " + songId);
                result.addProperty("songId", songId);
                result.addProperty("position", state.getCurrentPosition());
                result.addProperty("total", state.getTotalSongs());
                return result;
            }
            return playResult;
        } catch (IOException e) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "播放失败: " + e.getMessage());
            return result;
        }
    }
    
    public static JsonObject playNext(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null || !state.hasNext()) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "没有下一首歌曲或歌单未加载");
            return result;
        }
        
        long nextSongId = state.getNextSong();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        
        try {
            JsonObject playResult = audioService.playSong(nextSongId, 128000, player);
            if (playResult.get("code").getAsInt() == 200) {
                state.setPlaying(true);
                JsonObject result = new JsonObject();
                result.addProperty("code", 200);
                result.addProperty("message", "正在播放下一首歌曲: " + nextSongId);
                result.addProperty("songId", nextSongId);
                result.addProperty("position", state.getCurrentPosition());
                result.addProperty("total", state.getTotalSongs());
                return result;
            }
            return playResult;
        } catch (IOException e) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "播放失败: " + e.getMessage());
            return result;
        }
    }
    
    public static JsonObject playPrevious(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null || !state.hasPrevious()) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "没有上一首歌曲或歌单未加载");
            return result;
        }
        
        long prevSongId = state.getPreviousSong();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        
        try {
            JsonObject playResult = audioService.playSong(prevSongId, 128000, player);
            if (playResult.get("code").getAsInt() == 200) {
                state.setPlaying(true);
                JsonObject result = new JsonObject();
                result.addProperty("code", 200);
                result.addProperty("message", "正在播放上一首歌曲: " + prevSongId);
                result.addProperty("songId", prevSongId);
                result.addProperty("position", state.getCurrentPosition());
                result.addProperty("total", state.getTotalSongs());
                return result;
            }
            return playResult;
        } catch (IOException e) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "播放失败: " + e.getMessage());
            return result;
        }
    }
    
    public static JsonObject setPlayOrder(ServerPlayer player, PlayOrder order) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "请先加载歌单");
            return result;
        }
        
        state.setPlayOrder(order);
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", "播放顺序已设置为: " + getOrderName(order));
        return result;
    }
    
    public static JsonObject shufflePlaylist(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "请先加载歌单");
            return result;
        }
        
        state.shuffle();
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", "歌单已随机排序");
        result.addProperty("currentPosition", state.getCurrentPosition());
        return result;
    }
    
    public static JsonObject sortPlaylist(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "请先加载歌单");
            return result;
        }
        
        state.sortById();
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", "歌单已按ID排序");
        result.addProperty("currentPosition", state.getCurrentPosition());
        return result;
    }
    
    public static JsonObject getPlaylistStatus(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "没有加载的歌单");
            return result;
        }
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("playlistId", state.playlistId);
        result.addProperty("currentSongId", state.getCurrentSongId());
        result.addProperty("currentPosition", state.getCurrentPosition());
        result.addProperty("totalSongs", state.getTotalSongs());
        result.addProperty("playOrder", getOrderName(state.getPlayOrder()));
        result.addProperty("isPlaying", state.isPlaying());
        return result;
    }
    
    private static String getOrderName(PlayOrder order) {
        switch (order) {
            case SEQUENTIAL: return "顺序播放";
            case SHUFFLE: return "随机播放";
            case REPEAT_ONE: return "单曲循环";
            case REPEAT_ALL: return "列表循环";
            default: return "未知";
        }
    }
    
    // 自动播放下一首歌曲（由AudioService在播放结束时调用）
    public static void autoPlayNext(ServerPlayer player) {
        PlaylistState state = getPlayerPlaylist(player);
        if (state != null && state.isPlaying() && state.hasNext()) {
            long nextSongId = state.getNextSong();
            AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
            
            try {
                // 获取歌曲详细信息用于BossBar显示
                JsonObject songDetail = audioService.getSongDetail(nextSongId);
                
                // 直接调用playSong方法，它会自动处理BossBar同步
                JsonObject playResult = audioService.playSong(nextSongId, 128000, player);
                
                if (playResult.get("code").getAsInt() == 200) {
                    state.setPlaying(true);
                    System.out.println("自动播放下一首歌曲: " + nextSongId + ", 位置: " + state.getCurrentPosition() + "/" + state.getTotalSongs());
                    
                    // 确保BossBar信息同步更新
                    if (songDetail != null && songDetail.has("songs")) {
                        JsonArray songs = songDetail.getAsJsonArray("songs");
                        if (songs.size() > 0) {
                            JsonObject song = songs.get(0).getAsJsonObject();
                            String songName = song.has("name") ? song.get("name").getAsString() : "未知歌曲";
                            String artists = "未知艺人";
                            
                            if (song.has("ar")) {
                                JsonArray artistsArray = song.getAsJsonArray("ar");
                                StringBuilder artistsBuilder = new StringBuilder();
                                for (JsonElement artist : artistsArray) {
                                    if (artistsBuilder.length() > 0) artistsBuilder.append(", ");
                                    artistsBuilder.append(artist.getAsJsonObject().get("name").getAsString());
                                }
                                artists = artistsBuilder.toString();
                            }
                            
                            // 强制更新BossBar信息
                            celia.adwadg.ncm.NeteaseCloudMusicAPI.getBossBarService().updateSongInfo(
                                songName, artists, 0, 180000, true
                            );
                        }
                    }
                }
            } catch (IOException e) {
                System.err.println("自动播放下一首失败: " + e.getMessage());
            }
        }
    }
}