package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javassist.CannotCompileException;
import javassist.CtBehavior;

public class ICount extends CodeDumper {
    private static final Map<Long, ToolResult> stats = new HashMap<>();

    public ICount(List<String> packageNameList, String writeDestination) {
        super(packageNameList, writeDestination);
    }

    public static void incBasicBlock(long threadNum, int length) {
        ToolResult res = stats.get(threadNum);
        res.incBlocks();
        res.incInstructions(length);
    }

    public static void incBehavior(long threadNum) {
        stats.get(threadNum).incMethods();
    }

    public static void resetStats(long threadNum) {
        stats.put(threadNum, new ToolResult());
    }

    public static ToolResult getStats(long threadNum) {
        return stats.get(threadNum);
    }

    @Override
    protected void transform(CtBehavior behavior) throws Exception {
        super.transform(behavior);

        if (!behavior.getLongName().contains("Handler")) {
            behavior.insertAfter(String.format("%s.incBehavior(Thread.currentThread().threadId());", ICount.class.getName()));
        }
    }

    @Override
    protected void transform(BasicBlock block) throws CannotCompileException {
        super.transform(block);
        if (!block.behavior.getLongName().contains("Handler"))
            block.behavior.insertAt(block.line, String.format("%s.incBasicBlock(Thread.currentThread().threadId(), %s);", ICount.class.getName(), block.getLength()));
    }
}
