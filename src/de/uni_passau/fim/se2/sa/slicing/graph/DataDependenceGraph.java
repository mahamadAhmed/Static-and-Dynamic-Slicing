package de.uni_passau.fim.se2.sa.slicing.graph;

import br.usp.each.saeg.asm.defuse.Variable;
import com.google.errorprone.annotations.Var;
import de.uni_passau.fim.se2.sa.slicing.cfg.Node;
import de.uni_passau.fim.se2.sa.slicing.cfg.ProgramGraph;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

public class DataDependenceGraph extends Graph {
  // Generated via LLM (see LLM/prompt_5.txt)

  DataDependenceGraph(ClassNode pClassNode, MethodNode pMethodNode) {
    super(pClassNode, pMethodNode);
  }

  /**
   * Computes the data-dependence graph from the control-flow graph.
   *
   * <p>This requires the computation of the reaching-definition algorithm. We recommend using the
   * provided {@link DataFlowAnalysis} implementation.
   *
   * <p>Remember that the CFG stores for each node the instruction at that node. With that, calling
   * {@link DataFlowAnalysis#definedBy(String, MethodNode, AbstractInsnNode)} provides a collection
   * of {@link Variable}s that are defined by this particular instruction; calling {@link
   * DataFlowAnalysis#usedBy(String, MethodNode, AbstractInsnNode)} provides a collection of {@link
   * Variable}s that are used by this particular instruction, respectively. From this information
   * you can compute for each node n in the CFG the GEN[n] and KILL[n] sets. Afterwards, it is
   * possible to compute the IN[n] and OUT[n] sets using the reaching-definitions algorithm.
   *
   * <p>Finally, you can compute all def-use pairs and construct the data-dependence graph from
   * these pairs.
   *
   * @return The data-dependence graph for a control-flow graph
   */
  
  @Override
  public ProgramGraph computeResult() {
    ProgramGraph ddg = new ProgramGraph();

    // Add all nodes from the CFG.
    for (Node node : cfg.getNodes()) {
      ddg.addNode(node);
    }

    try {
      // A Definition is a (node, variable) pair.
      // 1. Compute GEN and KILL sets for each node.
      Map<Node, Set<Definition>> gen = new LinkedHashMap<>();
      Map<Node, Set<Definition>> kill = new LinkedHashMap<>();

      // Collect all definitions in the program.
      Set<Definition> allDefinitions = new LinkedHashSet<>();
      Map<Node, Collection<Variable>> definedVarsMap = new LinkedHashMap<>();

      for (Node node : cfg.getNodes()) {
        AbstractInsnNode instruction = node.getInstruction();
        if (instruction == null) {
          gen.put(node, new LinkedHashSet<>());
          kill.put(node, new LinkedHashSet<>());
          definedVarsMap.put(node, new LinkedHashSet<>());
          continue;
        }

        Collection<Variable> defined =
            DataFlowAnalysis.definedBy(classNode.name, methodNode, instruction);
        definedVarsMap.put(node, defined);

        Set<Definition> genSet = new LinkedHashSet<>();
        for (Variable v : defined) {
          Definition def = new Definition(node, v);
          genSet.add(def);
          allDefinitions.add(def);
        }
        gen.put(node, genSet);
        kill.put(node, new LinkedHashSet<>()); // Will be filled next.
      }

      // Compute KILL sets: for each node n defining variable v,
      // KILL[n] = all other definitions of v in the program.
      for (Node node : cfg.getNodes()) {
        Set<Definition> killSet = new LinkedHashSet<>();
        for (Variable v : definedVarsMap.get(node)) {
          for (Definition def : allDefinitions) {
            if (def.variable().toString().equals(v.toString()) && !def.node().equals(node)) {
              killSet.add(def);
            }
          }
        }
        kill.put(node, killSet);
      }

      // 2. Apply reaching definitions (forward, may analysis).
      // IN[n] = union OUT[p] for all predecessors p
      // OUT[n] = GEN[n] union (IN[n] - KILL[n])
      Map<Node, Set<Definition>> in = new LinkedHashMap<>();
      Map<Node, Set<Definition>> out = new LinkedHashMap<>();

      for (Node node : cfg.getNodes()) {
        in.put(node, new LinkedHashSet<>());
        out.put(node, new LinkedHashSet<>());
      }

      @Var boolean changed = true;
      while (changed) {
        changed = false;
        for (Node node : cfg.getNodes()) {
          // IN[n] = union OUT[p] for all predecessors p
          Set<Definition> newIn = new LinkedHashSet<>();
          for (Node pred : cfg.getPredecessors(node)) {
            newIn.addAll(out.get(pred));
          }
          in.put(node, newIn);

          // OUT[n] = GEN[n] union (IN[n] - KILL[n])
          Set<Definition> newOut = new LinkedHashSet<>(newIn);
          newOut.removeAll(kill.get(node));
          newOut.addAll(gen.get(node));

          if (!newOut.equals(out.get(node))) {
            out.put(node, newOut);
            changed = true;
          }
        }
      }

      // 3. Build the DDG from def-use pairs.
      for (Node node : cfg.getNodes()) {
        AbstractInsnNode instruction = node.getInstruction();
        if (instruction == null) {
          continue;
        }

        Collection<Variable> usedVars =
            DataFlowAnalysis.usedBy(classNode.name, methodNode, instruction);

        for (Variable usedVar : usedVars) {
          for (Definition reaching : in.get(node)) {
            if (reaching.variable().toString().equals(usedVar.toString())) {
              ddg.addEdge(reaching.node(), node);
            }
          }
        }
      }
    } catch (AnalyzerException e) {
      throw new RuntimeException("Error during data-dependence graph computation", e);
    }

    return ddg;
  }

  /** A definition is a (node, variable) pair representing a variable defined at a node. */
  private record Definition(Node node, Variable variable) {

    @Override
    public boolean equals(Object pOther) {
      if (this == pOther) {
        return true;
      }
      if (pOther == null || getClass() != pOther.getClass()) {
        return false;
      }
      Definition other = (Definition) pOther;
      return Objects.equals(node, other.node)
          && Objects.equals(variable.toString(), other.variable.toString());
    }

    @Override
    public int hashCode() {
      return Objects.hash(node, variable.toString());
    }
  }
}

