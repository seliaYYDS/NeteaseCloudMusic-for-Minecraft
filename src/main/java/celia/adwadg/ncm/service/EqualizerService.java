package celia.adwadg.ncm.service;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EqualizerService {
    
    // 均衡器频段定义
    public enum FrequencyBand {
        BASS(60, "低音"),
        LOW_MID(250, "中低音"),
        MID(1000, "中音"),
        HIGH_MID(4000, "中高音"),
        TREBLE(16000, "高音");
        
        private final int frequency;
        private final String displayName;
        
        FrequencyBand(int frequency, String displayName) {
            this.frequency = frequency;
            this.displayName = displayName;
        }
        
        public int getFrequency() {
            return frequency;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    // 预设均衡器配置
    public enum EQPreset {
        FLAT("平坦", new float[]{0.0f, 0.0f, 0.0f, 0.0f, 0.0f}),
        BASS_BOOST("低音增强", new float[]{6.0f, 3.0f, 0.0f, -2.0f, -3.0f}),
        TREBLE_BOOST("高音增强", new float[]{-3.0f, -2.0f, 0.0f, 3.0f, 6.0f}),
        VOCAL("人声突出", new float[]{-2.0f, 0.0f, 4.0f, 2.0f, -1.0f}),
        ROCK("摇滚", new float[]{4.0f, 2.0f, 0.0f, 2.0f, 4.0f}),
        JAZZ("爵士", new float[]{3.0f, 1.0f, -1.0f, 1.0f, 3.0f}),
        CLASSICAL("古典", new float[]{2.0f, 1.0f, 0.0f, 1.0f, 2.0f});
        
        private final String displayName;
        private final float[] gains;
        
        EQPreset(String displayName, float[] gains) {
            this.displayName = displayName;
            this.gains = gains;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public float[] getGains() {
            return gains;
        }
    }
    
    private static final Map<UUID, float[]> playerEQSettings = new ConcurrentHashMap<>();
    private static final Map<String, EQPreset> presetCache = new HashMap<>();
    
    static {
        // 初始化预设缓存
        for (EQPreset preset : EQPreset.values()) {
            presetCache.put(preset.name().toLowerCase(), preset);
        }
    }
    
    public EqualizerService() {
        // 初始化默认均衡器设置
    }
    
    /**
     * 获取玩家的均衡器设置
     */
    public static float[] getEQSettings(ServerPlayer player) {
        return playerEQSettings.getOrDefault(player.getUUID(), new float[]{0.0f, 0.0f, 0.0f, 0.0f, 0.0f});
    }
    
    /**
     * 设置单个频段的增益
     */
    public static JsonObject setBandGain(ServerPlayer player, FrequencyBand band, float gain) {
        float[] eqSettings = getEQSettings(player);
        eqSettings[band.ordinal()] = Math.max(-12.0f, Math.min(12.0f, gain));
        playerEQSettings.put(player.getUUID(), eqSettings);
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", band.getDisplayName() + "增益已设置为: " + gain + "dB");
        return result;
    }
    
    /**
     * 设置预设均衡器
     */
    public static JsonObject setEQPreset(ServerPlayer player, String presetName) {
        EQPreset preset = presetCache.get(presetName.toLowerCase());
        if (preset == null) {
            JsonObject result = new JsonObject();
            result.addProperty("code", 500);
            result.addProperty("error", "未知的均衡器预设: " + presetName);
            return result;
        }
        
        playerEQSettings.put(player.getUUID(), preset.getGains());
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", "均衡器预设已设置为: " + preset.getDisplayName());
        return result;
    }
    
    /**
     * 重置均衡器为平坦
     */
    public static JsonObject resetEQ(ServerPlayer player) {
        playerEQSettings.put(player.getUUID(), EQPreset.FLAT.getGains());
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        result.addProperty("message", "均衡器已重置为平坦");
        return result;
    }
    
    /**
     * 获取当前均衡器状态
     */
    public static JsonObject getEQStatus(ServerPlayer player) {
        float[] eqSettings = getEQSettings(player);
        
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        
        JsonObject bands = new JsonObject();
        for (FrequencyBand band : FrequencyBand.values()) {
            bands.addProperty(band.name(), eqSettings[band.ordinal()]);
        }
        result.add("bands", bands);
        
        return result;
    }
    
    /**
     * 应用均衡器效果到音频数据（需要在AudioService中调用）
     */
    public static float applyEQ(float sample, float[] eqSettings, float sampleRate) {
        // 这里需要实现实际的均衡器算法
        // 由于JavaZoom播放器的限制，这是一个简化版本
        // 在实际应用中，应该使用专业的DSP库来实现多频段均衡器
        
        // 简单的主增益调整（简化实现）
        float overallGain = 1.0f;
        for (float gain : eqSettings) {
            overallGain *= (float) Math.pow(10.0, gain / 20.0); // dB to linear
        }
        
        return sample * overallGain;
    }
    
    /**
     * 清理玩家的均衡器设置
     */
    public static void clearEQSettings(ServerPlayer player) {
        playerEQSettings.remove(player.getUUID());
    }
    
    /**
     * 获取所有可用的预设列表
     */
    public static JsonObject getPresetList() {
        JsonObject result = new JsonObject();
        result.addProperty("code", 200);
        
        JsonObject presets = new JsonObject();
        for (EQPreset preset : EQPreset.values()) {
            presets.addProperty(preset.name(), preset.getDisplayName());
        }
        result.add("presets", presets);
        
        return result;
    }
}