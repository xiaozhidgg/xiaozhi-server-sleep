package com.xiaozhiserversleep;

import com.mojang.logging.LogUtils;
import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(ServerSleepMod.MODID)
public class ServerSleepMod {

    public static final String MODID = "xiaozhiserversleep";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ServerSleepMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, SleepConfig.SPEC);
        // Mod-bus event: capture the ModConfig so command changes can be persisted.
        modEventBus.addListener(this::onConfigLoading);
        // Game-bus event: register /sleep commands.
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onConfigLoading(ModConfigEvent.Loading event) {
        SleepConfig.modConfig = event.getConfig();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SleepCommands.register(event.getDispatcher());
    }
}
