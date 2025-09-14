package celia.adwadg.ncm.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public class MusicMetadataUtil {
    
    public static class ArtistInfo {
        private final long id;
        private final String name;
        private final String picUrl;
        private final List<String> alias;
        
        public ArtistInfo(long id, String name, String picUrl, List<String> alias) {
            this.id = id;
            this.name = name;
            this.picUrl = picUrl;
            this.alias = alias;
        }
        
        public long getId() { return id; }
        public String getName() { return name; }
        public String getPicUrl() { return picUrl; }
        public List<String> getAlias() { return alias; }
        
        @Override
        public String toString() {
            return "ArtistInfo{id=" + id + ", name='" + name + "', picUrl='" + picUrl + "', alias=" + alias + "}";
        }
    }
    
    public static class AlbumInfo {
        private final long id;
        private final String name;
        private final String picUrl;
        private final long publishTime;
        private final List<ArtistInfo> artists;
        
        public AlbumInfo(long id, String name, String picUrl, long publishTime, List<ArtistInfo> artists) {
            this.id = id;
            this.name = name;
            this.picUrl = picUrl;
            this.publishTime = publishTime;
            this.artists = artists;
        }
        
        public long getId() { return id; }
        public String getName() { return name; }
        public String getPicUrl() { return picUrl; }
        public long getPublishTime() { return publishTime; }
        public List<ArtistInfo> getArtists() { return artists; }
        
        @Override
        public String toString() {
            return "AlbumInfo{id=" + id + ", name='" + name + "', picUrl='" + picUrl + 
                   "', publishTime=" + publishTime + ", artists=" + artists + "}";
        }
    }
    
    public static class SongInfo {
        private final long id;
        private final String name;
        private final List<ArtistInfo> artists;
        private final AlbumInfo album;
        private final long duration;
        private final int fee;
        private final long mvId;
        private final List<String> alias;
        
        public SongInfo(long id, String name, List<ArtistInfo> artists, AlbumInfo album, 
                       long duration, int fee, long mvId, List<String> alias) {
            this.id = id;
            this.name = name;
            this.artists = artists;
            this.album = album;
            this.duration = duration;
            this.fee = fee;
            this.mvId = mvId;
            this.alias = alias;
        }
        
        public long getId() { return id; }
        public String getName() { return name; }
        public List<ArtistInfo> getArtists() { return artists; }
        public AlbumInfo getAlbum() { return album; }
        public long getDuration() { return duration; }
        public int getFee() { return fee; }
        public long getMvId() { return mvId; }
        public List<String> getAlias() { return alias; }
        
        @Override
        public String toString() {
            return "SongInfo{id=" + id + ", name='" + name + "', artists=" + artists + 
                   ", album=" + album + ", duration=" + duration + ", fee=" + fee + 
                   ", mvId=" + mvId + ", alias=" + alias + "}";
        }
    }
    
    public static ArtistInfo parseArtist(JsonObject artistJson) {
        if (artistJson == null) return null;
        
        long id = artistJson.has("id") ? artistJson.get("id").getAsLong() : 0;
        String name = artistJson.has("name") ? artistJson.get("name").getAsString() : "";
        String picUrl = artistJson.has("picUrl") ? artistJson.get("picUrl").getAsString() : "";
        
        List<String> alias = new ArrayList<>();
        if (artistJson.has("alias")) {
            JsonArray aliasArray = artistJson.getAsJsonArray("alias");
            for (JsonElement element : aliasArray) {
                alias.add(element.getAsString());
            }
        }
        
        return new ArtistInfo(id, name, picUrl, alias);
    }
    
    public static AlbumInfo parseAlbum(JsonObject albumJson) {
        if (albumJson == null) return null;
        
        long id = albumJson.has("id") ? albumJson.get("id").getAsLong() : 0;
        String name = albumJson.has("name") ? albumJson.get("name").getAsString() : "";
        String picUrl = albumJson.has("picUrl") ? albumJson.get("picUrl").getAsString() : "";
        long publishTime = albumJson.has("publishTime") ? albumJson.get("publishTime").getAsLong() : 0;
        
        List<ArtistInfo> artists = new ArrayList<>();
        if (albumJson.has("artists")) {
            JsonArray artistsArray = albumJson.getAsJsonArray("artists");
            for (JsonElement element : artistsArray) {
                artists.add(parseArtist(element.getAsJsonObject()));
            }
        }
        
        return new AlbumInfo(id, name, picUrl, publishTime, artists);
    }
    
    public static SongInfo parseSong(JsonObject songJson) {
        if (songJson == null) return null;
        
        long id = songJson.has("id") ? songJson.get("id").getAsLong() : 0;
        String name = songJson.has("name") ? songJson.get("name").getAsString() : "";
        long duration = songJson.has("dt") ? songJson.get("dt").getAsLong() : 0;
        int fee = songJson.has("fee") ? songJson.get("fee").getAsInt() : 0;
        long mvId = songJson.has("mv") ? songJson.get("mv").getAsLong() : 0;
        
        List<ArtistInfo> artists = new ArrayList<>();
        if (songJson.has("ar")) {
            JsonArray artistsArray = songJson.getAsJsonArray("ar");
            for (JsonElement element : artistsArray) {
                artists.add(parseArtist(element.getAsJsonObject()));
            }
        }
        
        AlbumInfo album = null;
        if (songJson.has("al")) {
            album = parseAlbum(songJson.getAsJsonObject("al"));
        }
        
        List<String> alias = new ArrayList<>();
        if (songJson.has("alia")) {
            JsonArray aliasArray = songJson.getAsJsonArray("alia");
            for (JsonElement element : aliasArray) {
                alias.add(element.getAsString());
            }
        }
        
        return new SongInfo(id, name, artists, album, duration, fee, mvId, alias);
    }
    
    public static List<SongInfo> parseSongList(JsonArray songsArray) {
        List<SongInfo> songs = new ArrayList<>();
        if (songsArray == null) return songs;
        
        for (JsonElement element : songsArray) {
            songs.add(parseSong(element.getAsJsonObject()));
        }
        
        return songs;
    }
    
    public static String getArtistsString(List<ArtistInfo> artists) {
        if (artists == null || artists.isEmpty()) return "";
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < artists.size(); i++) {
            if (i > 0) sb.append(" / ");
            sb.append(artists.get(i).getName());
        }
        
        return sb.toString();
    }
    
    public static String formatDuration(long milliseconds) {
        long minutes = milliseconds / 60000;
        long seconds = (milliseconds % 60000) / 1000;
        return String.format("%d:%02d", minutes, seconds);
    }
    
    public static String getFeeType(int fee) {
        switch (fee) {
            case 0: return "免费";
            case 1: return "VIP歌曲";
            case 4: return "购买专辑";
            case 8: return "会员专享";
            default: return "未知(" + fee + ")";
        }
    }
    
    public static boolean isCopyrighted(int fee) {
        return fee != 0;
    }
    
    public static String getSongInfoSummary(SongInfo song) {
        if (song == null) return "";
        
        return String.format("%s - %s (%s)", 
            song.getName(), 
            getArtistsString(song.getArtists()), 
            formatDuration(song.getDuration()));
    }
    
    public static JsonObject createSearchQuery(String keywords, String type, int limit, int offset) {
        JsonObject query = new JsonObject();
        query.addProperty("keywords", keywords);
        query.addProperty("type", type);
        query.addProperty("limit", limit);
        query.addProperty("offset", offset);
        return query;
    }
    
    public static JsonObject createSongDetailQuery(String ids) {
        JsonObject query = new JsonObject();
        query.addProperty("ids", ids);
        return query;
    }
}