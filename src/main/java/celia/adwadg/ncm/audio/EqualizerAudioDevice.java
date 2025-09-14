package celia.adwadg.ncm.audio;

import audio.javazoom.jl.jl.player.JavaSoundAudioDevice;
import audio.javazoom.jl.jl.decoder.JavaLayerException;
import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import celia.adwadg.ncm.service.EqualizerService;
import net.minecraft.server.level.ServerPlayer;

/**
 * 支持均衡器和音量控制的音频设备
 */
public class EqualizerAudioDevice extends JavaSoundAudioDevice {
    
    private float volume = 1.0f;
    private ServerPlayer player;
    
    public EqualizerAudioDevice(ServerPlayer player) {
        this.player = player;
    }
    
    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
    }
    
    public float getVolume() {
        return volume;
    }
    
    @Override
    protected void writeImpl(short[] samples, int offs, int len) throws JavaLayerException {
        // 获取当前均衡器设置
        float[] eqSettings = EqualizerService.getEQSettings(player);
        
        // 调试输出：显示当前均衡器设置
        boolean hasEQ = false;
        for (float gain : eqSettings) {
            if (Math.abs(gain) > 0.1f) {
                hasEQ = true;
                break;
            }
        }
        
        if (hasEQ) {
            System.out.println("Applying EQ settings: BASS=" + eqSettings[0] + "dB, LOW_MID=" + eqSettings[1] + 
                "dB, MID=" + eqSettings[2] + "dB, HIGH_MID=" + eqSettings[3] + "dB, TREBLE=" + eqSettings[4] + "dB");
        }
        
        // 应用均衡器和音量控制
        for (int i = offs; i < offs + len; i++) {
            // 转换为浮点数进行处理
            float sample = samples[i] / 32768.0f;
            
            // 应用均衡器效果
            sample = applyEQ(sample, eqSettings);
            
            // 应用音量控制
            sample *= volume;
            
            // 转换回short
            samples[i] = (short) (sample * 32767.0f);
        }
        
        // 调用父类方法进行实际播放
        super.writeImpl(samples, offs, len);
    }
    
    /**
     * 应用均衡器效果（多频段处理）
     * 使用正确的dB到线性增益转换
     */
    private float applyEQ(float sample, float[] eqSettings) {
        // 应用各频段增益（使用正确的dB到线性增益转换）
        float processed = sample;
        
        // 对每个频段应用增益（dB转换为线性增益）
        for (int i = 0; i < eqSettings.length; i++) {
            float gainDB = eqSettings[i];
            if (Math.abs(gainDB) > 0.1f) { // 只在有显著增益时处理
                float linearGain = (float) Math.pow(10.0, gainDB / 20.0);
                processed *= linearGain;
            }
        }
        
        // 限制输出范围防止削波
        return Math.max(-1.0f, Math.min(1.0f, processed));
    }
}