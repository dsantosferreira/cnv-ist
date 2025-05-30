package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javassist.CannotCompileException;
import javassist.CtBehavior;

public class ICount extends AbstractJavassistTool {
    private static final Map<Long, ToolResult> stats = new HashMap<>();

    public ICount(List<String> packageNameList, String writeDestination) {
        super(packageNameList, writeDestination);
    }

    public static void incBasicBlock(int length, int memInsts) {
        ToolResult res = stats.get(Thread.currentThread().getId());
        res.incBlocks();
        res.incInstructions(length);
        res.incMemInsts(memInsts);
    }

    public static void incBehavior() {
        stats.get(Thread.currentThread().getId()).incMethods();
    }

    public static void resetStats() {
        stats.put(Thread.currentThread().getId(), new ToolResult());
    }

    public static ToolResult getStats() {
        return stats.get(Thread.currentThread().getId());
    }

    @Override
    protected void transform(CtBehavior behavior) throws Exception {
        super.transform(behavior);

        if (!behavior.getLongName().contains("Handler")) {
            behavior.insertAfter(String.format("%s.incBehavior();", ICount.class.getName()));
        }
    }

    @Override
    protected void transform(BasicBlock block) throws CannotCompileException {
        super.transform(block);
        if (!block.behavior.getLongName().contains("Handler")) {
            block.behavior.insertAt(block.line, String.format("%s.incBasicBlock(%s, %s);", ICount.class.getName(), block.getLength(), block.getMemInsts()));
        }
    }
}
