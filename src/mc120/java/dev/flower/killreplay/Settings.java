package dev.flower.killreplay;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Settings {
    public enum View { ORBIT, EYES, SHOULDER, VICTIM, FLIGHT }

    private static final ForgeConfigSpec.Builder CLIENT = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue ENABLED = CLIENT
            .comment("Replay the moments before death. Turn off to use Death Cam instead.")
            .translation(KillReplay.ID + ".config.enabled").define("enabled", true);
    public static final ForgeConfigSpec.IntValue SECONDS = CLIENT
            .comment("Seconds of history to replay, excluding transitions and slow motion.")
            .translation(KillReplay.ID + ".config.historySeconds").defineInRange("historySeconds", 3, 1, 10);
    public static final ForgeConfigSpec.EnumValue<View> VIEW = CLIENT
            .comment("Starting camera view for each replay.")
            .translation(KillReplay.ID + ".config.startView").defineEnum("startView", View.ORBIT);
    public static final ForgeConfigSpec.BooleanValue SLOW = CLIENT
            .comment("Slow down the final hit.")
            .translation(KillReplay.ID + ".config.slowMotion").define("slowMotion", true);
    public static final ForgeConfigSpec.BooleanValue GRADE = CLIENT
            .comment("Apply a color filter during replays.")
            .translation(KillReplay.ID + ".config.replayFilter").define("replayFilter", true);
    public static final ForgeConfigSpec.BooleanValue SOUND = CLIENT
            .comment("Play recorded sounds during replays.")
            .translation(KillReplay.ID + ".config.replaySound").define("replaySound", true);
    public static final ForgeConfigSpec.BooleanValue HUD = CLIENT
            .comment("Show the replay timeline.")
            .translation(KillReplay.ID + ".config.showTimeline").define("showTimeline", true);
    public static final ForgeConfigSpec.BooleanValue RECAP = CLIENT
            .comment("Show recent damage without holding Shift.")
            .translation(KillReplay.ID + ".config.alwaysShowRecap").define("alwaysShowRecap", false);
    public static final ForgeConfigSpec.BooleanValue HINTS = CLIENT
            .comment("Show controls during replays.")
            .translation(KillReplay.ID + ".config.showControls").define("showControls", true);
    public static final ForgeConfigSpec SPEC = CLIENT.build();

    private static final ForgeConfigSpec.Builder SERVER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue ALLOW_REPLAY = SERVER
            .comment("Allow replays and killer tracking in this world.")
            .translation(KillReplay.ID + ".config.allowReplay").define("allowReplay", true);
    public static final ForgeConfigSpec SERVER_SPEC = SERVER.build();
}
