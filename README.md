# NeteaseCloudMusicAPI - Minecraft Forge Mod

一个基于Binaryify的NeteaseCloudMusicApi的网易云音乐 API 集成模组，为 Minecraft 游戏内提供完整的网易云音乐服务。

## 🎵 功能特性

### 🔐 认证服务
- 手机号登录/注册
- 邮箱登录
- 二维码登录
- 验证码发送与验证
- 登录状态检查
- 自动刷新登录

### 🎶 音乐服务
- 歌曲搜索（支持关键词、类型筛选）
- 歌曲详情获取
- 歌曲播放链接获取（支持音质选择）
- 歌词获取
- 专辑信息
- 艺人信息及作品
- 相似歌曲推荐

### 📋 歌单服务
- 歌单详情
- 歌单歌曲列表
- 个性化推荐歌单
- 相似歌单推荐

### 👤 用户服务
- 用户信息获取
- 用户歌单
- 用户关注/粉丝
- 用户收听记录

### 💬 评论服务
- 歌曲评论获取
- 评论点赞
- 分页评论浏览

### 📺 视频服务
- MV 信息获取
- 艺人 MV 列表
- MV 播放链接

### 📻 电台服务
- 电台节目
- 电台详情
- 推荐电台

### 🔊 音频播放服务
- MP3格式音乐播放
- 播放控制（播放/暂停/停止）
- 音量调节
- 播放状态监控
- 直接URL播放支持
- 多频段均衡器（EQ）支持
- 均衡器预设配置
- 实时音频处理

## 🎮 使用方法

### 在代码中使用API服务

```java
import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import celia.adwadg.ncm.service.AuthService;
import celia.adwadg.ncm.service.MusicService;
import com.google.gson.JsonObject;

// 获取服务实例
AuthService authService = NeteaseCloudMusicAPI.getAuthService();
MusicService musicService = NeteaseCloudMusicAPI.getMusicService();

// 手机登录
try {
    JsonObject result = authService.phoneLogin("手机号", "密码");
    System.out.println("登录结果: " + result);
} catch (IOException e) {
    e.printStackTrace();
}

// 搜索歌曲
try {
    JsonObject searchResult = musicService.search("周杰伦", 30, 0, 1);
    System.out.println("搜索结果: " + searchResult);
} catch (IOException e) {
    e.printStackTrace();
}
```

### 服务方法示例

#### 认证服务
```java
// 邮箱登录
authService.emailLogin("email@example.com", "password");

// 获取二维码登录key
JsonObject qrKey = authService.qrCodeLogin();

// 检查二维码状态  
authService.checkQrCodeStatus("qr_key");

// 获取登录状态
authService.getLoginStatus();

// 退出登录
authService.logout();
```

#### 音乐服务
```java
// 获取歌曲详情
musicService.getSongDetail(歌曲ID);

// 获取歌曲播放链接（128kbps音质）
musicService.getSongUrl(歌曲ID, 128000);

// 检查歌曲是否可用
musicService.checkMusicAvailable(歌曲ID, 128000);

// 获取歌词
musicService.getLyric(歌曲ID);

// 获取专辑信息
musicService.getAlbum(专辑ID);

// 获取艺人信息
musicService.getArtist(艺人ID);
```

#### 音频播放服务
```java
// 获取音频服务实例
AudioService audioService = NeteaseCloudMusicAPI.getAudioService();

// 播放指定歌曲（128kbps音质）
audioService.playSong(歌曲ID, 128000);

// 从URL直接播放音频
audioService.playFromUrl("https://example.com/audio.mp3", "track_id", null, player);

// 暂停播放
audioService.pause();

// 恢复播放
audioService.resume();

// 停止播放
audioService.stop();

// 设置音量（0.0 - 1.0）
audioService.setVolume(0.8f);

// 获取播放状态
audioService.getPlaybackStatus();

// 获取歌曲播放链接
audioService.getSongUrl(歌曲ID, 音质);
```

#### 均衡器服务
```java
// 获取均衡器服务实例
EqualizerService eqService = NeteaseCloudMusicAPI.getEqualizerService();

// 设置均衡器预设
eqService.setEQPreset(player, "rock");

// 设置频段增益
eqService.setBandGain(player, EqualizerService.FrequencyBand.BASS, 6.0f);

// 获取均衡器状态
eqService.getEQStatus(player);

// 重置均衡器
eqService.resetEQ(player);
```

