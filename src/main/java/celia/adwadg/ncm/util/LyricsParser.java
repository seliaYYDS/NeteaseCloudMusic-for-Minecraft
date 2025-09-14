package celia.adwadg.ncm.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LyricsParser {
    
    public static class LyricLine {
        private final long time;
        private final String text;
        
        public LyricLine(long time, String text) {
            this.time = time;
            this.text = text;
        }
        
        public long getTime() {
            return time;
        }
        
        public String getText() {
            return text;
        }
        
        @Override
        public String toString() {
            return "[" + time + "ms] " + text;
        }
    }
    
    public static class WordLyric {
        private final long startTime;
        private final long duration;
        private final String word;
        
        public WordLyric(long startTime, long duration, String word) {
            this.startTime = startTime;
            this.duration = duration;
            this.word = word;
        }
        
        public long getStartTime() {
            return startTime;
        }
        
        public long getDuration() {
            return duration;
        }
        
        public String getWord() {
            return word;
        }
        
        @Override
        public String toString() {
            return "[" + startTime + "-" + (startTime + duration) + "ms] " + word;
        }
    }
    
    public static List<LyricLine> parseStandardLyrics(String lyrics) {
        List<LyricLine> result = new ArrayList<>();
        if (lyrics == null || lyrics.trim().isEmpty()) {
            return result;
        }
        
        String[] lines = lyrics.split("\\r?\\n");
        Pattern pattern = Pattern.compile("\\[(\\d+):(\\d+)\\.(\\d+)\\]");
        
        for (String line : lines) {
            Matcher matcher = pattern.matcher(line);
            if (matcher.find()) {
                try {
                    int minutes = Integer.parseInt(matcher.group(1));
                    int seconds = Integer.parseInt(matcher.group(2));
                    int milliseconds = Integer.parseInt(matcher.group(3));
                    
                    long totalMs = minutes * 60000L + seconds * 1000L + milliseconds;
                    String text = line.substring(matcher.end()).trim();
                    
                    if (!text.isEmpty()) {
                        result.add(new LyricLine(totalMs, text));
                    }
                } catch (NumberFormatException e) {
                    // 忽略格式错误的行
                }
            }
        }
        
        return result;
    }
    
    public static List<WordLyric> parseWordLyrics(String yrcLyrics) {
        List<WordLyric> result = new ArrayList<>();
        if (yrcLyrics == null || yrcLyrics.trim().isEmpty()) {
            return result;
        }
        
        Pattern pattern = Pattern.compile("\\[(\\d+),(\\d+)\\]\\((\\d+),(\\d+),(\\d+)\\)([^\\[]+)");
        Matcher matcher = pattern.matcher(yrcLyrics);
        
        while (matcher.find()) {
            try {
                long lineStartTime = Long.parseLong(matcher.group(1));
                long lineDuration = Long.parseLong(matcher.group(2));
                long wordStartTime = Long.parseLong(matcher.group(3));
                long wordDuration = Long.parseLong(matcher.group(4)) * 10L; // 厘秒转毫秒
                String word = matcher.group(6).trim();
                
                if (!word.isEmpty()) {
                    result.add(new WordLyric(wordStartTime, wordDuration, word));
                }
            } catch (NumberFormatException e) {
                // 忽略格式错误的词
            }
        }
        
        return result;
    }
    
    public static JsonObject parseYrcMetadata(String yrcLyrics) {
        JsonObject metadata = new JsonObject();
        if (yrcLyrics == null || yrcLyrics.trim().isEmpty()) {
            return metadata;
        }
        
        String[] lines = yrcLyrics.split("\\r?\\n");
        for (String line : lines) {
            if (line.startsWith("{") && line.endsWith("}")) {
                try {
                    JsonElement element = JsonParser.parseString(line);
                    if (element.isJsonObject()) {
                        JsonObject obj = element.getAsJsonObject();
                        if (obj.has("t") && obj.has("c")) {
                            metadata.add(String.valueOf(obj.get("t").getAsLong()), obj);
                        }
                    }
                } catch (Exception e) {
                    // 忽略解析错误
                }
            }
        }
        
        return metadata;
    }
    
    public static String formatTime(long milliseconds) {
        long minutes = milliseconds / 60000;
        long seconds = (milliseconds % 60000) / 1000;
        long ms = milliseconds % 1000;
        return String.format("%02d:%02d.%03d", minutes, seconds, ms);
    }
    
    public static long parseTime(String timeString) {
        Pattern pattern = Pattern.compile("(\\d+):(\\d+)\\.(\\d+)");
        Matcher matcher = pattern.matcher(timeString);
        
        if (matcher.find()) {
            try {
                int minutes = Integer.parseInt(matcher.group(1));
                int seconds = Integer.parseInt(matcher.group(2));
                int milliseconds = Integer.parseInt(matcher.group(3));
                return minutes * 60000L + seconds * 1000L + milliseconds;
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }
    
    public static String getCurrentLyric(List<LyricLine> lyrics, long currentTime) {
        if (lyrics == null || lyrics.isEmpty()) {
            return "";
        }
        
        for (int i = lyrics.size() - 1; i >= 0; i--) {
            if (currentTime >= lyrics.get(i).getTime()) {
                return lyrics.get(i).getText();
            }
        }
        
        return lyrics.get(0).getText();
    }
    
    public static List<String> getCurrentWords(List<WordLyric> wordLyrics, long currentTime) {
        List<String> currentWords = new ArrayList<>();
        if (wordLyrics == null || wordLyrics.isEmpty()) {
            return currentWords;
        }
        
        for (WordLyric word : wordLyrics) {
            if (currentTime >= word.getStartTime() && 
                currentTime <= word.getStartTime() + word.getDuration()) {
                currentWords.add(word.getWord());
            }
        }
        
        return currentWords;
    }
}