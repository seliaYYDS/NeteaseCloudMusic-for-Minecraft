package celia.adwadg.ncm;

import celia.adwadg.ncm.command.MusicPlayerCommand;
import celia.adwadg.ncm.config.ModConfig;
import celia.adwadg.ncm.service.*;
import celia.adwadg.ncm.util.HttpClientUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(NeteaseCloudMusicAPI.MOD_ID)
public class NeteaseCloudMusicAPI {
    public final static String MOD_ID = "ncm";
    
    private static AuthService authService;
    private static MusicService musicService;
    private static UserService userService;
    private static PlaylistService playlistService;
    private static CommentService commentService;
    private static MvService mvService;
    private static DjService djService;
    private static AudioService audioService;
    private static BossBarService bossBarService;
    private static LyricsService lyricsService;
    private static PlaylistPlayerService playlistPlayerService;
    private static EqualizerService equalizerService;

    public NeteaseCloudMusicAPI() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Register config
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SPEC);
        
        // Register setup method
        modEventBus.addListener(this::setup);
        
        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);
        
        // Initialize services
        initializeServices();
    }

    private void setup(final FMLCommonSetupEvent event) {
        // Some preinit code
        System.out.println("NeteaseCloudMusicAPI mod is loading...");
    }


    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        MusicPlayerCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // 服务器启动时确保HTTP客户端和AudioService已初始化
        celia.adwadg.ncm.util.HttpClientUtil.init();
        if (audioService != null) {
            audioService.init();
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        // 只有服务器完全停止时才关闭HTTP连接池
        shutdownFull();
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // 玩家登录时确保AudioService线程池已初始化
        if (audioService != null) {
            audioService.init();
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // 玩家登出时清理相关资源
        if (event.getEntity() instanceof ServerPlayer player) {
            // 清理玩家的歌单状态
            PlaylistPlayerService.clearPlaylist(player);
            
            // 清理玩家的歌词显示
            LyricsService.clearLyricsForPlayer(player);
            
            // 清理玩家的均衡器设置
            EqualizerService.clearEQSettings(player);
            
            // 隐藏玩家的BossBar
            BossBarService.hideBossBar(player);
        }
    }

    private void initializeServices() {
        authService = new AuthService();
        musicService = new MusicService();
        userService = new UserService();
        playlistService = new PlaylistService();
        commentService = new CommentService();
        mvService = new MvService();
        djService = new DjService();
        audioService = new AudioService();
        bossBarService = new BossBarService();
        lyricsService = new LyricsService();
        playlistPlayerService = new PlaylistPlayerService();
        equalizerService = new EqualizerService();
    }

    public static AuthService getAuthService() {
        return authService;
    }

    public static MusicService getMusicService() {
        return musicService;
    }

    public static UserService getUserService() {
        return userService;
    }

    public static PlaylistService getPlaylistService() {
        return playlistService;
    }

    public static CommentService getCommentService() {
        return commentService;
    }

    public static MvService getMvService() {
        return mvService;
    }

    public static DjService getDjService() {
        return djService;
    }

    public static AudioService getAudioService() {
        return audioService;
    }

    public static BossBarService getBossBarService() {
        return bossBarService;
    }

    public static LyricsService getLyricsService() {
        return lyricsService;
    }

    public static PlaylistPlayerService getPlaylistPlayerService() {
        return playlistPlayerService;
    }

    public static EqualizerService getEqualizerService() {
        return equalizerService;
    }

    public static void shutdown() {
        try {
            if (audioService != null) {
                audioService.shutdown();
            }
            if (bossBarService != null) {
                bossBarService.resetSongInfo();
            }
        } catch (Exception e) {
            System.err.println("Failed to shutdown: " + e.getMessage());
        }
    }

    public static void shutdownFull() {
        try {
            HttpClientUtil.close();
            shutdown();
        } catch (Exception e) {
            System.err.println("Failed to shutdown fully: " + e.getMessage());
        }
    }
}