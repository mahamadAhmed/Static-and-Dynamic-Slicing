package de.uni_passau.fim.se2.sa.slicing.instrumentation;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;


class InstrumentationAdapter extends ClassVisitor {
  // Generated via LLM (see LLM/prompt_8.txt)

  InstrumentationAdapter(int pAPI, ClassWriter pClassWriter) {
    super(pAPI, pClassWriter);
  }

  @Override
  public MethodVisitor visitMethod(
      int pAccess, String pName, String pDescriptor, String pSignature, String[] pExceptions) {
    MethodVisitor mv = super.visitMethod(pAccess, pName, pDescriptor, pSignature, pExceptions);
    return new MethodVisitor(api, mv) {
      @Override
      public void visitLineNumber(int pLine, Label pStart) {
        // First, pass through the original line number visit.
        super.visitLineNumber(pLine, pStart);

        // Then inject: CoverageTracker.trackLineVisit(pLine);
        // Push the line number onto the stack.
        mv.visitLdcInsn(pLine);
        // Invoke the static method CoverageTracker.trackLineVisit(int).
        mv.visitMethodInsn(
            Opcodes.INVOKESTATIC,
            "de/uni_passau/fim/se2/sa/slicing/coverage/CoverageTracker",
            "trackLineVisit",
            "(I)V",
            false);
      }
    };
  }
}

