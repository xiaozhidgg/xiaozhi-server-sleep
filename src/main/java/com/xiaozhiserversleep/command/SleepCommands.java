package com.xiaozhiserversleep.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.concurrent.CompletableFuture;

public final class SleepCommands {

    private SleepCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sleep")
                .requires(src -> src.hasPermission(3)) // OP level 3
                .executes(SleepCommands::help)
                .then(Commands.literal("ratio")
                        .executes(ctx -> showRatio(ctx))
                        .then(Commands.argument("value", IntegerArgumentType.integer(10, 100))
                                .executes(ctx -> setRatio(ctx, IntegerArgumentType.getInteger(ctx, "value")))))
                .then(Commands.literal("mode")
                        .executes(ctx -> showMode(ctx))
                        .then(Commands.argument("value", StringArgumentType.word())
                                .suggests(SleepCommands::suggestMode)
                                .executes(ctx -> setMode(ctx, StringArgumentType.getString(ctx, "value")))))
                .then(Commands.literal("speed")
                        .executes(ctx -> showSpeed(ctx))
                        .then(Commands.argument("multiplier", IntegerArgumentType.integer(1, 100000))
                                .executes(ctx -> setSpeed(ctx, IntegerArgumentType.getInteger(ctx, "multiplier")))))
                .then(Commands.literal("status").executes(SleepCommands::status))
                .then(Commands.literal("help").executes(SleepCommands::help)));
    }

    private static CompletableFuture<Suggestions> suggestMode(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        builder.suggest("instant", Component.literal("原版：达到比例直接跳到早晨"));
        builder.suggest("accelerate", Component.literal("加速：达到比例后时间快进到早晨"));
        return builder.buildFuture();
    }

    /** 中文标签：INSTANT = 原版，ACCELERATE = 加速。 */
    private static String modeLabel(SkipMode mode) {
        return mode == SkipMode.INSTANT ? "原版 (instant)" : "加速 (accelerate)";
    }

    private static int showRatio(CommandContext<CommandSourceStack> ctx) {
        int pct = SleepConfig.SLEEP_PERCENTAGE.get();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "当前睡觉优化比例为 " + pct + "%（达到该比例即可跳过夜晚）"), false);
        return 1;
    }

    private static int setRatio(CommandContext<CommandSourceStack> ctx, int value) {
        if (value % 10 != 0) {
            ctx.getSource().sendFailure(Component.literal(
                    "错误：比例必须是 10 的倍数（10/20/30/…/100）。"));
            return 0;
        }
        SleepConfig.setPercentage(value);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "已将睡觉优化比例调整为 " + value + "%"), true);
        return 1;
    }

    private static int showMode(CommandContext<CommandSourceStack> ctx) {
        SkipMode mode = SleepConfig.SKIP_MODE.get();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "当前夜晚跳过模式为 " + modeLabel(mode)
                        + "\n可设为：instant（原版）/ accelerate（加速）"), false);
        return 1;
    }

    private static int setMode(CommandContext<CommandSourceStack> ctx, String value) {
        SkipMode mode = SkipMode.byName(value);
        if (mode == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "错误：无效的方式 \"" + value + "\"，可用：instant 或 accelerate"));
            return 0;
        }
        SleepConfig.setMode(mode);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "已将夜晚跳过模式设为 " + modeLabel(mode)), true);
        return 1;
    }

    private static int showSpeed(CommandContext<CommandSourceStack> ctx) {
        int speed = SleepConfig.ACCELERATE_SPEED.get();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "当前加速倍速为 " + speed + "（数值越大，加速到早晨越快）"), false);
        return 1;
    }

    private static int setSpeed(CommandContext<CommandSourceStack> ctx, int value) {
        SleepConfig.setSpeed(value);
        ctx.getSource().sendSuccess(() -> Component.literal(
                "已将加速倍速设为 " + value), true);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        int pct = SleepConfig.SLEEP_PERCENTAGE.get();
        SkipMode mode = SleepConfig.SKIP_MODE.get();
        int speed = SleepConfig.ACCELERATE_SPEED.get();
        String extra = mode == SkipMode.ACCELERATE ? "\n加速倍速： " + speed : "";
        ctx.getSource().sendSuccess(() -> Component.literal(
                "服务器睡觉设置 ->\n睡觉比例： " + pct + "%\n跳过方式： " + modeLabel(mode) + extra), false);
        return 1;
    }

    private static int help(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "/sleep ratio [10~100的倍数] 查看/设置睡觉比例\n"
                + "/sleep mode [instant|accelerate] 查看/设置跳过方式（原版/加速）\n"
                + "/sleep speed [倍速] 查看/设置加速倍速\n"
                + "/sleep status 查看当前设置\n"
                + "/sleep help 显示帮助"), false);
        return 1;
    }
}
