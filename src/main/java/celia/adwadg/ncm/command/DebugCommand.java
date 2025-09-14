package celia.adwadg.ncm.command;

import celia.adwadg.ncm.service.DebugService;
import com.google.gson.JsonObject;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class DebugCommand {
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ncmdebug")
            .requires(source -> source.hasPermission(2)) // 需要OP权限
            .then(Commands.literal("mode")
                .executes(context -> toggleDebugMode(context))
            )
            .then(Commands.literal("test")
                .then(Commands.argument("api", StringArgumentType.string())
                    .then(Commands.argument("param1", StringArgumentType.string())
                        .executes(context -> testApi(context, StringArgumentType.getString(context, "api"), 
                            StringArgumentType.getString(context, "param1")))
                    )
                    .executes(context -> testApi(context, StringArgumentType.getString(context, "api"), null))
                )
            )
            .then(Commands.literal("structure")
                .then(Commands.argument("api", StringArgumentType.string())
                    .executes(context -> showApiStructure(context, StringArgumentType.getString(context, "api")))
                )
            )
            .then(Commands.literal("example")
                .then(Commands.argument("api", StringArgumentType.string())
                    .executes(context -> showApiExample(context, StringArgumentType.getString(context, "api")))
                )
            )
            .executes(context -> showHelp(context))
        );
    }
    
    private static int toggleDebugMode(CommandContext<CommandSourceStack> context) {
        boolean newMode = !DebugService.isDebugMode();
        DebugService.setDebugMode(newMode);
        
        ServerPlayer player = context.getSource().getPlayer();
        if (player != null) {
            player.sendSystemMessage(Component.literal("§6调试模式 " + (newMode ? "§a已启用" : "§c已禁用")));
        }
        
        return Command.SINGLE_SUCCESS;
    }
    
    private static int testApi(CommandContext<CommandSourceStack> context, String api, String param) {
        ServerPlayer player = context.getSource().getPlayer();
        
        try {
            JsonObject result;
            
            switch (api.toLowerCase()) {
                case "search":
                    result = DebugService.testSongSearch(param != null ? param : "周杰伦", 10);
                    break;
                case "detail":
                    long songId = param != null ? Long.parseLong(param) : 347230L;
                    result = DebugService.testSongDetail(songId);
                    break;
                case "url":
                    long urlSongId = param != null ? Long.parseLong(param) : 347230L;
                    result = DebugService.testSongUrl(urlSongId, 128000);
                    break;
                case "lyric":
                    long lyricSongId = param != null ? Long.parseLong(param) : 347230L;
                    result = DebugService.testLyric(lyricSongId);
                    break;
                case "album":
                    long albumId = param != null ? Long.parseLong(param) : 32311L;
                    result = DebugService.testAlbum(albumId);
                    break;
                case "artist":
                    long artistId = param != null ? Long.parseLong(param) : 6452L;
                    result = DebugService.testArtist(artistId);
                    break;
                case "playlist":
                    long playlistId = param != null ? Long.parseLong(param) : 156934569L;
                    result = DebugService.testPlaylistDetail(playlistId);
                    break;
                case "user":
                    long userId = param != null ? Long.parseLong(param) : 123456L;
                    result = DebugService.testUserDetail(userId);
                    break;
                case "comments":
                    long commentSongId = param != null ? Long.parseLong(param) : 347230L;
                    result = DebugService.testComments(commentSongId);
                    break;
                case "mv":
                    long mvId = param != null ? Long.parseLong(param) : 5436712L;
                    result = DebugService.testMvDetail(mvId);
                    break;
                case "dj":
                    long djId = param != null ? Long.parseLong(param) : 336355127L;
                    result = DebugService.testDjProgram(djId);
                    break;
                case "login":
                    result = DebugService.testLoginStatus();
                    break;
                default:
                    if (player != null) {
                        player.sendSystemMessage(Component.literal("§c未知API类型: " + api));
                        player.sendSystemMessage(Component.literal("§6可用类型: search, detail, url, lyric, album, artist, playlist, user, comments, mv, dj, login"));
                    }
                    return 0;
            }
            
            if (player != null) {
                player.sendSystemMessage(Component.literal("§aAPI测试成功!"));
                player.sendSystemMessage(Component.literal("§6响应代码: " + result.get("code").getAsInt()));
                
                // 显示简略信息
                if (result.has("result") && result.get("result").isJsonObject()) {
                    JsonObject resultObj = result.getAsJsonObject("result");
                    if (resultObj.has("songCount")) {
                        player.sendSystemMessage(Component.literal("§6歌曲数量: " + resultObj.get("songCount").getAsInt()));
                    }
                }
                
                player.sendSystemMessage(Component.literal("§7详细结果请查看控制台日志"));
            }
            
        } catch (IOException e) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§cAPI调用失败: " + e.getMessage()));
            }
        } catch (NumberFormatException e) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§c参数格式错误，需要数字ID"));
            }
        }
        
        return Command.SINGLE_SUCCESS;
    }
    
    private static int showApiStructure(CommandContext<CommandSourceStack> context, String api) {
        ServerPlayer player = context.getSource().getPlayer();
        
        try {
            JsonObject result;
            
            switch (api.toLowerCase()) {
                case "search":
                    result = DebugService.testSongSearch("测试", 1);
                    break;
                case "detail":
                    result = DebugService.testSongDetail(347230);
                    break;
                case "url":
                    result = DebugService.testSongUrl(347230, 128000);
                    break;
                case "lyric":
                    result = DebugService.testLyric(347230);
                    break;
                case "album":
                    result = DebugService.testAlbum(32311);
                    break;
                case "artist":
                    result = DebugService.testArtist(6452);
                    break;
                case "playlist":
                    result = DebugService.testPlaylistDetail(156934569);
                    break;
                case "user":
                    result = DebugService.testUserDetail(123456);
                    break;
                case "comments":
                    result = DebugService.testComments(347230);
                    break;
                case "mv":
                    result = DebugService.testMvDetail(5436712);
                    break;
                case "dj":
                    result = DebugService.testDjProgram(336355127);
                    break;
                default:
                    if (player != null) {
                        player.sendSystemMessage(Component.literal("§c未知API类型: " + api));
                        player.sendSystemMessage(Component.literal("§6可用类型: search, detail, url, lyric, album, artist, playlist, user, comments, mv, dj"));
                    }
                    return 0;
            }
            
            String structure = DebugService.analyzeJsonStructure(result, "");
            
            if (player != null) {
                player.sendSystemMessage(Component.literal("§6=== " + api + " API结构 ==="));
                // 分页显示结构信息
                String[] lines = structure.split("\n");
                for (int i = 0; i < Math.min(lines.length, 20); i++) { // 限制显示行数
                    player.sendSystemMessage(Component.literal("§7" + lines[i]));
                }
                if (lines.length > 20) {
                    player.sendSystemMessage(Component.literal("§7... (更多内容请查看控制台)"));
                }
                System.out.println("API结构分析:\n" + structure);
            }
            
        } catch (IOException e) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§c获取API结构失败: " + e.getMessage()));
            }
        }
        
        return Command.SINGLE_SUCCESS;
    }
    
    private static int showApiExample(CommandContext<CommandSourceStack> context, String api) {
        ServerPlayer player = context.getSource().getPlayer();
        
        String example = DebugService.getApiStructureExample(api);
        
        if (player != null) {
            player.sendSystemMessage(Component.literal("§6=== " + api + " API示例 ==="));
            player.sendSystemMessage(Component.literal("§a" + example));
        }
        
        return Command.SINGLE_SUCCESS;
    }
    
    private static int showHelp(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        
        if (player != null) {
            player.sendSystemMessage(Component.literal("§6=== NCMAPI调试命令 ==="));
            player.sendSystemMessage(Component.literal("§a/ncmdebug mode §7- 切换调试模式"));
            player.sendSystemMessage(Component.literal("§a/ncmdebug test <api> [参数] §7- 测试API调用"));
            player.sendSystemMessage(Component.literal("§a/ncmdebug structure <api> §7- 显示API响应结构"));
            player.sendSystemMessage(Component.literal("§a/ncmdebug example <api> §7- 显示API使用示例"));
            player.sendSystemMessage(Component.literal("§6可用API: search, detail, url, lyric, album, artist, playlist, user, comments, mv, dj, login"));
            player.sendSystemMessage(Component.literal("§7当前调试模式: " + (DebugService.isDebugMode() ? "§a启用" : "§c禁用")));
        }
        
        return Command.SINGLE_SUCCESS;
    }
}