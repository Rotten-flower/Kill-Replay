package dev.flower.killreplay;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Settings {
    public enum View { ORBIT, EYES, SHOULDER, VICTIM, FLIGHT }

    private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ENABLED = CLIENT
            .comment("Replay the moments before death. Turn off to use Death Cam instead.")
            .translation(KillReplay.ID + ".config.enabled").define("enabled", true);
    public static final ModConfigSpec.IntValue SECONDS = CLIENT
            .comment("Seconds of history to replay, excluding transitions and slow motion.")
            .translation(KillReplay.ID + ".config.historySeconds").defineInRange("historySeconds", 3, 1, 10);
    public static final ModConfigSpec.EnumValue<View> VIEW = CLIENT
            .comment("Starting camera view for each replay.")
            .translation(KillReplay.ID + ".config.startView").defineEnum("startView", View.ORBIT);
    public static final ModConfigSpec.BooleanValue SLOW = CLIENT
            .comment("Slow down the final hit.")
            .translation(KillReplay.ID + ".config.slowMotion").define("slowMotion", true);
    public static final ModConfigSpec.BooleanValue GRADE = CLIENT
            .comment("Apply a color filter during replays.")
            .translation(KillReplay.ID + ".config.replayFilter").define("replayFilter", true);
    public static final ModConfigSpec.BooleanValue SOUND = CLIENT
            .comment("Play recorded sounds during replays.")
            .translation(KillReplay.ID + ".config.replaySound").define("replaySound", true);
    public static final ModConfigSpec.BooleanValue HUD = CLIENT
            .comment("Show the replay timeline.")
            .translation(KillReplay.ID + ".config.showTimeline").define("showTimeline", true);
    public static final ModConfigSpec.BooleanValue RECAP = CLIENT
            .comment("Show recent damage without holding Shift.")
            .translation(KillReplay.ID + ".config.alwaysShowRecap").define("alwaysShowRecap", false);
    public static final ModConfigSpec.BooleanValue HINTS = CLIENT
            .comment("Show controls during replays.")
            .translation(KillReplay.ID + ".config.showControls").define("showControls", true);
    public static final ModConfigSpec SPEC = CLIENT.build();

    private static final ModConfigSpec.Builder SERVER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ALLOW_REPLAY = SERVER
            .comment("Allow replays and killer tracking in this world.")
            .translation(KillReplay.ID + ".config.allowReplay").define("allowReplay", true);
    public static final ModConfigSpec SERVER_SPEC = SERVER.build();
}
