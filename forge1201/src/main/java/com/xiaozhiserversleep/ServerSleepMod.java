package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ServerSleepMod.MODID)
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";

    public ServerSleepMod() {
        // Register the SERVER config and capture the ModConfig so command changes can be persisted.
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SleepConfig.SPEC);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onConfigLoaded);
        // Game-bus event: register /sleep commands.
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onConfigLoaded(ModConfigEvent event) {
        SleepConfig.modConfig = event.getConfig();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SleepCommands.register(event.getDispatcher());
    }
}
