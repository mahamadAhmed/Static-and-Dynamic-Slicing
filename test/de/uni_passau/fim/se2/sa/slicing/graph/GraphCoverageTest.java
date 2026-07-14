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

class GraphCoverageTest {
  // Generated via LLM (see LLM/prompt_11.txt)

    private boolean hasAnyEdges(ProgramGraph graph) {
        for (Node n : graph.getNodes()) {
            if (!graph.getSuccessors(n).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private int testMethod(String className, String methodName, int sliceLine) throws IOException, AnalyzerException {
        ClassReader reader = new ClassReader(className);
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals(methodName))
                .findFirst()
                .orElseThrow();

        // 1. PostDominatorTree
        PostDominatorTree pdt = new PostDominatorTree(classNode, methodNode);
        ProgramGraph pdtResult = pdt.computeResult();
        assertThat(pdtResult).isNotNull();
        assertThat(hasAnyEdges(pdtResult)).isTrue();

        // 2. ControlDependenceGraph
        ControlDependenceGraph cdg = new ControlDependenceGraph(classNode, methodNode);
        ProgramGraph cdgResult = cdg.computeResult();
        assertThat(cdgResult).isNotNull();
        if (className.contains("TestClass") || className.contains("NestedLoop")) {
            assertThat(hasAnyEdges(cdgResult)).isTrue();
        }

        // 3. DataDependenceGraph
        DataDependenceGraph ddg = new DataDependenceGraph(classNode, methodNode);
        ProgramGraph ddgResult = ddg.computeResult();
        assertThat(ddgResult).isNotNull();
        assertThat(hasAnyEdges(ddgResult)).isTrue();

        // 4. ProgramDependenceGraph
        ProgramDependenceGraph pdg = new ProgramDependenceGraph(classNode, methodNode);
        ProgramGraph pdgResult = pdg.computeResult();
        assertThat(pdgResult).isNotNull();
        assertThat(pdgResult.getNodes()).isNotEmpty();
        // Kill removed call to addNode
        assertThat(pdgResult.getNodes().size()).isEqualTo(cdgResult.getNodes().size());
        
        // Kill removed call to addEdge
        for (Node n : pdgResult.getNodes()) {
            java.util.Collection<Node> cdgSuccs = cdgResult.getSuccessors(n);
            java.util.Collection<Node> ddgSuccs = ddgResult.getSuccessors(n);
            java.util.Collection<Node> pdgSuccs = pdgResult.getSuccessors(n);
            assertThat(pdgSuccs.containsAll(cdgSuccs)).isTrue();
            assertThat(pdgSuccs.containsAll(ddgSuccs)).isTrue();
        }
        
        // Ensure second call returns cached result
        assertThat(pdg.computeResult()).isSameAs(pdgResult);

        // Find criterion node
        Node criterion = null;
        for (Node n : pdgResult.getNodes()) {
            if (n.getLineNumber() == sliceLine) {
                criterion = n;
                break;
            }
        }
        
        if (criterion != null) {
            Set<Node> slice = pdg.backwardSlice(criterion);
            assertThat(slice).isNotEmpty();
            
            // Kill mutation: if (pdg == null) pdg = computeResult() inside backwardSlice
            ProgramDependenceGraph freshPdg = new ProgramDependenceGraph(classNode, methodNode);
            Set<Node> freshSlice = freshPdg.backwardSlice(criterion);
            assertThat(freshSlice).isEqualTo(slice);
            
            // Edge cases for DataDependenceGraph and ControlDependenceGraph
            ControlDependenceGraph cdgWithGraph = new ControlDependenceGraph(pdtResult);
            assertThat(cdgWithGraph.getCFG()).isNotNull();
            
            // Test PDG initialized with existing graph (cdg and ddg will be null)
            ProgramDependenceGraph pdgFromGraph = new ProgramDependenceGraph(pdtResult);
            ProgramGraph pdgFromGraphResult = pdgFromGraph.computeResult();
            assertThat(pdgFromGraphResult).isSameAs(pdtResult);
            
            if (pdgFromGraphResult.getNodes().contains(criterion)) {
                assertThat(pdgFromGraph.backwardSlice(criterion)).isNotEmpty();
            }

            // Test exception in Graph constructor
            try {
                ClassNode badClassNode = new ClassNode();
                badClassNode.name = "BadClass";
                MethodNode badMethodNode = new MethodNode();
                badMethodNode.name = "badMethod";
                // CFGExtractor will throw AnalyzerException or similar because instructions are empty
                new ControlDependenceGraph(badClassNode, badMethodNode);
            } catch (Exception e) {
                // expected
            }
            
            return slice.size();
        }
        
        return 0;
    }

    @Test
    void testCalculator() throws Exception {
        int size = testMethod("de.uni_passau.fim.se2.sa.examples.Calculator", "evaluate", 8);
        assertThat(size).isGreaterThan(0); 
    }

    @Test
    void testTestClass() throws Exception {
        int size = testMethod("de.uni_passau.fim.se2.sa.examples.TestClass", "countFoos", 28);
        assertThat(size).isGreaterThan(0); 
    }

    @Test
    void testNestedLoop() throws Exception {
        int size = testMethod("de.uni_passau.fim.se2.sa.examples.NestedLoop", "nestedForLoops", 15);
        assertThat(size).isGreaterThan(0);
    }
    
    @Test
    void testGCDGraphStructure() throws Exception {
        ClassReader reader = new ClassReader("de.uni_passau.fim.se2.sa.examples.GCD");
        ClassNode classNode = new ClassNode();
        reader.accept(classNode, 0);

        MethodNode methodNode = classNode.methods.stream()
                .filter(m -> m.name.equals("gcd"))
                .findFirst()
                .orElseThrow();

        ControlDependenceGraph cdg = new ControlDependenceGraph(classNode, methodNode);
        ProgramGraph cdgGraph = cdg.computeResult();
        
        DataDependenceGraph ddg = new DataDependenceGraph(classNode, methodNode);
        ProgramGraph ddgGraph = ddg.computeResult();

        int cdgEdges = 0;
        for (Node n : cdgGraph.getNodes()) {
            cdgEdges += cdgGraph.getSuccessors(n).size();
        }
        assertThat(cdgEdges).isGreaterThan(0);
        
        int ddgEdges = 0;
        for (Node n : ddgGraph.getNodes()) {
            ddgEdges += ddgGraph.getSuccessors(n).size();
        }
        assertThat(ddgEdges).isGreaterThan(0);
        
        assertThat(cdgEdges).isLessThan(cdgGraph.getNodes().size() * cdgGraph.getNodes().size());
        assertThat(ddgEdges).isLessThan(ddgGraph.getNodes().size() * ddgGraph.getNodes().size());
    }
}
