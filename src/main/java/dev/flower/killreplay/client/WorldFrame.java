package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;

public record WorldFrame(PoseStack pose, Vec3 camera) {}
