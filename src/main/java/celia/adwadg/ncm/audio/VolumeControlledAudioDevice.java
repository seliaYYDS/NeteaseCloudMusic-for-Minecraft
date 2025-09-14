package celia.adwadg.ncm.audio;

import audio.javazoom.jl.jl.player.JavaSoundAudioDevice;
import audio.javazoom.jl.jl.decoder.JavaLayerException;

/**
 * 支持音量控制的音频设备
 */
public class VolumeControlledAudioDevice extends JavaSoundAudioDevice {
    
    private float volume = 1.0f;
    
    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
    }
    
    public float getVolume() {
        return volume;
    }
    
    @Override
    protected void writeImpl(short[] samples, int offs, int len) throws JavaLayerException {
        // 应用音量控制
        if (volume != 1.0f) {
            for (int i = offs; i < offs + len; i++) {
                samples[i] = (short) (samples[i] * volume);
            }
        }
        
        // 调用父类方法进行实际播放
        super.writeImpl(samples, offs, len);
    }
}