package pt.ulisboa.tecnico.cnv.javassist.tools;

public class ToolResult {
    private long memInsts;

    public ToolResult() {
        this.memInsts = 0;
    }

    public void incMemInsts(int inc) {
        this.memInsts += inc;
    }

    public void printResults() {
        System.out.println(String.format("Number of executed instructions: %s", memInsts));
    }

    public long getMemInsts() {
        return memInsts;
    }
}
