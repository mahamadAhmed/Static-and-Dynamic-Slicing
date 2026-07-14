package de.uni_passau.fim.se2.sa.slicing.graph;

import static org.assertj.core.api.Assertions.assertThat;

import de.uni_passau.fim.se2.sa.slicing.cfg.CFGExtractor;
import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

class GraphTest {

    @Test
    void testGraphs() throws IOException, AnalyzerException {
        // Load class
        ClassReader reader = new ClassReader("de.uni_passau.fim.se2.sa.examples.SimpleInteger");
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals("foo"))
                .findFirst()
                .orElseThrow();

        // 1. PostDominatorTree
        PostDominatorTree pdt = new PostDominatorTree(classNode, methodNode);
        ProgramGraph pdtResult = pdt.computeResult();
        assertThat(pdtResult).isNotNull();

        // 2. ControlDependenceGraph
        ControlDependenceGraph cdg = new ControlDependenceGraph(classNode, methodNode);
        ProgramGraph cdgResult = cdg.computeResult();
        assertThat(cdgResult).isNotNull();

        // 3. DataDependenceGraph
        DataDependenceGraph ddg = new DataDependenceGraph(classNode, methodNode);
        ProgramGraph ddgResult = ddg.computeResult();
        assertThat(ddgResult).isNotNull();

        // 4. ProgramDependenceGraph
        ProgramDependenceGraph pdg = new ProgramDependenceGraph(classNode, methodNode);
        ProgramGraph pdgResult = pdg.computeResult();
        assertThat(pdgResult).isNotNull();
        assertThat(pdgResult.getNodes()).isNotEmpty();

        // Find criterion node (e.g. line 10)
        Node criterion = null;
        for (Node n : pdgResult.getNodes()) {
            if (n.getLineNumber() == 10) {
                criterion = n;
                break;
            }
        }
        assertThat(criterion).isNotNull();

        // Test backward slice
        Set<Node> slice = pdg.backwardSlice(criterion);
        assertThat(slice).isNotEmpty();
    }
}
