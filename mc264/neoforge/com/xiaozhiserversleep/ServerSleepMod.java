package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(ServerSleepMod.MODID)
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";

    public ServerSleepMod(ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.LOCAL, SleepConfig.SPEC, MODID + "-server.toml");
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SleepCommands.register(event.getDispatcher());
    }
}
