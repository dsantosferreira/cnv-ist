package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import javassist.CannotCompileException;
import javassist.CtBehavior;

public class ICount extends AbstractJavassistTool {
    private static final ConcurrentHashMap<Long, ToolResult> stats = new ConcurrentHashMap<>();

    public ICount(List<String> packageNameList, String writeDestination) {
        super(packageNameList, writeDestination);
    }

    public static void incBasicBlock(int memInsts) {
        ToolResult res = stats.get(Thread.currentThread().getId());
        res.incMemInsts(memInsts);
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
    }

    @Override
    protected void transform(BasicBlock block) throws CannotCompileException {
        super.transform(block);
        if (!block.behavior.getLongName().contains("Handler")) {
            block.behavior.insertAt(block.line, String.format("%s.incBasicBlock(%s);", ICount.class.getName(), block.getMemInsts()));
        }
    }
}
