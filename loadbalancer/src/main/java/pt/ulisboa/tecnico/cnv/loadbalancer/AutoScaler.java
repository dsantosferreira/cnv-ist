package pt.ulisboa.tecnico.cnv.loadbalancer;

public class AutoScaler {
    private final int WAIT_TIME = 10 * 1000;
    private final Double HIGH_THRESHOLD = 80.0, LOW_THRESHOLD = 15.0;
    private String creatingInstanceId = null;

    public void start() throws Exception {
        while (true) {
            System.out.println("AutoScaler deleting marked");
            AWSUtils.deleteMarked();

            System.out.println("AutoScaler update instances");
            AWSUtils.updateInstances();

            if (creatingInstanceId != null && AWSUtils.instanceReady(creatingInstanceId)) {
                creatingInstanceId = null;
                AWSUtils.setInstanceLaunching(false);
            }

            System.out.println("AutoScaler update instances cpu");
            AWSUtils.updateInstancesCPU();

            System.out.println("AutoScaler Get avg system util");
            Double avgCPU = AWSUtils.getAvgSystemCPUUtilization();

            System.out.println("Current average CPU usage: " + avgCPU);

            if (avgCPU > HIGH_THRESHOLD && creatingInstanceId == null) {
                System.out.println("Creating an instance...");
                creatingInstanceId = AWSUtils.createInstance();
                AWSUtils.setInstanceLaunching(true);
                System.out.println("Creating an instance!!!: " + AWSUtils.getInstanceLaunching());
            } else if ( avgCPU < LOW_THRESHOLD) {
                System.out.println("Removing a random instance...");
                InstanceData instance = AWSUtils.getMostEmptyInstance();
                if (instance != null)
                    AWSUtils.terminateInstance(instance.getInstance().getInstanceId());
            }

            System.out.println("AutoScaler fetching all items");
            AWSUtils.fetchItems("fifteenpuzzle");
            AWSUtils.fetchItems("gameoflife");
            AWSUtils.fetchItems("capturetheflag");

            System.out.println("AutoScaler going to sleep");
            Thread.sleep(WAIT_TIME);
        }
    }
}
