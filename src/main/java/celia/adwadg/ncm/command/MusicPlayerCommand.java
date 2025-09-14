package celia.adwadg.ncm.command;

import celia.adwadg.ncm.NeteaseCloudMusicAPI;
import celia.adwadg.ncm.service.*;
import celia.adwadg.ncm.command.DebugCommand;
import celia.adwadg.ncm.util.AudioCacheManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class MusicPlayerCommand implements Command<CommandSourceStack> {
    
    private static final Map<String, Long> searchResults = new HashMap<>();
    private static String currentSearchKeyword = "";
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // 注册调试命令
        DebugCommand.register(dispatcher);
        
        dispatcher.register(Commands.literal("ncmusic")
            .then(Commands.literal("search")
                .then(Commands.argument("keywords", StringArgumentType.greedyString())
                    .executes(MusicPlayerCommand::searchMusic)
                )
            )
            .then(Commands.literal("play")
                .then(Commands.argument("target", StringArgumentType.greedyString())
                    .executes(MusicPlayerCommand::playMusic)
                )
            )
            .then(Commands.literal("control")
                .then(Commands.literal("pause")
                    .executes(MusicPlayerCommand::pauseMusic)
                )
                .then(Commands.literal("resume")
                    .executes(MusicPlayerCommand::resumeMusic)
                )
                .then(Commands.literal("stop")
                    .executes(MusicPlayerCommand::stopMusic)
                )
            )
            .then(Commands.literal("volume")
                .then(Commands.argument("level", FloatArgumentType.floatArg(0.0f, 1.0f))
                    .executes(MusicPlayerCommand::setVolume)
                )
            )
            .then(Commands.literal("status")
                .executes(MusicPlayerCommand::getStatus)
            )
            .then(Commands.literal("help")
                .executes(MusicPlayerCommand::showHelp)
            )
            .then(Commands.literal("cache")
                .then(Commands.literal("on")
                    .executes(MusicPlayerCommand::enableCache)
                )
                .then(Commands.literal("off")
                    .executes(MusicPlayerCommand::disableCache)
                )
                .then(Commands.literal("status")
                    .executes(MusicPlayerCommand::cacheStatus)
                )
                .then(Commands.literal("clear")
                    .executes(MusicPlayerCommand::clearCache)
                )
            )
            .then(Commands.literal("bossbar")
                .then(Commands.literal("show")
                    .executes(MusicPlayerCommand::showBossBar)
                )
                .then(Commands.literal("hide")
                    .executes(MusicPlayerCommand::hideBossBar)
                )
            )
            .then(Commands.literal("lyrics")
                .then(Commands.literal("inventory")
                    .executes(MusicPlayerCommand::setLyricsInventoryMode)
                )
                .then(Commands.literal("chat")
                    .executes(MusicPlayerCommand::setLyricsChatMode)
                )
                .then(Commands.literal("off")
                    .executes(MusicPlayerCommand::setLyricsOffMode)
                )
                .then(Commands.literal("load")
                    .then(Commands.argument("songId", IntegerArgumentType.integer())
                        .executes(MusicPlayerCommand::loadLyrics)
                    )
                )
            )
            .then(Commands.literal("equalizer")
                .then(Commands.literal("preset")
                    .then(Commands.argument("preset_name", StringArgumentType.greedyString())
                        .executes(MusicPlayerCommand::setEQPreset)
                    )
                )
                .then(Commands.literal("band")
                    .then(Commands.literal("bass")
                        .then(Commands.argument("gain", FloatArgumentType.floatArg(-12.0f, 12.0f))
                            .executes(MusicPlayerCommand::setBassGain)
                        )
                    )
                    .then(Commands.literal("low_mid")
                        .then(Commands.argument("gain", FloatArgumentType.floatArg(-12.0f, 12.0f))
                            .executes(MusicPlayerCommand::setLowMidGain)
                        )
                    )
                    .then(Commands.literal("mid")
                        .then(Commands.argument("gain", FloatArgumentType.floatArg(-12.0f, 12.0f))
                            .executes(MusicPlayerCommand::setMidGain)
                        )
                    )
                    .then(Commands.literal("high_mid")
                        .then(Commands.argument("gain", FloatArgumentType.floatArg(-12.0f, 12.0f))
                            .executes(MusicPlayerCommand::setHighMidGain)
                        )
                    )
                    .then(Commands.literal("treble")
                        .then(Commands.argument("gain", FloatArgumentType.floatArg(-12.0f, 12.0f))
                            .executes(MusicPlayerCommand::setTrebleGain)
                        )
                    )
                )
                .then(Commands.literal("reset")
                    .executes(MusicPlayerCommand::resetEQ)
                )
                .then(Commands.literal("status")
                    .executes(MusicPlayerCommand::getEQStatus)
                )
                .then(Commands.literal("presets")
                    .executes(MusicPlayerCommand::listEQPresets)
                )
            )
            .then(Commands.literal("playlist")
                .then(Commands.literal("load")
                    .then(Commands.argument("id", StringArgumentType.greedyString())
                        .executes(MusicPlayerCommand::loadPlaylist)
                    )
                )
                .then(Commands.literal("next")
                    .executes(MusicPlayerCommand::playlistNext)
                )
                .then(Commands.literal("prev")
                    .executes(MusicPlayerCommand::playlistPrev)
                )
                .then(Commands.literal("status")
                    .executes(MusicPlayerCommand::playlistStatus)
                )
                .then(Commands.literal("info")
                    .executes(MusicPlayerCommand::playlistInfo)
                )
                .then(Commands.literal("sort")
                    .then(Commands.literal("sequential")
                        .executes(MusicPlayerCommand::setPlayOrderSequential)
                    )
                    .then(Commands.literal("shuffle")
                        .executes(MusicPlayerCommand::setPlayOrderShuffle)
                    )
                    .then(Commands.literal("repeat_one")
                        .executes(MusicPlayerCommand::setPlayOrderRepeatOne)
                    )
                    .then(Commands.literal("repeat_all")
                        .executes(MusicPlayerCommand::setPlayOrderRepeatAll)
                    )
                )
                .then(Commands.literal("shuffle")
                    .executes(MusicPlayerCommand::shufflePlaylist)
                )
                .then(Commands.literal("play")
                    .then(Commands.argument("songId", IntegerArgumentType.integer())
                        .executes(MusicPlayerCommand::playlistPlay)
                    )
                )
                .then(Commands.literal("clear")
                    .executes(MusicPlayerCommand::clearPlaylist)
                )
            )
        );
    }
    
    private static int searchMusic(CommandContext<CommandSourceStack> context) {
        String keywords = StringArgumentType.getString(context, "keywords");
        CommandSourceStack source = context.getSource();
        
        try {
            MusicService musicService = NeteaseCloudMusicAPI.getMusicService();
            JsonObject result = musicService.search(keywords, 10, 0, 1); // 搜索10首歌曲
            
            // 调试：打印完整的API响应
            System.out.println("API响应: " + result.toString());
            
            if (!result.has("code")) {
                source.sendFailure(Component.literal("§cAPI响应缺少code字段"));
                return 0;
            }
            
            int code = result.get("code").getAsInt();
            if (code != 200) {
                String errorMsg = result.has("message") ? result.get("message").getAsString() : "未知错误";
                source.sendFailure(Component.literal("§c搜索失败 (" + code + "): " + errorMsg));
                return 0;
            }
            
            if (!result.has("result")) {
                source.sendFailure(Component.literal("§cAPI响应缺少result字段"));
                return 0;
            }
            
            JsonObject resultObj = result.getAsJsonObject("result");
            if (!resultObj.has("songs")) {
                source.sendFailure(Component.literal("§cAPI响应缺少songs字段"));
                return 0;
            }
            
            JsonElement songsElement = resultObj.get("songs");
            if (!songsElement.isJsonArray()) {
                source.sendFailure(Component.literal("§cAPI响应格式错误: songs不是数组"));
                return 0;
            }
            
            JsonArray songs = songsElement.getAsJsonArray();
            searchResults.clear();
            currentSearchKeyword = keywords;
            
            source.sendSuccess(() -> Component.literal("§a搜索 '" + keywords + "' 结果:"), false);
            
            for (int i = 0; i < songs.size(); i++) {
                JsonObject song = songs.get(i).getAsJsonObject();
                long id = song.get("id").getAsLong();
                String name = song.get("name").getAsString();
                
                // 获取艺人信息
                StringBuilder artists = new StringBuilder();
                if (song.has("ar")) {
                    JsonArray artistsArray = song.getAsJsonArray("ar");
                    for (JsonElement artist : artistsArray) {
                        if (artists.length() > 0) artists.append(", ");
                        artists.append(artist.getAsJsonObject().get("name").getAsString());
                    }
                }
                
                // 获取专辑信息
                String album;
                if (song.has("al")) {
                    album = song.getAsJsonObject("al").get("name").getAsString();
                } else {
                    album = "";
                }

                // 存储搜索结果
                searchResults.put(String.valueOf(i + 1), id);

                int finalI = i;
                String clickableText = String.format("§e%d. §b%s §7- §6%s §8(专辑: %s)", 
                    finalI + 1, name, artists, album);
                
                // 创建可点击的文本组件
                Component clickableComponent = Component.literal(clickableText)
                    .withStyle(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, 
                            "/ncmusic play " + (finalI + 1)))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                            Component.literal("§a点击播放此歌曲\n§7ID: " + id)))
                    );
                
                source.sendSuccess(() -> clickableComponent, false);
            }
            
            source.sendSuccess(() -> Component.literal("§a使用 /ncmusic play <序号> 播放歌曲"), false);
            return songs.size();
            
        } catch (IOException e) {
            source.sendFailure(Component.literal("§c搜索时发生错误: " + e.getMessage()));
            return 0;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c处理响应时发生错误: " + e.getMessage()));
            e.printStackTrace();
            return 0;
        }
    }
    
    private static int playMusic(CommandContext<CommandSourceStack> context) {
        String target = StringArgumentType.getString(context, "target");
        CommandSourceStack source = context.getSource();
        
        try {
            long songId;
            
            // 判断参数是搜索序号还是歌曲ID
            if (target.matches("^\\d+$")) {
                // 纯数字，可能是序号或ID
                int number = Integer.parseInt(target);
                
                if (!searchResults.isEmpty() && number >= 1 && number <= searchResults.size()) {
                    // 是有效的搜索序号
                    songId = searchResults.get(String.valueOf(number));
                    source.sendSuccess(() -> Component.literal("§a播放搜索结果的第" + number + "首歌曲"), false);
                } else {
                    // 可能是歌曲ID
                    songId = number;
                    source.sendSuccess(() -> Component.literal("§a播放歌曲 ID: " + songId), false);
                }
            } else {
                source.sendFailure(Component.literal("§c无效的参数，请输入数字序号或歌曲ID"));
                return 0;
            }
            
            return playSong(source, songId);
            
        } catch (NumberFormatException e) {
            source.sendFailure(Component.literal("§c无效的数字格式"));
            return 0;
        }
    }
    
    private static int playSong(CommandSourceStack source, long songId) {
        try {
            AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
            JsonObject result = audioService.playSong(songId, 128000); // 128kbps音质
            
            if (result.has("code") && result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a开始播放歌曲 ID: " + songId), false);
                return 1;
            } else {
                String errorMsg = result.has("error") ? result.get("error").getAsString() : "未知错误";
                source.sendFailure(Component.literal("§c播放失败: " + errorMsg));
                return 0;
            }
            
        } catch (IOException e) {
            source.sendFailure(Component.literal("§c播放时发生错误: " + e.getMessage()));
            return 0;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c播放处理错误: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int pauseMusic(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        JsonObject result = audioService.pause();
        
        if (result.get("code").getAsInt() == 200) {
            source.sendSuccess(() -> Component.literal("§a音乐已暂停"), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c暂停失败: " + result.get("error").getAsString()));
            return 0;
        }
    }
    
    private static int resumeMusic(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        JsonObject result = audioService.resume();
        
        if (result.get("code").getAsInt() == 200) {
            source.sendSuccess(() -> Component.literal("§a音乐已恢复播放"), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c恢复失败: " + result.get("error").getAsString()));
            return 0;
        }
    }
    
    private static int stopMusic(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        JsonObject result = audioService.stop();
        
        if (result.get("code").getAsInt() == 200) {
            source.sendSuccess(() -> Component.literal("§a音乐已停止"), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c停止失败: " + result.get("error").getAsString()));
            return 0;
        }
    }
    
    private static int setVolume(CommandContext<CommandSourceStack> context) {
        float volume = FloatArgumentType.getFloat(context, "level");
        CommandSourceStack source = context.getSource();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        JsonObject result = audioService.setVolume(volume);
        
        if (result.get("code").getAsInt() == 200) {
            source.sendSuccess(() -> Component.literal("§a音量已设置为: " + volume), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c音量设置失败: " + result.get("error").getAsString()));
            return 0;
        }
    }
    
    private static int getStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
        JsonObject result = audioService.getPlaybackStatus();
        
        if (result.get("code").getAsInt() == 200) {
            JsonObject data = result.getAsJsonObject("data");
            boolean isPlaying = data.get("isPlaying").getAsBoolean();
            
            // 安全获取currentSongId，处理可能为null的情况
            String currentSongId = "无";
            if (data.has("currentSongId") && !data.get("currentSongId").isJsonNull()) {
                JsonElement songIdElement = data.get("currentSongId");
                if (songIdElement.isJsonPrimitive()) {
                    String songIdStr = songIdElement.getAsString();
                    if (songIdStr != null && !songIdStr.equals("null") && !songIdStr.isEmpty()) {
                        currentSongId = songIdStr;
                    }
                }
            }
            
            float volume = data.get("volume").getAsFloat();
            int activePlayers = data.get("activePlayers").getAsInt();
            
            String statusMessage = String.format(
                "§a播放状态: §e%s\n§a当前歌曲: §e%s\n§a音量: §e%.1f\n§a活跃播放器: §e%d",
                isPlaying ? "正在播放" : "已暂停/停止",
                currentSongId,
                volume,
                activePlayers
            );
            
            if (!currentSearchKeyword.isEmpty()) {
                statusMessage += "\n§a最近搜索: §e" + currentSearchKeyword;
            }

            String finalStatusMessage = statusMessage;
            source.sendSuccess(() -> Component.literal(finalStatusMessage), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c获取状态失败"));
            return 0;
        }
    }
    
    private static int showBossBar(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        
        if (source.getEntity() instanceof ServerPlayer player) {
            BossBarService.showBossBar(player);
            source.sendSuccess(() -> Component.literal("§a已显示BossBar歌曲信息"), false);
            return 1;
        }
        
        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }
    
    private static int hideBossBar(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        
        if (source.getEntity() instanceof ServerPlayer player) {
            BossBarService.hideBossBar(player);
            source.sendSuccess(() -> Component.literal("§a已隐藏BossBar歌曲信息"), false);
            return 1;
        }
        
        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }
    
    private static int showHelp(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        
        String helpMessage = """
            §6=== NeteaseCloudMusic 播放器帮助 ===
            §a/ncmusic search <关键词> §7- 搜索音乐
            §a/ncmusic play <序号或ID> §7- 播放歌曲 (自动识别搜索序号或歌曲ID)
            §a/ncmusic control pause §7- 暂停播放
            §a/ncmusic control resume §7- 恢复播放
            §a/ncmusic control stop §7- 停止播放
            §a/ncmusic volume <0.0-1.0> §7- 设置音量
            §a/ncmusic status §7- 查看播放状态
            §a/ncmusic bossbar show §7- 显示BossBar歌曲信息
            §a/ncmusic bossbar hide §7- 隐藏BossBar歌曲信息
            §a/ncmusic lyrics inventory §7- 物品栏上方显示歌词
            §a/ncmusic lyrics chat §7- 聊天框显示歌词
            §a/ncmusic lyrics off §7- 关闭歌词显示
            §a/ncmusic lyrics load <歌曲ID> §7- 手动加载歌词
            §a/ncmusic equalizer preset <预设名> §7- 设置均衡器预设
            §a/ncmusic equalizer band <频段> <增益> §7- 设置频段增益
            §a/ncmusic equalizer reset §7- 重置均衡器
            §a/ncmusic equalizer status §7- 查看均衡器状态
            §a/ncmusic equalizer presets §7- 列出可用预设
            §a/ncmusic help §7- 显示帮助信息
            §a/ncmusic cache on §7- 启用音频缓存
            §a/ncmusic cache off §7- 禁用音频缓存
            §a/ncmusic cache status §7- 查看缓存状态
            §a/ncmusic cache clear §7- 清理缓存文件
            """;
        
        source.sendSuccess(() -> Component.literal(helpMessage), false);
        return 1;
    }
    private static int setLyricsInventoryMode(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        LyricsService.setDisplayMode(LyricsService.DisplayMode.INVENTORY);
        
        if (source.getEntity() instanceof ServerPlayer player) {
            LyricsService.setLyricsEnabled(player, true);
            source.sendSuccess(() -> Component.literal("§a歌词显示模式已设置为: 物品栏上方 (已启用)"), false);
        } else {
            source.sendSuccess(() -> Component.literal("§a歌词显示模式已设置为: 物品栏上方"), false);
        }
        return 1;
    }

    private static int setLyricsChatMode(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        LyricsService.setDisplayMode(LyricsService.DisplayMode.CHAT);
        
        if (source.getEntity() instanceof ServerPlayer player) {
            LyricsService.setLyricsEnabled(player, true);
            source.sendSuccess(() -> Component.literal("§a歌词显示模式已设置为: 聊天框 (已启用)"), false);
        } else {
            source.sendSuccess(() -> Component.literal("§a歌词显示模式已设置为: 聊天框"), false);
        }
        return 1;
    }

    private static int setLyricsOffMode(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            LyricsService.setLyricsEnabled(player, false);
            LyricsService.clearLyricsForPlayer(player);
            source.sendSuccess(() -> Component.literal("§a已关闭歌词显示并清除歌词数据"), false);
            return 1;
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int loadLyrics(CommandContext<CommandSourceStack> context) {
        int songId = IntegerArgumentType.getInteger(context, "songId");
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            try {
                LyricsService.loadAndDisplayLyrics(player, songId);
                source.sendSuccess(() -> Component.literal("§a正在加载歌曲 " + songId + " 的歌词..."), false);
                return 1;
            } catch (Exception e) {
                source.sendFailure(Component.literal("§c加载歌词失败: " + e.getMessage()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    // 歌单相关命令实现
    private static int loadPlaylist(CommandContext<CommandSourceStack> context) {
        String idString = StringArgumentType.getString(context, "id");
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            try {
                long playlistId = Long.parseLong(idString);
                PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
                JsonObject result = playlistService.loadPlaylist(player, playlistId);
                
                if (result.get("code").getAsInt() == 200) {
                    String playlistName = result.has("playlistName") ? result.get("playlistName").getAsString() : "未知歌单";
                    int totalSongs = result.get("totalSongs").getAsInt();
                    source.sendSuccess(() -> Component.literal("§a已加载歌单: §e" + playlistName + " §a(共 " + totalSongs + " 首歌曲)"), false);
                    return 1;
                } else {
                    source.sendFailure(Component.literal("§c加载歌单失败: " + result.get("error").getAsString()));
                    return 0;
                }
            } catch (NumberFormatException e) {
                source.sendFailure(Component.literal("§c无效的歌单ID格式，请输入数字ID"));
                return 0;
            } catch (IOException e) {
                source.sendFailure(Component.literal("§c加载歌单失败: " + e.getMessage()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int playlistNext(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.playNext(player);
            
            if (result.get("code").getAsInt() == 200) {
                long songId = result.get("songId").getAsLong();
                int position = result.get("position").getAsInt();
                int total = result.get("total").getAsInt();
                source.sendSuccess(() -> Component.literal("§a正在播放下一首: §e" + songId + " §a(第 " + position + "/" + total + " 首)"), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c播放下一首失败: " + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int playlistPrev(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.playPrevious(player);
            
            if (result.get("code").getAsInt() == 200) {
                long songId = result.get("songId").getAsLong();
                int position = result.get("position").getAsInt();
                int total = result.get("total").getAsInt();
                source.sendSuccess(() -> Component.literal("§a正在播放上一首: §e" + songId + " §a(第 " + position + "/" + total + " 首)"), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c播放上一首失败: " + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int playlistStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.getPlaylistStatus(player);
            
            if (result.get("code").getAsInt() == 200) {
                long playlistId = result.get("playlistId").getAsLong();
                long currentSongId = result.get("currentSongId").getAsLong();
                int position = result.get("currentPosition").getAsInt();
                int total = result.get("totalSongs").getAsInt();
                String playOrder = result.get("playOrder").getAsString();
                boolean isPlaying = result.get("isPlaying").getAsBoolean();
                
                String status = String.format(
                    "§a歌单状态:\n§a歌单ID: §e%d\n§a当前歌曲: §e%d\n§a位置: §e%d/%d\n§a播放顺序: §e%s\n§a播放状态: §e%s",
                    playlistId, currentSongId, position, total, playOrder, isPlaying ? "正在播放" : "已暂停"
                );
                
                source.sendSuccess(() -> Component.literal(status), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c获取歌单状态失败: " + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int playlistInfo(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            PlaylistPlayerService.PlaylistState state = playlistService.getPlayerPlaylist(player);
            
            if (state == null) {
                source.sendFailure(Component.literal("§c请先加载歌单"));
                return 0;
            }

            try {
                MusicService musicService = NeteaseCloudMusicAPI.getMusicService();
                JsonObject playlistDetail = musicService.getPlaylistDetail(state.playlistId);
                
                if (playlistDetail.has("code") && playlistDetail.get("code").getAsInt() == 200 &&
                    playlistDetail.has("playlist")) {
                    
                    JsonObject playlist = playlistDetail.getAsJsonObject("playlist");
                    String playlistName = playlist.has("name") ? playlist.get("name").getAsString() : "未知歌单";
                    String creator = playlist.has("creator") ? 
                        playlist.getAsJsonObject("creator").get("nickname").getAsString() : "未知创建者";
                    int playCount = playlist.has("playCount") ? playlist.get("playCount").getAsInt() : 0;
                    
                    source.sendSuccess(() -> Component.literal("§6=== 歌单信息 ==="), false);
                    source.sendSuccess(() -> Component.literal("§a歌单名称: §e" + playlistName), false);
                    source.sendSuccess(() -> Component.literal("§a创建者: §e" + creator), false);
                    source.sendSuccess(() -> Component.literal("§a播放次数: §e" + playCount), false);
                    source.sendSuccess(() -> Component.literal("§a歌曲数量: §e" + state.getTotalSongs()), false);
                    
                    // 显示所有歌曲列表（可点击播放）
                    source.sendSuccess(() -> Component.literal("§6=== 歌曲列表 ==="), false);
                    
                    for (int i = 0; i < state.songIds.size(); i++) {
                        long songId = state.songIds.get(i);
                        JsonObject songDetail = musicService.getSongDetail(songId);
                        
                        String songName = "未知歌曲";
                        String artists = "未知艺人";
                        
                        if (songDetail.has("songs")) {
                            JsonArray songs = songDetail.getAsJsonArray("songs");
                            if (songs.size() > 0) {
                                JsonObject song = songs.get(0).getAsJsonObject();
                                songName = song.has("name") ? song.get("name").getAsString() : "未知歌曲";
                                
                                if (song.has("ar")) {
                                    JsonArray artistsArray = song.getAsJsonArray("ar");
                                    StringBuilder artistsBuilder = new StringBuilder();
                                    for (JsonElement artist : artistsArray) {
                                        if (artistsBuilder.length() > 0) artistsBuilder.append(", ");
                                        artistsBuilder.append(artist.getAsJsonObject().get("name").getAsString());
                                    }
                                    artists = artistsBuilder.toString();
                                }
                            }
                        }
                        
                        int finalI = i;
                        String clickableText = String.format("§e%d. §b%s §7- §6%s", 
                            finalI + 1, songName, artists);
                        
                        // 创建可点击的文本组件
                        Component clickableComponent = Component.literal(clickableText)
                            .withStyle(style -> style
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, 
                                    "/ncmusic playlist play " + songId))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                                    Component.literal("§a点击播放此歌曲\n§7ID: " + songId + "\n§7位置: " + (finalI + 1) + "/" + state.getTotalSongs())))
                            );
                        
                        source.sendSuccess(() -> clickableComponent, false);
                    }
                    
                    return 1;
                }
                
                source.sendFailure(Component.literal("§c获取歌单详情失败"));
                return 0;
                
            } catch (IOException e) {
                source.sendFailure(Component.literal("§c获取歌单信息失败: " + e.getMessage()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int setPlayOrderSequential(CommandContext<CommandSourceStack> context) {
        return setPlayOrder(context, PlaylistPlayerService.PlayOrder.SEQUENTIAL);
    }

    private static int setPlayOrderShuffle(CommandContext<CommandSourceStack> context) {
        return setPlayOrder(context, PlaylistPlayerService.PlayOrder.SHUFFLE);
    }

    private static int setPlayOrderRepeatOne(CommandContext<CommandSourceStack> context) {
        return setPlayOrder(context, PlaylistPlayerService.PlayOrder.REPEAT_ONE);
    }

    private static int setPlayOrderRepeatAll(CommandContext<CommandSourceStack> context) {
        return setPlayOrder(context, PlaylistPlayerService.PlayOrder.REPEAT_ALL);
    }

    private static int setPlayOrder(CommandContext<CommandSourceStack> context, PlaylistPlayerService.PlayOrder order) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.setPlayOrder(player, order);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c设置播放顺序失败: " + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int shufflePlaylist(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.shufflePlaylist(player);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c随机排序失败: " + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int playlistPlay(CommandContext<CommandSourceStack> context) {
        int songId = IntegerArgumentType.getInteger(context, "songId");
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            JsonObject result = playlistService.playSongFromPlaylist(player, songId);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c" + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int clearPlaylist(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            PlaylistPlayerService playlistService = NeteaseCloudMusicAPI.getPlaylistPlayerService();
            playlistService.clearPlaylist(player);
            source.sendSuccess(() -> Component.literal("§a已清除当前歌单"), false);
            return 1;
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    // 均衡器相关命令实现
    private static int setEQPreset(CommandContext<CommandSourceStack> context) {
        String presetName = StringArgumentType.getString(context, "preset_name");
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            JsonObject result = EqualizerService.setEQPreset(player, presetName);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c" + result.get("error").getAsString()));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int setBassGain(CommandContext<CommandSourceStack> context) {
        return setBandGain(context, EqualizerService.FrequencyBand.BASS);
    }

    private static int setLowMidGain(CommandContext<CommandSourceStack> context) {
        return setBandGain(context, EqualizerService.FrequencyBand.LOW_MID);
    }

    private static int setMidGain(CommandContext<CommandSourceStack> context) {
        return setBandGain(context, EqualizerService.FrequencyBand.MID);
    }

    private static int setHighMidGain(CommandContext<CommandSourceStack> context) {
        return setBandGain(context, EqualizerService.FrequencyBand.HIGH_MID);
    }

    private static int setTrebleGain(CommandContext<CommandSourceStack> context) {
        return setBandGain(context, EqualizerService.FrequencyBand.TREBLE);
    }

    private static int setBandGain(CommandContext<CommandSourceStack> context, EqualizerService.FrequencyBand band) {
        float gain = FloatArgumentType.getFloat(context, "gain");
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            JsonObject result = EqualizerService.setBandGain(player, band, gain);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c设置均衡器失败"));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int resetEQ(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            JsonObject result = EqualizerService.resetEQ(player);
            
            if (result.get("code").getAsInt() == 200) {
                source.sendSuccess(() -> Component.literal("§a" + result.get("message").getAsString()), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c重置均衡器失败"));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int getEQStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (source.getEntity() instanceof ServerPlayer player) {
            JsonObject result = EqualizerService.getEQStatus(player);
            
            if (result.get("code").getAsInt() == 200) {
                JsonObject bands = result.getAsJsonObject("bands");
                String status = String.format(
                    "§a均衡器状态:\n§a低音(60Hz): §e%.1fdB\n§a中低音(250Hz): §e%.1fdB\n§a中音(1kHz): §e%.1fdB\n§a中高音(4kHz): §e%.1fdB\n§a高音(16kHz): §e%.1fdB",
                    bands.get("BASS").getAsFloat(),
                    bands.get("LOW_MID").getAsFloat(),
                    bands.get("MID").getAsFloat(),
                    bands.get("HIGH_MID").getAsFloat(),
                    bands.get("TREBLE").getAsFloat()
                );
                
                source.sendSuccess(() -> Component.literal(status), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§c获取均衡器状态失败"));
                return 0;
            }
        }

        source.sendFailure(Component.literal("§c只有玩家可以使用此命令"));
        return 0;
    }

    private static int listEQPresets(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        JsonObject result = EqualizerService.getPresetList();
        
        if (result.get("code").getAsInt() == 200) {
            JsonObject presets = result.getAsJsonObject("presets");
            source.sendSuccess(() -> Component.literal("§a可用均衡器预设:"), false);
            
            for (String presetKey : presets.keySet()) {
                String presetName = presets.get(presetKey).getAsString();
                source.sendSuccess(() -> Component.literal("§e" + presetKey + " §7- §a" + presetName), false);
            }
            
            source.sendSuccess(() -> Component.literal("§a使用 /ncmusic equalizer preset <预设名> 应用预设"), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§c获取预设列表失败"));
            return 0;
        }
    }

    private static int enableCache(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        celia.adwadg.ncm.config.ModConfig.ENABLE_AUDIO_CACHE.set(true);
        source.sendSuccess(() -> Component.literal("§a音频缓存已启用"), false);
        return 1;
    }

    private static int disableCache(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        celia.adwadg.ncm.config.ModConfig.ENABLE_AUDIO_CACHE.set(false);
        source.sendSuccess(() -> Component.literal("§a音频缓存已禁用"), false);
        return 1;
    }

    private static int cacheStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        
        try {
            boolean enabled = celia.adwadg.ncm.config.ModConfig.ENABLE_AUDIO_CACHE.get();
            int maxSize = celia.adwadg.ncm.config.ModConfig.CACHE_MAX_SIZE_MB.get();
            int expireHours = celia.adwadg.ncm.config.ModConfig.CACHE_EXPIRE_HOURS.get();
            
            // 获取缓存管理器状态（如果已初始化）
            AudioService audioService = NeteaseCloudMusicAPI.getAudioService();
            String cacheDetails = "";
            
            try {
                // 使用反射获取audioCacheManager字段
                java.lang.reflect.Field cacheField = audioService.getClass().getDeclaredField("audioCacheManager");
                cacheField.setAccessible(true);
                AudioCacheManager cacheManager = (AudioCacheManager) cacheField.get(audioService);
                
                if (cacheManager != null) {
                    JsonObject cacheStatus = cacheManager.getCacheStatus();
                    int totalFiles = cacheStatus.get("totalFiles").getAsInt();
                    int totalSizeMB = cacheStatus.get("totalSizeMB").getAsInt();
                    int usedMemoryMB = cacheStatus.get("usedMemoryMB").getAsInt();
                    int maxMemoryMB = cacheStatus.get("maxMemoryMB").getAsInt();
                    int memoryUsagePercent = cacheStatus.get("memoryUsagePercent").getAsInt();
                    
                    cacheDetails = String.format(
                        "\n§a缓存文件数: §e%d\n§a缓存大小: §e%dMB\n§a内存使用: §e%dMB/%dMB (%d%%)",
                        totalFiles, totalSizeMB, usedMemoryMB, maxMemoryMB, memoryUsagePercent
                    );
                }
            } catch (Exception e) {
                cacheDetails = "\n§c缓存管理器未初始化";
            }
            
            String statusMessage = String.format(
                "§a缓存状态:\n§a启用状态: §e%s\n§a最大缓存: §e%dMB\n§a过期时间: §e%d小时%s",
                enabled ? "已启用" : "已禁用",
                maxSize,
                expireHours,
                cacheDetails
            );
            source.sendSuccess(() -> Component.literal(statusMessage), false);
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c获取缓存状态失败: " + e.getMessage()));
        }
        return 1;
    }

    private static int clearCache(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        
        try {
            // 清理缓存目录
            java.nio.file.Path cacheDir = java.nio.file.Paths.get(".", "ncm_cache");
            if (java.nio.file.Files.exists(cacheDir)) {
                java.nio.file.Files.walk(cacheDir)
                    .filter(path -> !path.equals(cacheDir))
                    .forEach(path -> {
                        try {
                            java.nio.file.Files.deleteIfExists(path);
                        } catch (java.io.IOException e) {
                            System.err.println("删除缓存文件失败: " + e.getMessage());
                        }
                    });
                source.sendSuccess(() -> Component.literal("§a缓存目录已清理"), false);
            } else {
                source.sendSuccess(() -> Component.literal("§a缓存目录不存在，无需清理"), false);
            }
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c清理缓存失败: " + e.getMessage()));
        }
        return 1;
    }

    @Override
    public int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return showHelp(context);
    }

}