#### 搜索参数说明
```java
// 搜索方法参数
musicService.search(keywords, limit, offset, type);

// type参数类型：
// 1: 单曲
// 10: 专辑  
// 100: 歌手
// 1000: 歌单
// 1002: 用户
// 1004: MV
// 1006: 歌词
// 1009: 电台
```

### 🎮 游戏内命令使用

在 Minecraft 游戏中可以使用以下命令控制音乐播放：

```
# 搜索音乐
/ncmusic search 周杰伦

# 播放歌曲 (自动识别序号或ID)
/ncmusic play 3        # 播放搜索结果的第3首
/ncmusic play 123456   # 播放ID为123456的歌曲

# 控制播放
/ncmusic control pause     # 暂停
/ncmusic control resume    # 恢复  
/ncmusic control stop      # 停止

# 设置音量 (0.0-1.0)
/ncmusic volume 0.8

# 查看播放状态
/ncmusic status

# BossBar显示控制
/ncmusic bossbar show      # 显示BossBar歌曲信息
/ncmusic bossbar hide      # 隐藏BossBar歌曲信息

# 歌词显示控制
/ncmusic lyrics inventory  # 物品栏上方显示歌词
/ncmusic lyrics chat       # 聊天框显示歌词
/ncmusic lyrics off        # 关闭歌词显示
/ncmusic lyrics load <ID>  # 手动加载歌词

# 均衡器设置
/ncmusic equalizer preset <预设名>    # 应用均衡器预设
/ncmusic equalizer band bass <增益>   # 设置低音频段增益(-12~12dB)
/ncmusic equalizer band low_mid <增益> # 设置中低音频段增益
/ncmusic equalizer band mid <增益>     # 设置中音频段增益
/ncmusic equalizer band high_mid <增益> # 设置中高音频段增益
/ncmusic equalizer band treble <增益>  # 设置高音频段增益
/ncmusic equalizer reset               # 重置均衡器
/ncmusic equalizer status              # 查看均衡器状态
/ncmusic equalizer presets             # 列出可用预设

# 歌单功能
/ncmusic playlist load <歌单ID>       # 加载歌单
/ncmusic playlist next                # 播放下一首
/ncmusic playlist prev                # 播放上一首
/ncmusic playlist status              # 查看歌单状态
/ncmusic playlist sort sequential     # 顺序播放
/ncmusic playlist sort shuffle        # 随机播放
/ncmusic playlist sort repeat_one     # 单曲循环
/ncmusic playlist sort repeat_all     # 列表循环
/ncmusic playlist shuffle             # 随机排序歌单
/ncmusic playlist clear               # 清除当前歌单

# 显示帮助
/ncmusic help
```

## 📁 项目结构

```
src/main/java/celia/adwadg/ncm/
├── NeteaseCloudMusicAPI.java      # 主模组类
├── config/
│   └── ModConfig.java            # 配置管理
├── service/                      # 服务层
│   ├── AuthService.java          # 认证服务
│   ├── MusicService.java         # 音乐服务
│   ├── UserService.java          # 用户服务
│   ├── PlaylistService.java      # 歌单服务
│   ├── CommentService.java       # 评论服务
│   ├── MvService.java           # MV服务
│   ├── DjService.java           # 电台服务
│   ├── AudioService.java        # 音频播放服务
│   ├── EqualizerService.java    # 均衡器服务
│   ├── LyricsService.java       # 歌词服务
│   ├── BossBarService.java      # BossBar显示服务
│   └── PlaylistPlayerService.java # 歌单播放服务
├── util/
│   └── HttpClientUtil.java       # HTTP客户端工具
├── command/                     # 命令模块
│   └── MusicPlayerCommand.java  # 音乐播放命令
├── example/                     # 示例代码
│   └── AudioExample.java        # 音频使用示例
└── audio/                       # 音频处理模块
    ├── EqualizerAudioDevice.java      # 均衡器音频设备
    └── VolumeControlledAudioDevice.java # 音量控制音频设备
```

## 🔧 开发指南

### 添加新的API接口

1. 在相应的服务类中添加方法
2. 使用 `HttpClientUtil.get()` 或 `HttpClientUtil.post()` 方法
3. 处理参数构建和响应解析

示例：
```java
public JsonObject newMethod(String param1, int param2) throws IOException {
    Map<String, String> params = new HashMap<>();
    params.put("param1", param1);
    params.put("param2", String.valueOf(param2));
    
    return HttpClientUtil.get("api/path", params);
}
```

### 错误处理

所有服务方法都抛出 `IOException`，建议使用 try-catch 块进行错误处理：

```java
try {
    JsonObject result = musicService.getSongDetail(12345);
    // 处理成功结果
} catch (IOException e) {
    System.err.println("API请求失败: " + e.getMessage());
    // 处理错误情况
}
```

