package dev.flower.killreplay.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.KillReplay;
import dev.flower.killreplay.Settings;
import dev.flower.killreplay.client.compat.YsmAppearance;
import dev.flower.killreplay.network.DamageMark;
import dev.flower.killreplay.network.Fatality;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class Scene extends DeathScreen {
    private static final double CUT = 0.94;
    private static final ResourceLocation VIGNETTE = ResourceLocation.tryParse("textures/misc/vignette.png");
    private static final List<String> MODES = List.of("orbit", "eyes", "shoulder", "victim");
    final LocalPlayer player;
    private final Fatality death;
    private final Framing framing;
    private final Framing.View eyes;
    private final RemotePlayer body;
    private final int deathAge;
    private final Timeline timeline;
    private final List<String> replayModes;
    private final long start = Util.getMillis();
    private final double duration;
    private double frameTime;
    private String mode = Settings.VIEW.get().name().toLowerCase(java.util.Locale.ROOT);
    boolean sent;
    private long requested;

    Scene(LocalPlayer player, Fatality death) {
        super(null, false);
        this.player = player;
        this.death = death;
        framing = new Framing(death);
        eyes = new Framing.View(player.getEyePosition(), player.getYRot(), player.getXRot());
        timeline = History.take(player, death);
        duration = timeline == null ? 3 : CUT + timeline.duration();
        replayModes = new ArrayList<>();
        replayModes.add("orbit");
        if (timeline != null && death.target() != death.victim() && timeline.living(death.target())) {
            replayModes.add("eyes");
            replayModes.add("shoulder");
        }
        replayModes.add("victim");
        if (timeline != null && timeline.flight()) replayModes.add("flight");
        body = new RemotePlayer(Minecraft.getInstance().level, player.getGameProfile());
        deathAge = player.tickCount;
        YsmAppearance.copy(player, body);
        body.setHealth(0);
        body.setPos(death.position());
        body.setYRot(player.getYRot());
        body.yBodyRot = body.yBodyRotO = player.yBodyRot;
        body.yHeadRot = body.yHeadRotO = player.yHeadRot;
        body.setOldPosAndRot();
        body.setPose(Pose.STANDING);
        for (EquipmentSlot slot : EquipmentSlot.values()) body.setItemSlot(slot, player.getItemBySlot(slot).copy());
    }

    @Override protected void init() {}
    @Override public boolean isPauseScreen() { return false; }

    private double elapsed() {
        return (Util.getMillis() - start) / 1000.0;
    }

    @Override
    public void tick() {
        if (minecraft.player != player) {
            minecraft.setScreen(null);
        } else if (!sent && elapsed() >= duration) {
            respawn();
        } else if (sent && Util.getMillis() - requested > 5000) {
            minecraft.setScreen(new DeathScreen(death.cause(), false));
        } else if (timeline != null && Settings.SOUND.get() && !sent && elapsed() > CUT + 0.1) {
            timeline.sound(minecraft, elapsed() - CUT);
        }
    }

    private void respawn() {
        if (sent || player != minecraft.player) return;
        sent = true;
        requested = Util.getMillis();
        player.respawn();
    }

    private Entity target() {
        if (timeline != null) return death.target() == death.victim() ? null : timeline.actor(death.target());
        Entity entity = player.level().getEntity(death.target());
        if (entity == null || entity == player || !entity.isAlive() || entity.isInvisibleTo(player)) return null;
        return entity.distanceToSqr(death.position()) <= 96 * 96 ? entity : null;
    }

    private List<String> modes() {
        if (timeline != null) {
            if (!timeline.living(death.target())) {
                replayModes.remove("eyes");
                replayModes.remove("shoulder");
            }
            if (!timeline.flight()) replayModes.remove("flight");
            return replayModes;
        }
        Entity target = target();
        if (target == null) return List.of("victim");
        return target instanceof LivingEntity ? MODES : List.of("orbit", "victim");
    }

    private String selected() {
        List<String> available = modes();
        return available.contains(mode) ? mode : available.get(0);
    }

    boolean switchable() { return elapsed() >= (timeline == null ? 0.74 : CUT) && modes().size() > 1; }

    boolean replaying() { return timeline != null && frameTime >= CUT; }

    public boolean hasRecordedEffects() { return replaying() && timeline.effects() != Effects.EMPTY; }

    boolean suppressLiveAudio() { return timeline != null && elapsed() >= CUT; }

    public float ambientVolume() {
        double time = elapsed();
        double fade = Framing.ease((time - 0.13) / 0.13) * (1 - Framing.ease((time - 0.40) / 0.34));
        return (float) (1 - 0.55 * fade);
    }

    boolean damageAvailable() { return !death.damage().isEmpty(); }

    double fov(double base) { return base - 5 * (1 - Framing.ease(elapsed() / 0.36)); }

    Component label() { return Component.translatable(KillReplay.ID + ".switch"); }

    private void cycle() {
        if (!switchable()) return;
        List<String> available = modes();
        mode = available.get((available.indexOf(selected()) + 1) % available.size());
        framing.reset();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE && elapsed() > 0.18) respawn();
        else if (minecraft.options.keyTogglePerspective.matches(key, scan)) cycle();
        return true;
    }

    @Override
    public boolean mouseClicked(double left, double top, int button) {
        if (minecraft.options.keyTogglePerspective.matchesMouse(button)) cycle();
        return true;
    }

    @Override
    public boolean mouseDragged(double left, double top, int button, double horizontal, double vertical) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) framing.rotate(horizontal, vertical);
        return true;
    }

    private float partialTick;

    public float partialTick() { return partialTick; }

    public Framing.View camera(float partial) {
        partialTick = partial;
        frameTime = elapsed();
        if (frameTime < (timeline == null ? 0.74 : CUT)) return framing.opening(eyes, frameTime);
        if (timeline == null) {
            String view = selected();
            Framing.View next = framing.frame(view, target(), death.position().add(0, 0.5, 0), partial, frameTime - 0.74);
            return frameTime < 1.16 && !view.equals("eyes") ? framing.arrive(framing.opening(eyes, frameTime), next, frameTime) : next;
        }
        double replayTime = frameTime - CUT;
        timeline.seek(replayTime);
        Entity victim = timeline.actor(death.victim());
        Vec3 focus = victim == null ? death.position() : victim.position();
        String view = selected();
        Entity actor = target();
        if (view.equals("flight")) {
            Entity projectile = timeline.actor(death.direct());
            if (projectile != null) {
                Vec3 point = projectile.position();
                Vec3 direction = projectile.getDeltaMovement().normalize();
                if (direction.lengthSqr() < 0.001) direction = focus.subtract(point).normalize();
                Vec3 behind = framing.clip(point, point.subtract(direction.scale(2.1)).add(0, 0.65, 0));
                return Framing.look(behind, point.add(direction.scale(1.2)));
            }
            view = "victim";
        }
        double reveal = Framing.ease((replayTime - timeline.impactAt() + 0.95) / 0.75);
        Vec3 subject = focus.add(0, 0.7, 0);
        if (view.equals("orbit")) {
            Entity projectile = timeline.flight() ? timeline.actor(death.direct()) : null;
            if (projectile != null || timeline.flight() && replayTime >= timeline.impactAt()) {
                return framing.projectileShot(actor, projectile, subject, partial, replayTime,
                        timeline.impactAt(), reveal);
            }
            if (actor == null) actor = timeline.actor(death.direct());
        }
        return framing.frame(view, actor, subject, partial, replayTime, reveal, victim);
    }

    boolean hidden(Entity entity) {
        if (replaying()) {
            return timeline.includes(entity.getId()) || entity == player
                    || entity.distanceToSqr(death.position()) < 48 * 48 && (entity instanceof Projectile
                    || entity instanceof PrimedTnt || entity instanceof FallingBlockEntity);
        }
        return entity == player || (timeline == null && frameTime >= 0.74
                && entity.getId() == death.target() && selected().equals("eyes"));
    }

    public AbstractClientPlayer hands() {
        return frameTime >= (timeline == null ? 0.74 : CUT) && selected().equals("eyes")
                && target() instanceof AbstractClientPlayer attacker ? attacker : null;
    }

    public float animation(float partial) { return timeline == null ? partial : timeline.partial(); }

    void draw(WorldFrame frame) {
        if (replaying()) {
            timeline.blocks().render(minecraft, frame);
            timeline.effects().render(frame, timeline.effectPartial());
            Entity hidden = selected().equals("eyes") ? target() : null;
            for (int id : timeline.visible()) {
                Entity actor = timeline.actor(id);
                if (actor != null && actor != hidden && actor.distanceToSqr(frame.camera()) <= 72 * 72) {
                    timeline.drawActor(id, actor, () -> drawEntity(frame, actor, timeline.partial()));
                }
            }
        } else {
            double age = elapsed() * 20;
            body.deathTime = Mth.clamp((int) age + 1, 1, 20);
            body.tickCount = deathAge + (int) age;
            if (age >= 4) drawEntity(frame, body, (float) (age % 1));
        }
        minecraft.renderBuffers().bufferSource().endBatch();
    }

    public boolean hidesBlock(BlockPos pos) {
        return replaying() && timeline.effects().includes(pos);
    }

    void captureAftermath(java.util.function.Function<LocalPlayer, Effects> capture) {
        if (timeline != null && elapsed() < 0.61) timeline.addAftermath(capture.apply(player));
    }

    void blockChanged(BlockPos pos, BlockState before, BlockState after) {
        if (timeline == null || pos.distToCenterSqr(death.position().x, death.position().y, death.position().z) > 48 * 48) return;
        timeline.blocks().add(new BlockHistory.Change(timeline.endFrame(), pos.immutable(), before, after));
    }

    private void drawEntity(WorldFrame frame, Entity entity, float partial) {
        EntityRenderDispatcher renderer = minecraft.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 delta = entity.position().subtract(frame.camera());
        // A failed custom renderer may leave its stack unbalanced.
        PoseStack pose = new PoseStack();
        pose.last().pose().set(frame.pose().last().pose());
        pose.last().normal().set(frame.pose().last().normal());
        renderer.render(entity, delta.x, delta.y, delta.z, entity.getYRot(), partial,
                pose, buffers, renderer.getPackedLightCoords(entity, partial));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        double time = frameTime;
        double remaining = Math.max(0, duration - time);
        double impact = 1 - Framing.ease(time / 0.53);
        if (impact > 0) {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                    GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
            graphics.setColor((float) (0.40 * impact), (float) (0.58 * impact), (float) (0.63 * impact), 1);
            graphics.blit(VIGNETTE, 0, 0, width, height, 0, 0, 256, 256, 256, 256);
            graphics.setColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
        double cut = timeline == null ? 0 : 1 - Framing.ease(Math.abs(time - CUT) / (time < CUT ? 0.15 : 0.21));
        double opacity = Math.max(cut, Framing.ease(1 - remaining / 0.22));
        if (sent) opacity = 0.78;
        if (opacity > 0) graphics.fill(0, 0, width, height, ((int) (opacity * 255)) << 24);
        if (minecraft.options.hideGui) return;
        int center = width / 2;
        int bottom = height - 28;
        boolean replay = replaying();
        String title = replay ? ".replay" : time < 0.74 || timeline != null ? ".eliminated" : ".live";
        int titleColor = replay ? 0xFFE5EEE9 : time < 0.74 ? 0xFFFFC7AA : 0xFFE2E7E9;
        graphics.drawCenteredString(font, Component.translatable(KillReplay.ID + title), center, 18, titleColor);
        Component text = sent ? Component.translatable(KillReplay.ID + ".wait")
                : Component.translatable(KillReplay.ID + ".respawn", (int) Math.ceil(remaining));
        if (replay && Settings.HUD.get()) {
            drawTimeline(graphics, center, bottom + 4, time - CUT, text);
        } else {
            graphics.drawCenteredString(font, text, center, bottom, 0xFFE4E7EB);
            graphics.drawCenteredString(font, font.substrByWidth(death.cause(), width - 32).getString(),
                    center, bottom - 15, 0xFFFFFFFF);
        }
        if ((Settings.RECAP.get() || hasShiftDown()) && damageAvailable()) drawDamage(graphics, center, bottom - 28);
    }

    private void drawTimeline(GuiGraphics graphics, int center, int baseline, double time, Component countdown) {
        int half = Math.min(104, center - 24);
        int left = center - half;
        int right = center + half;
        int hit = left + (int) Math.round(2 * half * timeline.impactAt() / timeline.duration());
        double after = time - timeline.impactAt();
        Component source = death.source().getString().isBlank()
                ? Component.translatableWithFallback(KillReplay.ID + ".damage." + death.type(), death.cause().getString())
                : death.source();
        if (death.type().equals("arrow") && !death.source().getString().isBlank()) {
            source = Component.translatable(KillReplay.ID + ".arrow", source);
        }
        int countdownLeft = right - font.width(countdown);
        String label = font.substrByWidth(source, Math.max(0, countdownLeft - left - 8)).getString();
        graphics.drawString(font, label, left, baseline - 15, 0xFFF8FBF6);
        graphics.drawString(font, countdown, countdownLeft, baseline - 15, 0xFFF4F4E9);
        graphics.fill(left, baseline + 1, right, baseline + 3, 0x60212B25);
        graphics.fill(left, baseline, hit - 4, baseline + 2, 0x65F9FFF2);
        graphics.fill(hit + 5, baseline, right, baseline + 2, 0x40F9FFF2);
        int played = (int) Math.round((hit - 4 - left) * Mth.clamp(time / timeline.impactAt(), 0, 1));
        if (played > 0) graphics.fill(left, baseline, left + played, baseline + 2, 0xFFF8FAF2);
        int tail = (int) Math.round((right - hit - 5) * Mth.clamp(after / (timeline.duration() - timeline.impactAt()), 0, 1));
        if (tail > 0) graphics.fill(hit + 5, baseline, hit + 5 + tail, baseline + 2, 0xFFF0C99B);
        int radius = after >= 0 && after < 0.16 ? 3 : 2;
        for (int row = -radius; row <= radius; row++) {
            int span = radius - Math.abs(row);
            graphics.fill(hit - span, baseline + row, hit + span + 1, baseline + row + 1, 0xFFFFC381);
        }
        int tenths = Math.max(1, (int) Math.ceil(timeline.untilImpact(time) * 10));
        Component clock = after >= 0 ? Component.translatable(KillReplay.ID + ".after")
                : Component.translatable(KillReplay.ID + ".before", tenths / 10 + "." + tenths % 10);
        graphics.drawString(font, clock, left, baseline + 6, 0xFFF3F4EB);
        Component marker = Component.translatable(KillReplay.ID + ".impact");
        graphics.drawCenteredString(font, marker, Math.min(hit, width - font.width(marker) / 2 - 4), baseline + 6, 0xFFFFE0B5);
    }

    private void drawDamage(GuiGraphics graphics, int center, int nearby) {
        int top = nearby - death.damage().size() * 12;
        graphics.drawCenteredString(font, Component.translatable(KillReplay.ID + ".damage"), center, top - 14, 0xFFB9CACB);
        for (int index = 0; index < death.damage().size(); index++) {
            DamageMark mark = death.damage().get(index);
            float damage = Math.round(mark.damage() * 10) / 10F;
            Component line = Component.translatable(KillReplay.ID + ".damage_line", mark.source(), damage);
            graphics.drawCenteredString(font, font.substrByWidth(line, width - 32).getString(), center, top + index * 12,
                    index == 0 ? 0xFFFFCF9E : 0xFFDBE0DF);
        }
    }
}
