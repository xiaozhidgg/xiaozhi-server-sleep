package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(ServerSleepMod.MODID)
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";

    public ServerSleepMod() {
        // Forge backs SERVER values with an auto-saving file config.
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SleepConfig.SPEC);
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(SleepConfig::onLoad);
        modBus.addListener(SleepConfig::onUnload);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) SleepConfig.flush();
    }

    private void onStopping(ServerStoppingEvent event) {
        SleepConfig.flush();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SleepCommands.register(event.getDispatcher());
    }
}
