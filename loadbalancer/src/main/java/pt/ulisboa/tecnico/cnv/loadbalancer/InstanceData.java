package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.services.ec2.model.Instance;

public class InstanceData {
    private final Instance instance;
    private Double cpuUsage;
    private Double currentWork;
    private boolean isMarked;

    public InstanceData(Instance instance) {
        this.instance = instance;
        this.cpuUsage = 0.0;
        this.currentWork = 0.0;
        this.isMarked = false;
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

    public synchronized void incrementCurrentWork(Double amount) {
        this.currentWork += amount;
    }

    public synchronized void decrementCurrentWork(Double amount) {
        this.currentWork -= amount;
    }

    public boolean isIdle() {
        return Math.abs(currentWork) < 1e-6;
    }

    public void setIsMarked(boolean isMarked) {
        this.isMarked = isMarked;
    }

    public boolean getIsMarked() {
        return this.isMarked;
    }

    public synchronized Double getCurrentWork() {
        return this.currentWork;
    }
}
