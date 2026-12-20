package com.example.aimbot;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class EspRenderer {

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null || !AimbotMod.CONFIG.espEnabled) return;

            MatrixStack matrices = context.matrixStack();
            if (matrices == null) return;

            Vec3d camPos = context.camera().getPos();
            VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();

            for (PlayerEntity p : client.world.getPlayers()) {
                if (p == client.player) continue;
                renderPlayerESP(matrices, p, camPos, immediate, context.camera(), client);
            }

            immediate.draw();
        });
    }

    private static void renderPlayerESP(MatrixStack matrices, PlayerEntity p, Vec3d camPos,
                                        VertexConsumerProvider.Immediate immediate, Camera camera,
                                        MinecraftClient client) {

        Box box = p.getBoundingBox();
        float minX = (float) (box.minX - camPos.x);
        float minY = (float) (box.minY - camPos.y);
        float minZ = (float) (box.minZ - camPos.z);
        float maxX = (float) (box.maxX - camPos.x);
        float maxY = (float) (box.maxY - camPos.y);
        float maxZ = (float) (box.maxZ - camPos.z);

        matrices.push();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        VertexConsumer boxConsumer = immediate.getBuffer(RenderLayer.getLines());
        drawBox(boxConsumer, mat, minX, minY, minZ, maxX, maxY, maxZ, 0f, 1f, 0f, 0.8f);

        Vec3d head = p.getEyePos().subtract(camPos);
        Vec3d feet = p.getPos().subtract(camPos);

        float headX = (float) head.x;
        float headY = (float) head.y;
        float headZ = (float) head.z;

        float bodyX = (float) (p.getX() - camPos.x);
        float bodyZ = (float) (p.getZ() - camPos.z);
        float hipY = (float) ((p.getY() + p.getHeight() * 0.45) - camPos.y);

        float yawRad = (float) Math.toRadians(p.getYaw());
        float sideX = (float) Math.cos(yawRad) * 0.28f;
        float sideZ = (float) Math.sin(yawRad) * 0.28f;

        Vec3d lShoulder = new Vec3d(bodyX + sideX, (p.getY() + p.getHeight() * 0.78) - camPos.y, bodyZ + sideZ);
        Vec3d rShoulder = new Vec3d(bodyX - sideX, (p.getY() + p.getHeight() * 0.78) - camPos.y, bodyZ - sideZ);
        Vec3d lHand = new Vec3d(bodyX + sideX * 1.3, (p.getY() + p.getHeight() * 0.5) - camPos.y, bodyZ + sideZ * 1.3);
        Vec3d rHand = new Vec3d(bodyX - sideX * 1.3, (p.getY() + p.getHeight() * 0.5) - camPos.y, bodyZ - sideZ * 1.3);

        Vec3d lFoot = new Vec3d(bodyX + sideX * 0.5, feet.y, bodyZ + sideZ * 0.5);
        Vec3d rFoot = new Vec3d(bodyX - sideX * 0.5, feet.y, bodyZ - sideZ * 0.5);

        VertexConsumer boneConsumer = immediate.getBuffer(RenderLayer.getLines());

        drawLine(boneConsumer, mat, headX, headY, headZ, bodyX, hipY, bodyZ, 1f, 1f, 1f, 1f);
        drawLine(boneConsumer, mat, (float) lShoulder.x, (float) lShoulder.y, (float) lShoulder.z,
                (float) rShoulder.x, (float) rShoulder.y, (float) rShoulder.z, 1f, 1f, 1f, 1f);
        drawLine(boneConsumer, mat, (float) lShoulder.x, (float) lShoulder.y, (float) lShoulder.z,
                (float) lHand.x, (float) lHand.y, (float) lHand.z, 1f, 1f, 1f, 1f);
        drawLine(boneConsumer, mat, (float) rShoulder.x, (float) rShoulder.y, (float) rShoulder.z,
                (float) rHand.x, (float) rHand.y, (float) rHand.z, 1f, 1f, 1f, 1f);
        drawLine(boneConsumer, mat, bodyX, hipY, bodyZ, (float) lFoot.x, (float) lFoot.y, (float) lFoot.z, 1f, 1f, 1f, 1f);
        drawLine(boneConsumer, mat, bodyX, hipY, bodyZ, (float) rFoot.x, (float) rFoot.y, (float) rFoot.z, 1f, 1f, 1f, 1f);

        String name = p.getName().getString();
        double dist = client.player.distanceTo(p);
        String label = name + " [" + String.format("%.1f", dist) + "m]";

        ItemStack mainHand = p.getMainHandStack();
        ItemStack offHand = p.getOffHandStack();

        drawText3D(client, matrices, immediate, label, bodyX,
                (float) (p.getY() + p.getHeight() + 0.4 - camPos.y), bodyZ, camera);

        if (!mainHand.isEmpty()) {
            drawText3D(client, matrices, immediate, "R: " + mainHand.getName().getString(), (float) lHand.x,
                    (float) lHand.y + 0.2f, (float) lHand.z, camera);
        }
        if (!offHand.isEmpty()) {
            drawText3D(client, matrices, immediate, "L: " + offHand.getName().getString(), (float) rHand.x,
                    (float) rHand.y + 0.2f, (float) rHand.z, camera);
        }

        matrices.pop();
    }

    private static void drawBox(VertexConsumer consumer, Matrix4f mat,
                                float minX, float minY, float minZ,
                                float maxX, float maxY, float maxZ,
                                float r, float g, float b, float a) {
        line(consumer, mat, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
        line(consumer, mat, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
        line(consumer, mat, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        line(consumer, mat, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
        line(consumer, mat, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(consumer, mat, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
        line(consumer, mat, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        line(consumer, mat, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
        line(consumer, mat, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
        line(consumer, mat, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(consumer, mat, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
        line(consumer, mat, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }

    private static void drawLine(VertexConsumer consumer, Matrix4f mat,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float r, float g, float b, float a) {
        line(consumer, mat, x1, y1, z1, x2, y2, z2, r, g, b, a);
    }

    private static void line(VertexConsumer c, Matrix4f m,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        c.vertex(m, x1, y1, z1).color(r, g, b, a).normal(0, 1, 0);
        c.vertex(m, x2, y2, z2).color(r, g, b, a).normal(0, 1, 0);
    }

    private static void drawText3D(MinecraftClient client, MatrixStack matrices,
                                   VertexConsumerProvider.Immediate immediate,
                                   String text, float x, float y, float z, Camera camera) {
        matrices.push();
        matrices.translate(x, y, z);
        matrices.multiply(camera.getRotation());
        float scale = -0.025f;
        matrices.scale(scale, scale, scale);

        client.textRenderer.draw(text, 0, 0, 0xFFFFFF, false, matrices.peek().getPositionMatrix(),
                immediate, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);

        matrices.pop();
    }
}
