package de.uni_passau.fim.se2.sa.slicing.graph;

import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Queue;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Provides an analysis that calculates the program-dependence graph. */

public class ProgramDependenceGraph extends Graph implements Sliceable<Node> {
  // Generated via LLM (see LLM/prompt_6.txt)

  private ProgramGraph pdg;
  private final ProgramGraph cdg;
  private final ProgramGraph ddg;

  public ProgramDependenceGraph(ClassNode pClassNode, MethodNode pMethodNode) {
    super(pClassNode, pMethodNode);
    pdg = null;

    if (cfg != null) {
      cdg = new ControlDependenceGraph(pClassNode, pMethodNode).computeResult();
      ddg = new DataDependenceGraph(pClassNode, pMethodNode).computeResult();
    } else {
      cdg = null;
      ddg = null;
    }
  }

  public ProgramDependenceGraph(ProgramGraph pProgramGraph) {
    super(null);
    pdg = pProgramGraph;
    cdg = null;
    ddg = null;
  }

  /**
   * Computes the program-dependence graph from a control-flow graph.
   *
   * <p>You may wish to use the {@link ControlDependenceGraph} and {@link DataDependenceGraph} you
   * have already implemented to support computing the program-dependence graph.
   *
   * @return A program-dependence graph.
   */
  @Override
  public ProgramGraph computeResult() {
    if (pdg != null) {
      return pdg;
    }

    ProgramGraph result = new ProgramGraph();

    // Add all nodes from the CDG.
    if (cdg != null) {
      for (Node node : cdg.getNodes()) {
        result.addNode(node);
      }
      // Add all edges from the CDG.
      for (Node node : cdg.getNodes()) {
        for (Node successor : cdg.getSuccessors(node)) {
          result.addEdge(node, successor);
        }
      }
    }

    // Add all nodes and edges from the DDG.
    if (ddg != null) {
      for (Node node : ddg.getNodes()) {
        result.addNode(node);
      }
      for (Node node : ddg.getNodes()) {
        for (Node successor : ddg.getSuccessors(node)) {
          result.addEdge(node, successor);
        }
      }
    }

    pdg = result;
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public Set<Node> backwardSlice(Node pCriterion) {
    if (pdg == null) {
      pdg = computeResult();
    }

    // BFS backwards from the criterion node.
    Set<Node> slice = new LinkedHashSet<>();
    Queue<Node> worklist = new ArrayDeque<>();
    worklist.add(pCriterion);
    slice.add(pCriterion);

    while (!worklist.isEmpty()) {
      Node current = worklist.poll();
      // Traverse predecessors (backwards) in the PDG.
      for (Node predecessor : pdg.getPredecessors(current)) {
        if (!slice.contains(predecessor)) {
          slice.add(predecessor);
          worklist.add(predecessor);
        }
      }
    }

    return slice;
  }
}

