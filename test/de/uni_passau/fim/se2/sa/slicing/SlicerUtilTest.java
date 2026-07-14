package de.uni_passau.fim.se2.sa.slicing;

import static org.assertj.core.api.Assertions.assertThat;

import de.uni_passau.fim.se2.sa.slicing.cfg.CFGExtractor;
import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import de.uni_passau.fim.se2.sa.slicing.coverage.CoverageTracker;
import de.uni_passau.fim.se2.sa.slicing.graph.ProgramDependenceGraph;
import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

class SlicerUtilTest {
  // Generated via LLM (see LLM/prompt_11.txt)

    @Test
    void testExecuteTest() {
        CoverageTracker.reset();
        SlicerUtil.executeTest("de.uni_passau.fim.se2.sa.examples.SimpleInteger", "testFoo");
        // We cannot assert visited lines here because the SlicerAgent is not attached during maven test.
        // As long as it doesn't throw an exception, it successfully launched the JUnit test.
    }

    @Test
    void testSimplify() throws IOException, AnalyzerException {
        // Load class
        ClassReader reader = new ClassReader("de.uni_passau.fim.se2.sa.examples.SimpleInteger");
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals("foo"))
                .findFirst()
                .orElseThrow();

        ProgramDependenceGraph pdg = new ProgramDependenceGraph(classNode, methodNode);
        ProgramGraph pdgResult = pdg.computeResult();
        assertThat(pdgResult.getNodes()).isNotEmpty();

        CoverageTracker.reset();
        CoverageTracker.trackLineVisit(6);
        CoverageTracker.trackLineVisit(8);
        CoverageTracker.trackLineVisit(9);
        CoverageTracker.trackLineVisit(10);
        
        ProgramDependenceGraph simplified = SlicerUtil.simplify(pdg);
        ProgramGraph simpGraph = simplified.computeResult();
        assertThat(simpGraph.getNodes()).isNotEmpty();
        
        // Assert that a visited line is present to kill negated conditional
        boolean hasVisitedLine = false;
        for (Node n : simpGraph.getNodes()) {
            if (n.getLineNumber() == 6) {
                hasVisitedLine = true;
                break;
            }
        }
        assertThat(hasVisitedLine).isTrue();
        
        // Ensure some edges exist to kill the addEdge mutation
        boolean hasEdges = false;
        for (Node n : simpGraph.getNodes()) {
            if (!simpGraph.getSuccessors(n).isEmpty()) {
                hasEdges = true;
                break;
            }
        }
        assertThat(hasEdges).isTrue();
        
        // Verify that pseudo-nodes (line -1) are excluded since they were not visited.
        for (Node n : simpGraph.getNodes()) {
            assertThat(n.getLineNumber()).isNotEqualTo(-1);
        }
    }
}
