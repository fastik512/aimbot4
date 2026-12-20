package com.example.aimbot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class AimbotMod implements ClientModInitializer {

    private static KeyBinding toggleKey;
    private static KeyBinding espKey;
    public static AimbotConfig CONFIG;

    @Override
    public void onInitializeClient() {
        CONFIG = AimbotConfig.load();
        EspRenderer.register();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aimbot.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.aimbot"
        ));

        espKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aimbot.esp",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "category.aimbot"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (toggleKey.wasPressed()) {
                CONFIG.enabled = !CONFIG.enabled;
                CONFIG.save();
                client.player.sendMessage(Text.literal("Aimbot: " + (CONFIG.enabled ? "ON" : "OFF")), true);
            }

            while (espKey.wasPressed()) {
                CONFIG.espEnabled = !CONFIG.espEnabled;
                CONFIG.save();
                client.player.sendMessage(Text.literal("ESP: " + (CONFIG.espEnabled ? "ON" : "OFF")), true);
            }

            if (!CONFIG.enabled || client.world == null) return;

            PlayerEntity target = findTarget(client);
            if (target == null) return;
            aimAt(client, target);
        });
    }

    private static PlayerEntity findTarget(MinecraftClient client) {
        PlayerEntity self = client.player;
        PlayerEntity best = null;
        double bestDistSq = CONFIG.radius * CONFIG.radius;

        for (PlayerEntity p : client.world.getPlayers()) {
            if (p == self || p.isDead() || !p.isAlive()) continue;
            double dSq = self.squaredDistanceTo(p);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                best = p;
            }
        }
        return best;
    }

    private static void aimAt(MinecraftClient client, PlayerEntity target) {
        PlayerEntity self = client.player;
        Vec3d eyeSelf = self.getEyePos();
        Vec3d eyeTarget = target.getEyePos();

        double dx = eyeTarget.x - eyeSelf.x;
        double dy = eyeTarget.y - eyeSelf.y;
        double dz = eyeTarget.z - eyeSelf.z;

        double horiz = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float targetPitch = (float) (Math.toDegrees(-Math.atan2(dy, horiz)));

        float yaw = self.getYaw();
        float pitch = self.getPitch();

        float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
        float dPitch = targetPitch - pitch;

        float maxStep = CONFIG.turnSpeed / 20.0f;

        yaw += MathHelper.clamp(dYaw, -maxStep, maxStep);
        pitch += MathHelper.clamp(dPitch, -maxStep, maxStep);
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);

        self.setYaw(yaw);
        self.setPitch(pitch);
    }
}
