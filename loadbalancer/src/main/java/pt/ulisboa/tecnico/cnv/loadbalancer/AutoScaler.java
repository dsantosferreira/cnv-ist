package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.services.ec2.model.Instance;

public class AutoScaler {
    private final int WAIT_TIME = 10 * 1000;
    private final Double HIGH_THRESHOLD = 80.0, LOW_THRESHOLD = 15.0;

    public void start() throws Exception {
        while (true) {
            AWSUtils.updateInstances();
            AWSUtils.updateInstancesCPU();

            Double avgCPU = AWSUtils.getAvgSystemCPUUtilization();

            System.out.println("Current average CPU usage: " + avgCPU);

            if (avgCPU > HIGH_THRESHOLD) {
                System.out.println("Creating an instance...");
                AWSUtils.createInstance();
            } else if ( avgCPU < LOW_THRESHOLD) {
                // TODO: Update to mark as ready to be terminated! Also choose the machine that is doing the least amount of work!
                // TODO: Select random instance for now
                System.out.println("Removing a random instance...");
                Instance instance = AWSUtils.getFirstInstance();
                if (instance != null)
                    AWSUtils.terminateInstance(instance.getInstanceId());
            }

            AWSUtils.fetchItems("fifteenpuzzle");
            AWSUtils.fetchItems("gameoflife");
            AWSUtils.fetchItems("capturetheflag");

            Thread.sleep(WAIT_TIME);
        }
    }
}
