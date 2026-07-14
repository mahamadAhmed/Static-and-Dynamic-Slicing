package de.uni_passau.fim.se2.sa.slicing;

import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import de.uni_passau.fim.se2.sa.slicing.coverage.CoverageTracker;
import de.uni_passau.fim.se2.sa.slicing.graph.ProgramDependenceGraph;
import java.util.Set;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;


public class SlicerUtil {
  // Generated via LLM (see LLM/prompt_10.txt)

    /**
     * Executes the provided test case on the given class via the JUnit test framework.
     *
     * @param className The name of the class to be tested.
     * @param testCase  The name of the test case to be executed.
     */
    public static void executeTest(String className, String testCase) {
        // The test class is named <className>Test.
        String testClassName = className + "Test";

        var selector = DiscoverySelectors.selectMethod(testClassName, testCase);

        var request = LauncherDiscoveryRequestBuilder.request()
            .selectors(selector)
            .build();

        var launcher = LauncherFactory.create();
        launcher.execute(request);
    }

    /**
     * Simplifies the given program dependence graph by removing all nodes and corresponding edges
     * that were not covered by the executed test.
     *
     * @param pPDG The program dependence graph to simplify.
     * @return The simplified program dependence graph.
     */
    public static ProgramDependenceGraph simplify(final ProgramDependenceGraph pPDG) {
        Set<Integer> visitedLines = CoverageTracker.getVisitedLines();
        ProgramGraph originalPdg = pPDG.computeResult();

        // Build a new PDG with only nodes whose lines were visited.
        ProgramGraph simplified = new ProgramGraph();

        // 1. Add only nodes whose line numbers were actually visited during execution.
        for (Node node : originalPdg.getNodes()) {
            int line = node.getLineNumber();
            if (visitedLines.contains(line)) {
                simplified.addNode(node);
            }
        }

        // 2. Add edges only between nodes that are still in the simplified graph.
        for (Node node : simplified.getNodes()) {
            for (Node successor : originalPdg.getSuccessors(node)) {
                if (simplified.getNodes().contains(successor)) {
                    simplified.addEdge(node, successor);
                }
            }
        }

        return new ProgramDependenceGraph(simplified);
    }
}

