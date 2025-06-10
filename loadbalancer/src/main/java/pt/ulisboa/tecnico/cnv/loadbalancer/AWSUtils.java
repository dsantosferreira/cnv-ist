package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.auth.EnvironmentVariableCredentialsProvider;
import com.amazonaws.services.cloudwatch.AmazonCloudWatch;
import com.amazonaws.services.cloudwatch.AmazonCloudWatchClientBuilder;
import com.amazonaws.services.cloudwatch.model.Datapoint;
import com.amazonaws.services.cloudwatch.model.GetMetricStatisticsRequest;
import com.amazonaws.services.ec2.AmazonEC2;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.amazonaws.services.ec2.AmazonEC2ClientBuilder;
import com.amazonaws.services.ec2.model.*;
import com.amazonaws.services.cloudwatch.model.Dimension;

public class AWSUtils {
    private static final String AWS_REGION = "eu-west-2";
    private static String AMI_ID = null;
    private static final String KEY_NAME = "aws-lab-keypair";
    private static final String SEC_GROUP_ID = "MySecurityGroup";
    private static final AmazonEC2 ec2 = AmazonEC2ClientBuilder.standard().withRegion(AWS_REGION).withCredentials(new EnvironmentVariableCredentialsProvider()).build();

    // Maybe only a list is necessary?
    private static final ConcurrentHashMap<String, InstanceData> currentInstances = new ConcurrentHashMap<>();

    public static boolean setup() throws FileNotFoundException {
        File file = new File("/home/ec2-user/image.id");
        Scanner scanner = new Scanner(file);

        if (scanner.hasNextLine()) {
            AMI_ID = scanner.nextLine();
            return true;
        }

        // Returns false if file is empty
        return false;
    }

    public static void updateInstances() {
        boolean done = false;

        DescribeInstancesRequest request = new DescribeInstancesRequest();
        while (!done) {
            DescribeInstancesResult result = ec2.describeInstances(request);

            for (Reservation reservation: result.getReservations()) {
                for (Instance instance: reservation.getInstances()) {
                    if (!currentInstances.containsKey(instance.getInstanceId())) {
                        if (instance.getState().getName().equals("running"))
                            currentInstances.put(instance.getInstanceId(), new InstanceData(instance));
                        System.out.println("Found new instance with id " + instance.getInstanceId() + " and state " + instance.getState().getName());
                    }
                }
            }

            request.setNextToken(result.getNextToken());

            if (result.getNextToken() == null)
                done = true;
        }
    }

    public static String createInstance() {
        try {
            AmazonEC2 ec2 = AmazonEC2ClientBuilder.standard().withRegion(AWS_REGION).withCredentials(new EnvironmentVariableCredentialsProvider()).build();

            System.out.println("You have " + ec2.describeInstances().getReservations().size() + " Amazon EC2 instance(s) running.");
            System.out.println("Starting a new instance.");

            if (AMI_ID == null) {
                System.out.println("Cannot start new instance with null AMI id");
                return null;
            }

            RunInstancesRequest runInstancesRequest = new RunInstancesRequest();
            runInstancesRequest.withImageId(AMI_ID)
                    .withInstanceType("t2.micro")
                    .withMinCount(1)
                    .withMaxCount(1)
                    .withKeyName(KEY_NAME)
                    .withSecurityGroupIds(SEC_GROUP_ID);
            RunInstancesResult runInstancesResult = ec2.runInstances(runInstancesRequest);
            String newInstanceId = runInstancesResult.getReservation().getInstances().getFirst().getInstanceId();
            System.out.println("You have " + ec2.describeInstances().getReservations().size() + " Amazon EC2 instance(s) running.");
            return newInstanceId;
        } catch (AmazonServiceException ase) {
            System.out.println("Caught Exception: " + ase.getMessage());
            System.out.println("Reponse Status Code: " + ase.getStatusCode());
            System.out.println("Error Code: " + ase.getErrorCode());
            System.out.println("Request ID: " + ase.getRequestId());
            return null;
        }
    }

    public static boolean updateInstancesCPU() throws Exception {
        AmazonCloudWatch cloudWatch = AmazonCloudWatchClientBuilder.standard().withRegion(AWS_REGION).withCredentials(new EnvironmentVariableCredentialsProvider()).build();

        System.out.println("total instances = " + currentInstances.size());

        Dimension instanceDimension = new Dimension();
        instanceDimension.setName("InstanceId");
        List<Dimension> dims = new ArrayList<>();
        dims.add(instanceDimension);

        for (InstanceData instanceData : currentInstances.values()) {
            Instance instance = instanceData.getInstance();
            String iid = instance.getInstanceId();
            String state = instance.getState().getName();
            Double avg = 0.0;

            System.out.println("Machine " + iid + " in state " + state);

            System.out.println("running instance id = " + iid);
            instanceDimension.setValue(iid);
            GetMetricStatisticsRequest request = new GetMetricStatisticsRequest().withStartTime(new Date(new Date().getTime() - 2*60*1000))
                    .withNamespace("AWS/EC2")
                    .withPeriod(60)
                    .withMetricName("CPUUtilization")
                    .withStatistics("Average")
                    .withDimensions(instanceDimension)
                    .withEndTime(new Date());

            List<Datapoint> datapoints = cloudWatch.getMetricStatistics(request).getDatapoints();

            for (Datapoint dp : datapoints) {
                avg += dp.getAverage();
                System.out.println(" CPU utilization for instance " + iid + " = " + dp.getAverage());
            }

            instanceData.setCpuUsage(avg / datapoints.size())
        }
        return true;
    }

    public static void terminateInstance(String instanceId) {
        TerminateInstancesRequest termInstanceReq = new TerminateInstancesRequest();
        termInstanceReq.withInstanceIds(instanceId);
        ec2.terminateInstances(termInstanceReq);
    }

    public static Instance getLeastCPUInstance() {
        InstanceData bestInstance = null;

        for (InstanceData instanceData: currentInstances.values()) {
            if (bestInstance == null || bestInstance.getCpuUsage() > instanceData.getCpuUsage())
                bestInstance = instanceData;
        }

        return bestInstance.getInstance();
    }
}
