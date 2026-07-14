package de.uni_passau.fim.se2.sa.slicing.graph;

import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Provides an analysis computing a post-dominator tree for a CFG. */
public class PostDominatorTree extends Graph {
  // Generated via LLM (see LLM/prompt_2.txt)

  PostDominatorTree(ClassNode pClassNode, MethodNode pMethodNode) {
    super(pClassNode, pMethodNode);
  }

  PostDominatorTree(ProgramGraph pCFG) {
    super(pCFG);
  }

  /**
   * Computes the post-dominator tree of the method.
   *
   * <p>The implementation uses the {@link #cfg} graph as the starting point.
   *
   * @return The post-dominator tree of the control-flow graph
   */
  
  @Override
  public ProgramGraph computeResult() {
    // 1. Reverse the CFG: exit becomes entry in reversed graph.
    ProgramGraph reversedCFG = reverseGraph(cfg);

    // 2. Identify the entry node in the reversed CFG (= exit node in original CFG).
    Node entry = reversedCFG.getEntry().orElseThrow();
    Collection<Node> allNodes = reversedCFG.getNodes();

    // 3. Initialize dominator sets.
    // Dom(entry) = {entry}, Dom(n) = all nodes for all other nodes.
    Map<Node, Set<Node>> dom = new LinkedHashMap<>();
    Set<Node> allNodeSet = new LinkedHashSet<>(allNodes);
    for (Node n : allNodes) {
      if (n.equals(entry)) {
        Set<Node> entrySet = new LinkedHashSet<>();
        entrySet.add(n);
        dom.put(n, entrySet);
      } else {
        dom.put(n, new LinkedHashSet<>(allNodeSet));
      }
    }

    // 4. Iterate until fixed-point.
    boolean changed = true;
    while (changed) {
      changed = false;
      for (Node n : allNodes) {
        if (n.equals(entry)) {
          continue;
        }

        // Dom(n) = {n} union (intersection of Dom(p) for all predecessors p)
        Collection<Node> predecessors = reversedCFG.getPredecessors(n);
        Set<Node> newDom = null;
        for (Node pred : predecessors) {
          if (newDom == null) {
            newDom = new LinkedHashSet<>(dom.get(pred));
          } else {
            newDom.retainAll(dom.get(pred));
          }
        }
        if (newDom == null) {
          newDom = new LinkedHashSet<>();
        }
        newDom.add(n);

        if (!newDom.equals(dom.get(n))) {
          dom.put(n, newDom);
          changed = true;
        }
      }
    }

    // 5. Extract immediate dominators and build the tree.
    ProgramGraph pdt = new ProgramGraph();
    for (Node n : allNodes) {
      pdt.addNode(n);
    }
    for (Node n : allNodes) {
      if (n.equals(entry)) {
        continue;
      }
      Node idom = findImmediateDominator(n, dom);
      if (idom != null) {
        pdt.addEdge(idom, n);
      }
    }
    return pdt;
  }

  /**
   * Finds the immediate dominator of a node.
   *
   * <p>The immediate dominator of n is the unique node m in Dom(n) \ {n} such that every other
   * node in Dom(n) \ {n} also dominates m.
   */
  private Node findImmediateDominator(Node n, Map<Node, Set<Node>> dom) {
    Set<Node> dominators = new LinkedHashSet<>(dom.get(n));
    dominators.remove(n); // Remove n itself.

    // The idom is the dominator that is dominated by all other dominators of n.
    // In other words, idom is the "closest" dominator to n.
    for (Node candidate : dominators) {
      boolean isIdom = true;
      for (Node other : dominators) {
        if (!other.equals(candidate) && !dom.get(candidate).contains(other)) {
          // 'other' does not dominate 'candidate', so candidate might not be the closest
          isIdom = false;
          break;
        }
      }
      if (isIdom) {
        return candidate;
      }
    }
    return null;
  }
}
