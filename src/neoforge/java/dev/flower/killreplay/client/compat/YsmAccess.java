package dev.flower.killreplay.client.compat;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.fml.ModList;

record YsmAccess(AttachmentType<?> key) {
    static boolean supported() {
        return ModList.get().getModContainerById("yes_steve_model")
                .map(mod -> mod.getModInfo().getVersion().toString().split("[-+]", 2)[0].equals("2.6.5"))
                .orElse(false);
    }

    static YsmAccess resolve() throws ReflectiveOperationException {
        Class<?> provider = Class.forName("com.elfmcys.yesstevemodel.OoooO0OO0000O00oo0Oo00OO");
        return new YsmAccess((AttachmentType<?>) provider.getField("oOo0OO0O0o000OO0O000oo0o").get(null));
    }

    Object get(Player player) {
        return player.getData(key);
    }

    static final String DATA = "OoooO0OO0000O00oo0Oo00OO";
    static final String ACTIVE = "oOooO00OOooOO0ooo000o0o0";
    static final String DISABLED = "ooOoO0OOO0oOo0Oo00oo000o";
    static final String DISABLE = "oOoo00O0o0oO0o0oO00OO0O0";
    static final String MODEL = "O000OOo000oOOo0OO0oo0o0O";
    static final String TEXTURE = "oO0o0O0OoOOooooOo00O0o0o";
    static final String SELECT = "oOo0OO0O0o000OO0O000oo0o";
    static final String ACTOR = "ooo00OoO00OOOO0oOooOo0Oo";
    static final String REFRESH = "O0oo0O0O0O0oO0oooOOo00o0";
    static final String EVALUATE = "oOoo00O0o0oO0o0oO00OO0O0";
    static final String BODY = "O00OOOo00Oo0OO0000oOo0oo";
    static final String SELECTED_RIG = "O0O00oOooOo000oo00OoO0Oo";
    static final String RIG = "OOo0o0000Ooo0o00OO0oOOoO";
    static final String CHANNELS = "oOo0OO0O0o000OO0O000oo0o";
    static final String FLAGS = "oOoo00O0o0oO0o0oO00OO0O0";
    static final String DEFINITION = "oo0o0Oooo0OOO00OOo0OO000";
    static final String LOOKUP = "oo0o0Oooo0OOO00OOo0OO000";
    static final String SKELETON = "o0ooO0ooO00oo0o00Oo00000";
}
