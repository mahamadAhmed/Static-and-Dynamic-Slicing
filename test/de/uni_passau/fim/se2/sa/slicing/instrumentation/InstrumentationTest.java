package de.uni_passau.fim.se2.sa.slicing.instrumentation;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class InstrumentationTest {
  // Generated via LLM (see LLM/prompt_11.txt)

    @Test
    void testTransformerIgnoresTestClasses() throws Exception {
        LineCoverageTransformer transformer = new LineCoverageTransformer("de.uni_passau.fim.se2.sa.examples");
        byte[] input = new byte[]{1, 2, 3}; // dummy
        
        // Should ignore test class
        byte[] output = transformer.transform(null, "de/uni_passau/fim/se2/sa/examples/TestClassTest", null, null, input);
        assertThat(output).isSameAs(input);
        
        // Should ignore non-target class
        byte[] output2 = transformer.transform(null, "java/lang/String", null, null, input);
        assertThat(output2).isSameAs(input);
    }

    @Test
    void testTransformerModifiesTargetClass() throws Exception {
        LineCoverageTransformer transformer = new LineCoverageTransformer("de.uni_passau.fim.se2.sa.examples");
        
        try (InputStream in = getClass().getResourceAsStream("/de/uni_passau/fim/se2/sa/examples/SimpleInteger.class")) {
            ClassReader cr = new ClassReader("de.uni_passau.fim.se2.sa.examples.SimpleInteger");
            ClassWriter cw = new ClassWriter(0);
            cr.accept(cw, 0);
            byte[] classBytes = cw.toByteArray();
            
            byte[] transformed = transformer.transform(null, "de/uni_passau/fim/se2/sa/examples/SimpleInteger", null, null, classBytes);
            assertThat(transformed).isNotNull();
            
            // Verify that trackLineVisit was actually injected and original line numbers are retained
            ClassReader transformedReader = new ClassReader(transformed);
            final int[] invokeCount = {0};
            final int[] visitLineNumberCount = {0};
            final int[] ldcCount = {0};
            transformedReader.accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName, String descriptor, boolean isInterface) {
                            if (opcode == Opcodes.INVOKESTATIC && "trackLineVisit".equals(methodName)) {
                                invokeCount[0]++;
                            }
                        }
                        
                        @Override
                        public void visitLineNumber(int line, org.objectweb.asm.Label start) {
                            visitLineNumberCount[0]++;
                        }
                        
                        @Override
                        public void visitLdcInsn(Object value) {
                            if (value instanceof Integer) {
                                ldcCount[0]++;
                            }
                        }
                    };
                }
            }, 0);
            
            assertThat(invokeCount[0]).isGreaterThan(0);
            assertThat(visitLineNumberCount[0]).isGreaterThan(0);
            assertThat(ldcCount[0]).isGreaterThan(0);
        }
    }
}
