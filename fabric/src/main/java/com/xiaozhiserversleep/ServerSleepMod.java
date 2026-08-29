package com.xiaozhiserversleep;

import com.xiaozhiserversleep.command.SleepCommands;
import com.xiaozhiserversleep.config.SleepConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public class ServerSleepMod implements ModInitializer {

    public static final String MODID = "xiaozhiserversleep";

    @Override
    public void onInitialize() {
        SleepConfig.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SleepCommands.register(dispatcher));
    }
}
