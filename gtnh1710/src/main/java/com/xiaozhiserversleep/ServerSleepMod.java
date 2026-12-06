package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.CommandServerSleep;
import com.xiaozhiserversleep.config.SleepConfig;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * XiaoZhi ServerSleep - GTNH / Minecraft 1.7.10 edition.
 *
 * <p>纯服务端逻辑：把“需要多少玩家睡觉才能跳过夜晚”从原版的全员改成可配置比例，
 * 并额外提供“加速到白天”的跳过方式。
 */
@Mod(
        modid = ServerSleepMod.MODID,
        name = ServerSleepMod.NAME,
        version = Tags.VERSION,
        acceptableRemoteVersions = "*",
        acceptableSaveVersions = "*")
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";
    public static final String NAME = "XiaoZhi ServerSleep";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static ServerSleepMod INSTANCE;

    @SidedProxy(
            clientSide = "com.xiaozhiserversleep.ClientProxy",
            serverSide = "com.xiaozhiserversleep.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SleepConfig.load(event.getSuggestedConfigurationFile());
        LOGGER.info("[ServerSleep] config loaded: percentage={}%, mode={}, speed={}",
                SleepConfig.getSleepPercentage(), SleepConfig.getSkipMode(), SleepConfig.getAccelerateSpeed());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.initialize();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandServerSleep());
    }
}
