package com.backdoored.client.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class VisualTransformer implements IClassTransformer {
    private static final String HOOK = "com/backdoored/client/VisualHooks";
    private static final String RENDER_CHUNK = "(Lnet/minecraft/client/renderer/chunk/RenderChunk;)V";
    private static final String PARTICLE = "(Lnet/minecraft/client/particle/Particle;)V";
    private static final String FIRST_HAND = "(Lnet/minecraft/client/entity/AbstractClientPlayer;FF"
            + "Lnet/minecraft/util/EnumHand;FLnet/minecraft/item/ItemStack;F)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] code) {
        if (code == null || transformedName == null || !transformedName.startsWith("net.minecraft.client.")
                || !isTarget(transformedName)) {
            return code;
        }
        ClassNode node = new ClassNode();
        new ClassReader(code).accept(node, 0);
        int changes = 0;
        for (MethodNode method : node.methods) {
            if (patch(transformedName.substring(transformedName.lastIndexOf('.') + 1), method)) {
                changes++;
            }
        }
        if (changes == 0) {
            return code;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        LogManager.getLogger("backdoored").info("Applied visual hook in {}", transformedName);
        return writer.toByteArray();
    }

    private boolean isTarget(String name) {
        return name.equals("net.minecraft.client.renderer.EntityRenderer")
                || name.equals("net.minecraft.client.renderer.RenderItem")
                || name.equals("net.minecraft.client.renderer.ItemRenderer")
                || name.equals("net.minecraft.client.multiplayer.WorldClient")
                || name.equals("net.minecraft.client.particle.ParticleManager")
                || name.equals("net.minecraft.client.entity.AbstractClientPlayer")
                || name.equals("net.minecraft.client.renderer.ChunkRenderContainer")
                || name.equals("net.minecraft.client.renderer.chunk.RenderChunk");
    }

    private boolean patch(String simple, MethodNode method) {
        switch (simple) {
            case "EntityRenderer":
                return named(method, "orientCamera", "func_78467_g", "(F)V") && camera(method);
            case "RenderItem":
                return named(method, "renderEffect", "func_191966_a", "(Lnet/minecraft/client/renderer/block/model/IBakedModel;)V")
                        && glint(method);
            case "WorldClient":
                return named(method, "makeFireworks", "func_92088_a", "(DDDDDDLnet/minecraft/nbt/NBTTagCompound;)V")
                        && redirect(method, "addEffect", "func_78873_a", PARTICLE,
                        "fireworks", "(Lnet/minecraft/client/particle/ParticleManager;" + PARTICLE.substring(1));
            case "ParticleManager":
                if (named(method, "addEffect", "func_78873_a", PARTICLE)) {
                    guardParticle(method);
                    return true;
                }
                return false;
            case "ChunkRenderContainer":
                return named(method, "preRenderChunk", "func_178003_a", RENDER_CHUNK) && chunk(method, 1, "chunkDraw");
            case "RenderChunk":
                return named(method, "setPosition", "func_189562_a", "(III)V") && chunk(method, 0, "chunkPosition");
            case "ItemRenderer":
                return named(method, "renderItemInFirstPerson", "func_78440_a", "(F)V")
                        && redirect(method, "renderItemInFirstPerson", "func_187457_a", FIRST_HAND,
                        "hand", "(Lnet/minecraft/client/renderer/ItemRenderer;" + FIRST_HAND.substring(1));
            case "AbstractClientPlayer":
                return named(method, "getLocationSkin", "func_110306_p", "()Lnet/minecraft/util/ResourceLocation;")
                        && skin(method);
            default:
                return false;
        }
    }

    private boolean skin(MethodNode method) {
        boolean changed = false;
        for (AbstractInsnNode instruction : method.instructions.toArray()) {
            if (instruction.getOpcode() == Opcodes.ARETURN) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(call("skin", "(Lnet/minecraft/util/ResourceLocation;"
                        + "Lnet/minecraft/client/entity/AbstractClientPlayer;)Lnet/minecraft/util/ResourceLocation;"));
                method.instructions.insertBefore(instruction, hook);
                changed = true;
            }
        }
        return changed;
    }

    private boolean chunk(MethodNode method, int index, String name) {
        InsnList hook = new InsnList();
        hook.add(new VarInsnNode(Opcodes.ALOAD, index));
        hook.add(call(name, RENDER_CHUNK));
        method.instructions.insert(hook);
        return true;
    }

    private boolean camera(MethodNode method) {
        String rayTrace = "(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/RayTraceResult;";
        boolean changed = redirect(method, "rayTraceBlocks", "func_72933_a", rayTrace, "cameraRay",
                "(Lnet/minecraft/client/multiplayer/WorldClient;" + rayTrace.substring(1));
        int translations = 0;
        for (AbstractInsnNode instruction : method.instructions.toArray()) {
            if (instruction instanceof MethodInsnNode && matches((MethodInsnNode) instruction, "translate", "func_179109_b", "(FFF)V")
                    && translations++ == 2) {
                method.instructions.insertBefore(instruction, call("cameraDepth", "(F)F"));
                return true;
            }
        }
        return changed;
    }

    private boolean glint(MethodNode method) {
        boolean changed = false;
        for (AbstractInsnNode instruction : method.instructions.toArray()) {
            if (instruction instanceof MethodInsnNode && matches((MethodInsnNode) instruction, "renderModel",
                    "func_191965_a", "(Lnet/minecraft/client/renderer/block/model/IBakedModel;I)V")) {
                method.instructions.insertBefore(instruction, call("glint", "(I)I"));
                changed = true;
            }
        }
        return changed;
    }

    private boolean redirect(MethodNode method, String mcp, String srg, String descriptor, String target, String replacement) {
        boolean changed = false;
        for (AbstractInsnNode instruction : method.instructions.toArray()) {
            if (instruction instanceof MethodInsnNode && matches((MethodInsnNode) instruction, mcp, srg, descriptor)) {
                method.instructions.set(instruction, call(target, replacement));
                changed = true;
            }
        }
        return changed;
    }

    private void guardParticle(MethodNode method) {
        LabelNode vanilla = new LabelNode();
        InsnList hook = new InsnList();
        hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
        hook.add(call("hideParticle", "(Lnet/minecraft/client/particle/Particle;)Z"));
        hook.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
        hook.add(new InsnNode(Opcodes.RETURN));
        hook.add(vanilla);
        hook.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        method.instructions.insert(hook);
    }

    private static MethodInsnNode call(String name, String descriptor) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, name, descriptor, false);
    }

    private boolean named(MethodNode method, String mcp, String srg, String descriptor) {
        return (mcp.equals(method.name) || srg.equals(method.name)) && descriptor.equals(method.desc);
    }

    private boolean matches(MethodInsnNode method, String mcp, String srg, String descriptor) {
        return (mcp.equals(method.name) || srg.equals(method.name)) && descriptor.equals(method.desc);
    }
}
