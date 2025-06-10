package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.services.ec2.model.Instance;

public class InstanceData {
    private final Instance instance;
    private Double cpuUsage;

    public InstanceData(Instance instance) {
        this.instance = instance;
        this.cpuUsage = 0.0;
    }

    public Instance getInstance() {
        return instance;
    }

    public void setCpuUsage(Double cpuUsage) {
        this.cpuUsage = cpuUsage;
    }

    public Double getCpuUsage() {
        return cpuUsage;
    }
}
