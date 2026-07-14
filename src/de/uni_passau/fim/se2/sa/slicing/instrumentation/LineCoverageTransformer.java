package de.uni_passau.fim.se2.sa.slicing.instrumentation;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;


public class LineCoverageTransformer implements ClassFileTransformer {
  // Generated via LLM (see LLM/prompt_9.txt)

  private final String instrumentationTarget;

  public LineCoverageTransformer(String pInstrumentationTarget) {
    instrumentationTarget = pInstrumentationTarget.replace('.', '/');
  }

  @Override
  public byte[] transform(
      ClassLoader pClassLoader,
      String pClassName,
      Class<?> pClassBeingRedefined,
      ProtectionDomain pProtectionDomain,
      byte[] pClassFileBuffer) {
    if (isIgnored(pClassName)) {
      return pClassFileBuffer;
    }

    // Use ASM to instrument the class bytecode.
    ClassReader classReader = new ClassReader(pClassFileBuffer);
    ClassWriter classWriter = new ClassWriter(classReader, ClassWriter.COMPUTE_FRAMES);
    InstrumentationAdapter adapter = new InstrumentationAdapter(Opcodes.ASM9, classWriter);
    classReader.accept(adapter, 0);
    return classWriter.toByteArray();
  }

  private boolean isIgnored(String pClassName) {
    return !pClassName.startsWith(instrumentationTarget) || pClassName.endsWith("Test");
  }
}

