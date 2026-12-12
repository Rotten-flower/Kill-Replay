package dev.flower.killreplay.client.compat;

import net.minecraft.world.entity.player.Player;
import java.lang.reflect.Method;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;

record YsmAccess(Object key, Method getData) {
    static boolean supported() {
        return FabricLoader.getInstance().getModContainer("yes_steve_model")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString().split("[-+]", 2)[0].equals("2.6.5"))
                .orElse(false);
    }

    static YsmAccess resolve() throws ReflectiveOperationException {
        Class<?> provider = Class.forName("com.elfmcys.yesstevemodel.O0Oo000000o0OO0OOoooOoo0");
        var key = provider.getField("OoOo0OooO0OOO0Oo00000o00");
        return new YsmAccess(key.get(null), Player.class.getMethod(key.getName(), key.getType()));
    }

    Object get(Player player) throws ReflectiveOperationException {
        return ((Optional<?>) getData.invoke(player, key)).orElse(null);
    }

    static final String DATA = "ooO0OOoo0o0OoO00oOO0o0o0";
    static final String ACTIVE = "O0ooOOO0O0o0OO0OOo0Ooo0O";
    static final String DISABLED = "oO0O0oO0OOOo0oOO0OO0o0O0";
    static final String DISABLE = "OoooO000OO0OoO0o0o0ooooO";
    static final String MODEL = "oOo0Oo00Ooo00oo0o0O00000";
    static final String TEXTURE = "OOOOo00O0OOOOooO0o00OooO";
    static final String SELECT = "OoOo0OooO0OOO0Oo00000o00";
    static final String ACTOR = "OOOO000oOooooooo0oOO0OO0";
    static final String REFRESH = "OO0OO0oOO0oOoOo0o0ooOo0o";
    static final String EVALUATE = "OoooO000OO0OoO0o0o0ooooO";
    static final String BODY = "oO0Oooo00oO0o000Oo0oo0O0";
    static final String SELECTED_RIG = "OOoo0OOOooO0o00ooooOoooO";
    static final String RIG = "Ooo0OOoO0oooOoO0OoOo0Oo0";
    static final String CHANNELS = "OoOo0OooO0OOO0Oo00000o00";
    static final String FLAGS = "OoooO000OO0OoO0o0o0ooooO";
    static final String DEFINITION = "OoOOo0OOoooO00o00o0ooO0o";
    static final String LOOKUP = "Oo0OOOo00Oo00000o0oOoOoo";
    static final String SKELETON = "o00oo00o000oo00o00OOooOO";
}
