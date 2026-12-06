package com.xiaozhiserversleep.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;

/** /serversleep (别名 /sleep) —— 查看与修改睡觉跳过设置。 */
public class CommandServerSleep extends CommandBase {

    @Override
    public String getCommandName() {
        return "serversleep";
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("sleep");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/serversleep <ratio|mode|speed|status|help>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            printHelp(sender);
            return;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("ratio".equals(sub)) {
            if (args.length >= 2) {
                setRatio(sender, args[1]);
            } else {
                showRatio(sender);
            }
        } else if ("mode".equals(sub)) {
            if (args.length >= 2) {
                setMode(sender, args[1]);
            } else {
                showMode(sender);
            }
        } else if ("speed".equals(sub)) {
            if (args.length >= 2) {
                setSpeed(sender, args[1]);
            } else {
                showSpeed(sender);
            }
        } else if ("status".equals(sub)) {
            showStatus(sender);
        } else {
            printHelp(sender);
        }
    }

    private void showRatio(ICommandSender sender) {
        send(sender, "当前睡觉比例为 " + SleepConfig.getSleepPercentage() + "%（在线玩家中有该比例睡着即可跳过夜晚）");
    }

    private void setRatio(ICommandSender sender, String raw) {
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            send(sender, "错误：比例必须是数字（10~100，且为 10 的倍数）。");
            return;
        }
        if (value < 10 || value > 100 || value % 10 != 0) {
            send(sender, "错误：比例必须是 10 的倍数（10/20/30/…/100）。");
            return;
        }
        SleepConfig.setSleepPercentage(value);
        send(sender, "已将睡觉比例调整为 " + SleepConfig.getSleepPercentage() + "%");
    }

    private void showMode(ICommandSender sender) {
        send(sender, "当前跳过方式为 " + modeLabel(SleepConfig.getSkipMode()) + "（可设为 instant / accelerate）");
    }

    private void setMode(ICommandSender sender, String raw) {
        SkipMode mode = SkipMode.byName(raw);
        if (mode == null) {
            send(sender, "错误：无效的方式 \"" + raw + "\"，可用：instant 或 accelerate");
            return;
        }
        SleepConfig.setSkipMode(mode);
        send(sender, "已将跳过方式设为 " + modeLabel(mode));
    }

    private void showSpeed(ICommandSender sender) {
        send(sender, "当前加速倍速为 " + SleepConfig.getAccelerateSpeed() + "（每 tick 推进的时间刻数）");
    }

    private void setSpeed(ICommandSender sender, String raw) {
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            send(sender, "错误：倍速必须是 1~100000 的整数。");
            return;
        }
        if (value < 1 || value > 100000) {
            send(sender, "错误：倍速必须是 1~100000 的整数。");
            return;
        }
        SleepConfig.setAccelerateSpeed(value);
        send(sender, "已将加速倍速设为 " + SleepConfig.getAccelerateSpeed());
    }

    private void showStatus(ICommandSender sender) {
        StringBuilder sb = new StringBuilder();
        sb.append("服务器睡觉设置 ->\n");
        sb.append("睡觉比例： ").append(SleepConfig.getSleepPercentage()).append("%\n");
        sb.append("跳过方式： ").append(modeLabel(SleepConfig.getSkipMode()));
        if (SleepConfig.getSkipMode() == SkipMode.ACCELERATE) {
            sb.append("\n加速倍速： ").append(SleepConfig.getAccelerateSpeed());
        }
        sb.append("\n深睡判定： ").append(SleepConfig.isRequireDeepSleep() ? "开启（需闭眼 5 秒）" : "关闭（躺下即算）");
        send(sender, sb.toString());
    }

    private void printHelp(ICommandSender sender) {
        send(sender,
                "/serversleep ratio [10~100的倍数] 查看/设置睡觉比例\n"
                        + "/serversleep mode [instant|accelerate] 查看/设置跳过方式\n"
                        + "/serversleep speed [倍速] 查看/设置加速倍速\n"
                        + "/serversleep status 查看当前设置\n"
                        + "/serversleep help 显示本帮助");
    }

    private static String modeLabel(SkipMode mode) {
        return mode == SkipMode.INSTANT ? "原版（instant）" : "加速（accelerate）";
    }

    private static void send(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "ratio", "mode", "speed", "status", "help");
        }
        if (args.length == 2 && "mode".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "instant", "accelerate");
        }
        return new ArrayList<String>();
    }
}
