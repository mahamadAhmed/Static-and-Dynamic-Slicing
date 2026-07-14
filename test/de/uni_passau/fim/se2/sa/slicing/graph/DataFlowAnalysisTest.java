package de.uni_passau.fim.se2.sa.slicing.graph;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.Opcodes;
import br.usp.each.saeg.asm.defuse.Variable;

class DataFlowAnalysisTest {
  // Generated via LLM (see LLM/prompt_11.txt)

    @Test
    void testMissingInstruction() throws Exception {
        ClassReader reader = new ClassReader("de.uni_passau.fim.se2.sa.examples.SimpleInteger");
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals("foo"))
                .findFirst()
                .orElseThrow();

        // Create a fake instruction that is not in the method's instruction list
        AbstractInsnNode fakeInsn = new InsnNode(Opcodes.NOP);
        
        Collection<Variable> used = DataFlowAnalysis.usedBy(classNode.name, methodNode, fakeInsn);
        Collection<Variable> defined = DataFlowAnalysis.definedBy(classNode.name, methodNode, fakeInsn);
        
        assertThat(used).isEmpty();
        assertThat(defined).isEmpty();
    }
    
    @Test
    void testValidInstruction() throws Exception {
        ClassReader reader = new ClassReader("de.uni_passau.fim.se2.sa.examples.SimpleInteger");
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals("foo"))
                .findFirst()
                .orElseThrow();
                
        // Test first instruction (insnIndex == 0) to kill boundary condition (insnIndex <= 0)
        AbstractInsnNode first = methodNode.instructions.get(0);
        assertThat(DataFlowAnalysis.usedBy(classNode.name, methodNode, first)).isNotNull();
        assertThat(DataFlowAnalysis.definedBy(classNode.name, methodNode, first)).isNotNull();
        
        // Test last instruction (insnIndex == length - 1) to kill boundary condition (insnIndex >= frames.length)
        AbstractInsnNode last = methodNode.instructions.get(methodNode.instructions.size() - 1);
        assertThat(DataFlowAnalysis.usedBy(classNode.name, methodNode, last)).isNotNull();
        assertThat(DataFlowAnalysis.definedBy(classNode.name, methodNode, last)).isNotNull();
    }
}
