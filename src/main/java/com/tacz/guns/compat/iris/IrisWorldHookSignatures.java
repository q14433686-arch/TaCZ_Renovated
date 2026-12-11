package com.tacz.guns.compat.iris;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;

/**
 * Conservative preflight for the three paired Iris world hooks. This reads class
 * files, never loads Iris classes, and cannot account for later transformations
 * by other mods or establish runtime ABI/GPU compatibility.
 */
public final class IrisWorldHookSignatures {
    private static final String SHADER = "net/irisshaders/iris/pipeline/programs/ExtendedShader";
    private static final String PASS = "net/irisshaders/iris/pipeline/WorldRenderPass";
    private static final String PIPELINES = "net/irisshaders/iris/pipeline/IrisPipelines";
    private static final String MATRIX = "net/irisshaders/iris/pipeline/transform/WorldShaderTransformer";
    private static final String SAMPLERS = "net/irisshaders/iris/samplers/ProgramSamplers";
    private static final String MATRIX_DESC = "(Ljava/util/Map;Z)Ljava/util/Map;";
    private static final String PASS_DESC = "(Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;)Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;";
    private static final String LOOKUP_DESC = "(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;";
    private static final String ENUMERATE_DESC = "(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Ljava/util/function/BiConsumer;)V";
    private static final int READER_FLAGS = ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;

    @FunctionalInterface
    public interface ClassBytes {
        byte[] read(String relativePath) throws IOException;
    }

    private IrisWorldHookSignatures() {}

    public static boolean matches(ClassBytes source) throws IOException {
        byte[] shader = source.read(SHADER + ".class");
        if (shader == null || !shaderHooks(shader)) return false;
        byte[] pass = source.read(PASS + ".class");
        if (pass == null || !phaseHook(pass)) return false;
        byte[] pipelines = source.read(PIPELINES + ".class");
        return pipelines != null && prewarmHook(pipelines);
    }

    private static boolean shaderHooks(byte[] bytes) {
        var reader = new ClassReader(bytes);
        if (!SHADER.equals(reader.getClassName())) return false;
        // A source patch without its matching registration can fall back to the
        // albedo sampler. Require exactly one of each, in the same constructor.
        int[] totals = new int[3]; // patch calls, finish calls, paired constructors
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if (!"<init>".equals(name)) return null;
                return new MethodVisitor(Opcodes.ASM9) {
                    int position;
                    int patchCount;
                    int finishCount;
                    int patchAt = -1;
                    int finishAt = -1;

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        position++;
                        if (opcode == Opcodes.INVOKESTATIC && MATRIX.equals(owner)
                                && "patchMatrices".equals(name) && MATRIX_DESC.equals(descriptor)) {
                            patchCount++;
                            patchAt = position;
                        }
                        if (opcode == Opcodes.INVOKEVIRTUAL && SAMPLERS.equals(owner)
                                && "finish".equals(name) && "()V".equals(descriptor)) {
                            finishCount++;
                            finishAt = position;
                        }
                    }

                    @Override
                    public void visitEnd() {
                        totals[0] += patchCount;
                        totals[1] += finishCount;
                        if (patchCount == 1 && finishCount == 1 && patchAt < finishAt) totals[2]++;
                    }
                };
            }
        }, READER_FLAGS);
        return totals[0] == 1 && totals[1] == 1 && totals[2] == 1;
    }

    private static boolean phaseHook(byte[] bytes) {
        var reader = new ClassReader(bytes);
        if (!PASS.equals(reader.getClassName())) return false;
        int[] calls = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if ((access & Opcodes.ACC_STATIC) != 0 || !"overridePipeline".equals(name) || !PASS_DESC.equals(descriptor)) return null;
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC && PIPELINES.equals(owner)
                                && "getPipeline".equals(name) && LOOKUP_DESC.equals(descriptor)) calls[0]++;
                    }
                };
            }
        }, READER_FLAGS);
        return calls[0] == 1;
    }

    private static boolean prewarmHook(byte[] bytes) {
        var reader = new ClassReader(bytes);
        if (!PIPELINES.equals(reader.getClassName())) return false;
        boolean[] found = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                int forbidden = Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE;
                if ((access & Opcodes.ACC_STATIC) != 0 && (access & forbidden) == 0
                        && "forEachMapping".equals(name) && ENUMERATE_DESC.equals(descriptor)) found[0] = true;
                return null;
            }
        }, READER_FLAGS);
        return found[0];
    }
}
