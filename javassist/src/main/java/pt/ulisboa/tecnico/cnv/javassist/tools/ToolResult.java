package pt.ulisboa.tecnico.cnv.javassist.tools;

public class ToolResult {
    /**
     * Number of executed basic blocks.
     */
    private long nblocks;

    /**
     * Number of executed methods.
     */
    private long nmethods;

    /**
     * Number of executed instructions.
     */
    private long ninsts;

    private long memInsts;

    public ToolResult() {
        this.nblocks = 0;
        this.nmethods = 0;
        this.ninsts = 0;
        this.memInsts = 0;
    }

    public void incMethods() {
        this.nmethods++;
    }

    public void incBlocks() {
        this.nblocks++;
    }

    public void incInstructions(int inc) {
        this.ninsts += inc;
    }

    public void incMemInsts(int inc) {
        this.memInsts += inc;
    }

    public void printResults() {
        System.out.println(String.format("Number of executed methods: %s", nmethods));
        System.out.println(String.format("Number of executed basic blocks: %s", nblocks));
        System.out.println(String.format("Number of executed instructions: %s", ninsts));
        System.out.println(String.format("Number of executed instructions: %s", memInsts));
    }

    public long getNblocks() {
        return nblocks;
    }

    public long getNinsts() {
        return ninsts;
    }

    public long getNmethods() {
        return nmethods;
    }

    public long getMemInsts() {
        return memInsts;
    }
}