## 📊 API响应格式

所有API方法返回 `JsonObject`，包含网易云音乐API的标准响应格式：

```json
{
  "code": 200,
  "data": {
    // 具体数据内容
  },
  "msg": "成功"
}
```

## 🐛 常见问题

### Q: 如何修改API端点？
A: 在配置文件中修改 `apiEndpoint` 参数，或使用其他可用的网易云音乐API代理服务。

### Q: 网络请求失败怎么办？
A: 检查网络连接，调整超时时间，或启用重试机制。

### Q: 如何获取歌曲的高品质播放链接？
A: 在 `getSongUrl` 方法中指定更高的 `br` 参数值（如 320000 表示 320kbps）。

### Q: 支持哪些登录方式？
A: 支持手机号+密码、手机号+验证码、邮箱+密码、二维码登录等多种方式。

### Q: 音频播放支持哪些格式？
A: 主要支持 MP3 格式，通过内置的 JavaZoom 库进行解码播放。

### Q: 均衡器支持哪些频段？
A: 支持5个频段：低音(60Hz)、中低音(250Hz)、中音(1kHz)、中高音(4kHz)、高音(16kHz)，每个频段支持-12dB到+12dB的增益调节。

### Q: 有哪些均衡器预设？
A: 提供7个预设：平坦、低音增强、高音增强、人声突出、摇滚、爵士、古典。

### Q: 如何控制音频播放？
A: 使用 AudioService 的 playSong()、pause()、resume()、stop() 方法进行播放控制。

### Q: 可以同时播放多个音频吗？
A: 当前版本设计为单实例播放，新的播放请求会停止当前播放的内容。

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request 来改进这个模组！

# **注意**
**本模组遵从MIT开源协议，仅供学习参考，请勿滥用**

## ⚠️ 免责声明
### 一、使用目的与范围限制
本集成仅为个人学习、研究或技术探讨目的开发，开发者未获得网易云音乐官方任何形式的授权、认证或合作许可。
严禁将本集成用于任何商业用途，包括但不限于：提供付费音乐服务、嵌入商业产品 / 广告、为盈利性组织提供音乐资源支持、通过本集成获取经济收益等。
### 二、法律法规遵守义务
您在使用本集成时，必须严格遵守《中华人民共和国著作权法》《网络安全法》《个人信息保护法》等中国法律法规及使用地相关规定。
严禁利用本集成实施以下行为：
侵犯网易云音乐平台或第三方的知识产权（如音乐作品著作权、商标权、技术专利等）；
非法获取、存储、传播用户个人信息或隐私数据；
传播色情、暴力、恐怖主义、煽动性言论等违法违规内容；
干扰网易云音乐官方服务正常运行（如恶意爬取数据、发起网络攻击、破坏服务稳定性等）。
### 三、责任承担与风险自担
因使用本集成导致的任何法律责任、纠纷或损失（包括但不限于：侵权赔偿、行政罚款、账号封禁、数据丢失、设备损坏等），均由您自行承担，开发者不承担任何直接、间接、偶然、特殊或后果性责任，即便开发者已被告知此类风险可能存在。
您明确知晓：非官方集成存在固有风险，包括但不限于：不符合网易云音乐官方用户协议导致账号受限、因技术漏洞被恶意利用、无法同步官方功能更新或安全补丁等，您自愿承担上述全部风险。
### 四、服务与内容担保免责
开发者不保证本集成的稳定性、准确性、完整性或持续可用性，使用过程中可能出现功能故障、服务中断、数据错误等问题，开发者无义务提供技术支持或故障修复服务。
本集成所涉及的网易云音乐平台内容（如音乐、歌词、用户数据等），其知识产权及合法性由网易云音乐官方或相关权利人负责，开发者不对该等内容的合法性、安全性或无侵权性提供任何担保。
### 五、知识产权声明
网易云音乐平台的商标、Logo、音乐作品、技术架构、数据资源等所有知识产权，均归网易公司（或其授权方）所有，本集成不涉及对上述知识产权的任何转让、许可或占有。
本集成的技术实现仅为 “技术探讨”，不代表对网易云音乐官方知识产权的侵犯或使用授权，您不得通过本集成实施任何侵犯网易公司或第三方知识产权的行为。
### 六、集成的变更与终止
开发者有权在不提前通知的情况下，对本集成进行修改、更新、暂停或终止服务，因上述操作导致您的使用不便或损失（如数据丢失），开发者不承担任何责任，您应自行备份相关数据。