package com.tacz.guns.compat.iris;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Synthetic class files only; these do not prove the target NeoForge/Iris ABI. */
class IrisWorldHookSignaturesTest {
    private static final String SHADER = "net/irisshaders/iris/pipeline/programs/ExtendedShader";
    private static final String PASS = "net/irisshaders/iris/pipeline/WorldRenderPass";
    private static final String PIPELINES = "net/irisshaders/iris/pipeline/IrisPipelines";
    private static final String MATRIX = "net/irisshaders/iris/pipeline/transform/WorldShaderTransformer";
    private static final String SAMPLERS = "net/irisshaders/iris/samplers/ProgramSamplers";
    private static final String MATRIX_DESC = "(Ljava/util/Map;Z)Ljava/util/Map;";
    private static final String PASS_DESC = "(Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;)Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;";
    private static final String LOOKUP_DESC = "(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;";
    private static final String ENUMERATE_DESC = "(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Ljava/util/function/BiConsumer;)V";

    @Test void acceptsMatchingConstructorPassAndStaticEnumerationAnchors() throws Exception {
        assertTrue(IrisWorldHookSignatures.matches(valid()::get));
    }

    @Test void acceptsSyntheticJava25ClassHeadersWithMatchingHooks() throws Exception {
        var files = valid();
        // 69 is the Java 25 class-file major version. These are still synthetic
        // method bodies, not a released Iris or NeoForge runtime class.
        files.values().forEach(bytes -> { bytes[6] = 0; bytes[7] = 69; });
        assertTrue(IrisWorldHookSignatures.matches(files::get));
    }

    @Test void missingOrChangedInvocationsDoNotActivateAnyOfTheHooks() throws Exception {
        var files = valid();
        files.put(SHADER + ".class", shader(true, false, false, false));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(SHADER + ".class", shader(false, true, false, false));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(SHADER + ".class", shader(true, true, false, false));
        files.put(PASS + ".class", pass(false, PASS_DESC));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
    }

    @Test void sourceAndSamplerHooksMustBelongToOneConstructorInOrder() throws Exception {
        var files = valid();
        files.put(SHADER + ".class", shader(true, true, true, false));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(SHADER + ".class", shader(true, true, false, true));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(SHADER + ".class", splitConstructors());
        assertFalse(IrisWorldHookSignatures.matches(files::get));
    }

    @Test void changedMethodDescriptorsOrNonstaticEnumerationFailClosed() throws Exception {
        var files = valid();
        files.put(PASS + ".class", pass(true, "()V"));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(PASS + ".class", pass(true, PASS_DESC));
        files.put(PIPELINES + ".class", pipelines(Opcodes.ACC_PRIVATE, ENUMERATE_DESC));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files.put(PIPELINES + ".class", pipelines(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "()V"));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
    }

    @Test void missingWrongClassOrUnreadableBytesCannotBeMistakenForCompatibility() throws Exception {
        var files = valid();
        files.remove(PASS + ".class");
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        files = valid();
        files.put(PASS + ".class", pipelines(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, ENUMERATE_DESC));
        assertFalse(IrisWorldHookSignatures.matches(files::get));
        assertThrows(IOException.class, () -> IrisWorldHookSignatures.matches(path -> { throw new IOException("fixture"); }));
    }

    private static Map<String, byte[]> valid() {
        var files = new HashMap<String, byte[]>();
        files.put(SHADER + ".class", shader(true, true, false, false));
        files.put(PASS + ".class", pass(true, PASS_DESC));
        files.put(PIPELINES + ".class", pipelines(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, ENUMERATE_DESC));
        return files;
    }

    private static ClassWriter writer(String name) {
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        return writer;
    }

    private static void patch(MethodVisitor method) {
        method.visitMethodInsn(Opcodes.INVOKESTATIC, MATRIX, "patchMatrices", MATRIX_DESC, false);
    }

    private static void finish(MethodVisitor method) {
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SAMPLERS, "finish", "()V", false);
    }

    private static byte[] shader(boolean patch, boolean finish, boolean reversed, boolean duplicate) {
        var writer = writer(SHADER);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        method.visitCode();
        if (reversed && finish) finish(method);
        if (patch) patch(method);
        if (!reversed && finish) finish(method);
        if (duplicate && patch) patch(method);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] splitConstructors() {
        var writer = writer(SHADER);
        var first = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        first.visitCode(); patch(first); first.visitInsn(Opcodes.RETURN); first.visitMaxs(0, 0); first.visitEnd();
        var second = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(I)V", null, null);
        second.visitCode(); finish(second); second.visitInsn(Opcodes.RETURN); second.visitMaxs(0, 0); second.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] pass(boolean lookup, String descriptor) {
        var writer = writer(PASS);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC, "overridePipeline", descriptor, null, null);
        method.visitCode();
        if (lookup) method.visitMethodInsn(Opcodes.INVOKESTATIC, PIPELINES, "getPipeline", LOOKUP_DESC, false);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] pipelines(int access, String descriptor) {
        var writer = writer(PIPELINES);
        var method = writer.visitMethod(access, "forEachMapping", descriptor, null, null);
        method.visitCode(); method.visitInsn(Opcodes.RETURN); method.visitMaxs(0, 0); method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
}
