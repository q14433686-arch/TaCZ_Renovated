package me.xjqsh.lrtactical.enchantment;

import net.neoforged.neoforge.common.CommonHooks;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fail closed if the resolved NeoForge helper does more than construct and post
 * the event. Reading the class resource does not detect runtime transformations.
 */
class CriticalDispatchHookShapeTest {
    private static final String HOOK_DESCRIPTOR = "(Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/entity/Entity;ZF)Lnet/neoforged/neoforge/event/entity/player/CriticalHitEvent;";
    private static final String EVENT = "net/neoforged/neoforge/event/entity/player/CriticalHitEvent";
    private static final String EVENT_BUS = "net/neoforged/bus/api/IEventBus";

    @Test void pinnedHookOnlyConstructsAndPostsTheOriginalEvent() throws IOException {
        var seen = new ArrayList<String>();
        int[] methodCount = {0};
        try (var input = CommonHooks.class.getResourceAsStream("CommonHooks.class")) {
            assertNotNull(input, "resolved NeoForge CommonHooks class resource is missing");
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                           String signature, String[] exceptions) {
                    if (!name.equals("fireCriticalHit") || !descriptor.equals(HOOK_DESCRIPTOR)) return null;
                    methodCount[0]++;
                    assertEquals(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                            access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC));
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override public void visitInsn(int opcode) { seen.add("insn " + opcode); }
                        @Override public void visitVarInsn(int opcode, int var) { seen.add("var " + opcode + " " + var); }
                        @Override public void visitTypeInsn(int opcode, String type) { seen.add("type " + opcode + " " + type); }
                        @Override public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                            seen.add("field " + opcode + " " + owner + "." + field + " " + desc);
                        }
                        @Override public void visitMethodInsn(int opcode, String owner, String method, String desc,
                                                              boolean isInterface) {
                            seen.add("call " + opcode + " " + owner + "." + method + " " + desc + " " + isInterface);
                        }
                        @Override public void visitIntInsn(int opcode, int operand) { seen.add("unexpected int instruction"); }
                        @Override public void visitJumpInsn(int opcode, Label label) { seen.add("unexpected jump"); }
                        @Override public void visitLdcInsn(Object value) { seen.add("unexpected constant"); }
                        @Override public void visitIincInsn(int var, int increment) { seen.add("unexpected increment"); }
                        @Override public void visitInvokeDynamicInsn(String name, String desc, Handle bsm, Object... args) {
                            seen.add("unexpected invokedynamic");
                        }
                        @Override public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
                            seen.add("unexpected tableswitch");
                        }
                        @Override public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
                            seen.add("unexpected lookupswitch");
                        }
                        @Override public void visitMultiANewArrayInsn(String desc, int dims) {
                            seen.add("unexpected multianewarray");
                        }
                        @Override public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {
                            seen.add("unexpected exception handler");
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        assertEquals(1, methodCount[0], "missing or ambiguous resolved NeoForge hook");
        assertEquals(List.of(
                "field " + Opcodes.GETSTATIC + " net/neoforged/neoforge/common/NeoForge.EVENT_BUS L" + EVENT_BUS + ";",
                "type " + Opcodes.NEW + " " + EVENT,
                "insn " + Opcodes.DUP,
                "var " + Opcodes.ALOAD + " 0",
                "var " + Opcodes.ALOAD + " 1",
                "var " + Opcodes.FLOAD + " 3",
                "var " + Opcodes.ILOAD + " 2",
                "call " + Opcodes.INVOKESPECIAL + " " + EVENT + ".<init> "
                        + "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;FZ)V false",
                "call " + Opcodes.INVOKEINTERFACE + " " + EVENT_BUS + ".post "
                        + "(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event; true",
                "type " + Opcodes.CHECKCAST + " " + EVENT,
                "insn " + Opcodes.ARETURN
        ), seen, "NeoForge changed its helper; review the marked LR event dispatch before upgrading");
    }
}
