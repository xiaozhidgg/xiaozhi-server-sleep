package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ServerSleepMod.MODID)
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";

    public ServerSleepMod(FMLJavaModLoadingContext context) {

        context.registerConfig(ModConfig.Type.SERVER, SleepConfig.SPEC);

        RegisterCommandsEvent.BUS.addListener(this::onRegisterCommands);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SleepCommands.register(event.getDispatcher());
    }
}
