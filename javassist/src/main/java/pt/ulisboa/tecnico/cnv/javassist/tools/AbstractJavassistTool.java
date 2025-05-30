package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtBehavior;
import javassist.CtClass;
import javassist.bytecode.*;
import javassist.bytecode.analysis.ControlFlow;
import javassist.bytecode.analysis.ControlFlow.Block;

public abstract class AbstractJavassistTool implements ClassFileTransformer {
    static private final List<Integer> storageOpcodes = Arrays.asList(50, 83, 25, 42, 43, 44, 45, 58, 75, 76, 77, 78, 51, 84, 52, 85, 49, 82, 24, 38, 39, 40, 41, 57, 71, 72, 73, 74, 48, 81, 23, 34, 35, 36, 37, 56, 67, 68, 69, 70, 180, 46, 79, 21, 26, 27, 28, 29, 54, 59, 60, 61, 62, 47, 80, 22, 30, 31, 32, 33, 55, 63, 64, 65, 66, 181, 53, 86);

    static class BasicBlock {

        /**
         * Method that contains the basic block.
         */
        final CtBehavior behavior;

        /**
         * Bytecode index corresponding to the start of the basic block.
         */
        final int position;

        /**
         * Closest source code line to the beginning of the basic block.
         */
        final int line;

        /**
         * Length of the basic block.
         */
        final int length;

        /**
         * Bytecode index of incoming basic blocks.
         */
        final int[] entrances;

        /**
         * Number of store/load instructions
         */
        final int memInsts;

        BasicBlock(CtBehavior behavior, int position, int line, int length, int[] entrances, int memInsts) {
            this.behavior = behavior;
            this.length = length;
            this.line = line;
            this.position = position;
            this.entrances = entrances;
            this.memInsts = memInsts;
        }

        public CtBehavior getBehavior() {
            return behavior;
        }

        public int getPosition() {
            return position;
        }

        public int getLine() {
            return line;
        }

        public int getLength() {
            return length;
        }

        public int getMemInsts() {
            return memInsts;
        }
    }

    private List<String> packageNameList;

    private String writeDestination;

    public AbstractJavassistTool(List<String> packageNameList, String writeDestination) {
        this.packageNameList = packageNameList;
        this.writeDestination = writeDestination;
    }

    private static List<BasicBlock> getBasicBlocks(CtBehavior behavior) throws BadBytecode {
        CodeAttribute ca = behavior.getMethodInfo().getCodeAttribute();
        CodeIterator it = ca.iterator();
        LineNumberAttribute ainfo = (LineNumberAttribute)ca.getAttribute(LineNumberAttribute.tag);
        List<BasicBlock> bbs = new ArrayList<>();

        for (Block block : new ControlFlow(behavior.getDeclaringClass(), behavior.getMethodInfo()).basicBlocks()) {
            int memoryInsts = 0;
            int[] entrances = new int[block.incomings()];
            for (int i = 0; i < entrances.length; i++) {
                entrances[i] = block.incoming(i).position();
            }

            for (int i = block.position(); i < block.position() + block.length(); i++) {
                int currOpcode = it.signedByteAt(i);

                if (currOpcode < 0)
                    currOpcode = 256 + currOpcode;

                if (storageOpcodes.contains(currOpcode))
                    memoryInsts++;
            }

            bbs.add(new BasicBlock(behavior, block.position(), ainfo.toLineNumber(block.position()), block.length(), entrances, memoryInsts));
        }

        return bbs;
    }

    protected void transform(BasicBlock block) throws CannotCompileException {
    }

    protected void transform(CtBehavior behavior) throws Exception {
        for (BasicBlock bb : getBasicBlocks(behavior)) {
            transform(bb);
        }
    }

    protected void transform(CtClass clazz) throws Exception {
        for (CtClass nestedClazz : clazz.getDeclaredClasses()) {
            transform(nestedClazz);
        }
        for (CtBehavior behavior : clazz.getDeclaredBehaviors()) {
            if ((AccessFlag.ABSTRACT & behavior.getModifiers()) == 0) {
                transform(behavior);
            }
        }
    }

    final public byte[] transform(String canonicalClassName) {
        byte[] bytecode = null;
        CtClass cc = null;

        try {
            cc = ClassPool.getDefault().get(canonicalClassName);
            transform(cc);
            cc.writeFile(writeDestination);
            bytecode = cc.toBytecode();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            cc.detach();
        }

        return bytecode;
    }

    @Override
    final public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined, ProtectionDomain protectionDomain, byte[] classfileBuffer) throws IllegalClassFormatException {
        String canonicalClassName = className.replaceAll("/", "\\.");

        for (String packageName : packageNameList) {
            if (canonicalClassName.startsWith(packageName)) {
                return transform(canonicalClassName);
            }
        }
        return classfileBuffer;
    }
}