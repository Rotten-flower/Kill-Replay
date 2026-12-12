package dev.flower.killreplay.client.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;

record YsmAccess(Capability<?> key) {
    static boolean supported() {
        return ModList.get().getModContainerById("yes_steve_model")
                .map(mod -> mod.getModInfo().getVersion().toString().split("[-+]", 2)[0].equals("2.6.5"))
                .orElse(false);
    }

    static YsmAccess resolve() throws ReflectiveOperationException {
        Class<?> provider = Class.forName("com.elfmcys.yesstevemodel.O0OooOo0oOOoOoOoOooO000o");
        return new YsmAccess((Capability<?>) provider.getField("Oo0Oo0o00O00Oo0OOoOOoooo").get(null));
    }

    Object get(Player player) {
        return player.getCapability(key).orElse(null);
    }

    static final String DATA = "o0OOO0o0o0OOo000oO00o00O";
    static final String ACTIVE = "o0ooooOo0o000OOo0oO00OoO";
    static final String DISABLED = "o0OooO00ooo0OO000O0OoOoO";
    static final String DISABLE = "o0OOooo0o0OO00OoOOOo0o0O";
    static final String MODEL = "ooooO0o00oO0Oo0OOo0O0O0o";
    static final String TEXTURE = "oOoO0Oo0oO0o00O0oO0ooooo";
    static final String SELECT = "Oo0Oo0o00O00Oo0OOoOOoooo";
    static final String ACTOR = "OO00OOOOo0Ooo0oo0o0Oo0OO";
    static final String REFRESH = "oOo0o0000OOOO0OooooO00oo";
    static final String EVALUATE = "o0OOooo0o0OO00OoOOOo0o0O";
    static final String BODY = "OOOoOO000000o0o0oOooo0o0";
    static final String SELECTED_RIG = "o0o0Oooo00OoOoOOOooo0000";
    static final String RIG = "oOOOo0OOO0ooooo0O00OO0o0";
    static final String CHANNELS = "Oo0Oo0o00O00Oo0OOoOOoooo";
    static final String FLAGS = "o0OOooo0o0OO00OoOOOo0o0O";
    static final String DEFINITION = "O0ooooOO0oOo000O0Oo00OOO";
    static final String LOOKUP = "o0OooO00ooo0OO000O0OoOoO";
    static final String SKELETON = "OOOO0O0O000O000000oOOO0o";
}
