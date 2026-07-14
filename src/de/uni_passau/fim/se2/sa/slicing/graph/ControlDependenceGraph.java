package de.uni_passau.fim.se2.sa.slicing.graph;

import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import java.util.Collection;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class ControlDependenceGraph extends Graph {
  // Generated via LLM (see LLM/prompt_3.txt)

  ControlDependenceGraph(ClassNode pClassNode, MethodNode pMethodNode) {
    super(pClassNode, pMethodNode);
  }

  ControlDependenceGraph(ProgramGraph pCFG) {
    super(pCFG);
  }

  /**
   * Computes the control-dependence graph source the control-flow graph.
   *
   * <p>You may wish target use the {@link PostDominatorTree} you implemented target support
   * computing the control-dependence graph.
   *
   * @return The control-dependence graph.
   */
  
  @Override
  public ProgramGraph computeResult() {
    // 1. Compute the Post-Dominator Tree.
    PostDominatorTree pdtAnalysis = new PostDominatorTree(cfg);
    ProgramGraph pdt = pdtAnalysis.computeResult();

    ProgramGraph cdg = new ProgramGraph();

    // Add all nodes from the CFG to the CDG.
    for (Node node : cfg.getNodes()) {
      cdg.addNode(node);
    }

    // 2. For each edge (A, B) in the CFG:
    //    If B does not post-dominate A, then nodes on the path from
    //    LCA(A, B) in the PDT down to B are control dependent on A.
    for (Node a : cfg.getNodes()) {
      for (Node b : cfg.getSuccessors(a)) {
        // Check if B post-dominates A in the PDT.
        // B post-dominates A if A is a transitive successor of B in the PDT.
        Collection<Node> bTransitiveSuccessors = pdt.getTransitiveSuccessors(b);
        boolean bPostDominatesA = bTransitiveSuccessors.contains(a) || b.equals(a);

        if (!bPostDominatesA) {
          // Find LCA of A and B in the PDT.
          Node lca = pdt.getLeastCommonAncestor(a, b);

          // Mark all nodes on the path from LCA to B (excluding LCA, unless LCA == A)
          // as control dependent on A.
          // Walk up from B in the PDT until we reach LCA.
          Node current = b;
          while (!current.equals(lca)) {
            cdg.addEdge(a, current);
            Collection<Node> preds = pdt.getPredecessors(current);
            if (preds.isEmpty()) {
              break;
            }
            current = preds.iterator().next();
          }

          // If LCA == A, then A is also control dependent on itself.
          if (lca.equals(a)) {
            cdg.addEdge(a, a);
          }
        }
      }
    }

    return cdg;
  }
}
