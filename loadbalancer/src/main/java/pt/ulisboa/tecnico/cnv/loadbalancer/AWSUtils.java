package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.auth.EnvironmentVariableCredentialsProvider;
import com.amazonaws.services.cloudwatch.AmazonCloudWatch;
import com.amazonaws.services.cloudwatch.AmazonCloudWatchClientBuilder;
import com.amazonaws.services.cloudwatch.model.Datapoint;
import com.amazonaws.services.cloudwatch.model.GetMetricStatisticsRequest;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.model.*;
import com.amazonaws.services.dynamodbv2.model.KeyType;
import com.amazonaws.services.dynamodbv2.util.TableUtils;
import com.amazonaws.services.ec2.AmazonEC2;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.amazonaws.services.ec2.AmazonEC2ClientBuilder;
import com.amazonaws.services.ec2.model.*;
import com.amazonaws.services.cloudwatch.model.Dimension;
import org.apache.commons.math3.analysis.polynomials.PolynomialFunction;
import org.apache.commons.math3.fitting.PolynomialCurveFitter;
import org.apache.commons.math3.fitting.WeightedObservedPoints;
import org.apache.commons.math3.stat.regression.SimpleRegression;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;

public class AWSUtils {
    private static final String AWS_REGION = "eu-west-2";
    private static String AMI_ID = null;
    private static final String KEY_NAME = "aws-lab-keypair";
    private static final String SEC_GROUP_ID = "MySecurityGroup";
    private static final AmazonEC2 ec2 = AmazonEC2ClientBuilder.standard().withRegion(AWS_REGION).withCredentials(new EnvironmentVariableCredentialsProvider()).build();
    private static final int OBS_TIME = 5 * 60 * 1000;
    private static final LambdaClient awsLambda = LambdaClient.builder().credentialsProvider(software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider.create()).build();
    private static final AmazonDynamoDB dynamoDB = AmazonDynamoDBClientBuilder.standard()
            .withCredentials(new EnvironmentVariableCredentialsProvider())
            .withRegion(AWS_REGION)
            .build();
    private static final String tableName = "requests-metrics";

    private static ScanResult lastGameOfLifeRes = null;
    private static ScanResult lastCaptureTheFlagRes = null;
    private static ScanResult lastFifteenPuzzleRes = null;

    private static PolynomialFunction gameOfLifeSizePred = null;
    private static SimpleRegression gameOfLifeIterPred = null;
    private static PolynomialFunction fifteenPuzzleSizePred = null;

    // Exponential workload
    private static SimpleRegression fifteenPuzzleShufflesPred = null;

    private static PolynomialFunction captureTheFlagSizePred = null;
    private static SimpleRegression captureTheFlagPlayersPred = null;

    private static final ConcurrentHashMap<String, InstanceData> currentInstances = new ConcurrentHashMap<>();

    public static boolean setup() throws FileNotFoundException {
        File file = new File("/home/dsferreira/ist/cnv/cnv25-g02/scripts/image.id");
        //File file = new File("/home/ec2-user/image.id");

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

            HashMap<String, Instance> instanceIds = new HashMap<>();

            for (Reservation reservation : result.getReservations()) {
                for (Instance instance : reservation.getInstances()) {
                    String instanceId = instance.getInstanceId();
                    String state = instance.getState().getName();

                    if ("running".equals(state)) {
                        instanceIds.put(instance.getInstanceId(), instance);
                    }

                    if (!currentInstances.containsKey(instanceId)) {
                        System.out.println("Found new instance with id " + instanceId + " and state " + state);
                    }
                }
            }

            if (!instanceIds.isEmpty()) {
                DescribeInstanceStatusRequest statusRequest = new DescribeInstanceStatusRequest()
                        .withInstanceIds(instanceIds.keySet())
                        .withIncludeAllInstances(true); // important!

                DescribeInstanceStatusResult statusResult = ec2.describeInstanceStatus(statusRequest);

                for (InstanceStatus status : statusResult.getInstanceStatuses()) {
                    String instanceId = status.getInstanceId();
                    String systemStatus = status.getSystemStatus().getStatus();
                    String instanceStatus = status.getInstanceStatus().getStatus();

                    if ("ok".equals(systemStatus) && "ok".equals(instanceStatus)) {
                        // Fully initialized and ready
                        if (!currentInstances.containsKey(instanceId)) {
                            currentInstances.put(instanceId, new InstanceData(instanceIds.get(instanceId)));
                            System.out.println("Instance " + instanceId + " is ready.");
                        }
                    } else {
                        System.out.println("Instance " + instanceId + " is still initializing...");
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
            String newInstanceId = runInstancesResult.getReservation().getInstances().get(0).getInstanceId();
            System.out.println("You have " + ec2.describeInstances().getReservations().size() + " Amazon EC2 instance(s) running.");
            return newInstanceId;
        } catch (AmazonServiceException ase) {
            System.out.println("Caught Exception: " + ase.getMessage());
            System.out.println("Response Status Code: " + ase.getStatusCode());
            System.out.println("Error Code: " + ase.getErrorCode());
            System.out.println("Request ID: " + ase.getRequestId());
            return null;
        }
    }

    public static void updateInstancesCPU() throws Exception {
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
            GetMetricStatisticsRequest request = new GetMetricStatisticsRequest().withStartTime(new Date(new Date().getTime() - OBS_TIME))
                    .withNamespace("AWS/EC2")
                    .withPeriod(OBS_TIME)
                    .withMetricName("CPUUtilization")
                    .withStatistics("Average")
                    .withDimensions(instanceDimension)
                    .withEndTime(new Date());

            List<Datapoint> datapoints = cloudWatch.getMetricStatistics(request).getDatapoints();

            for (Datapoint dp : datapoints) {
                avg += dp.getAverage();
            }

            if (!datapoints.isEmpty())
                instanceData.setCpuUsage(avg / datapoints.size());
        }
    }

    // TODO: Put lock here and in requests in Handlers
    // TODO: Update to check if machine is handling a request
    public static void terminateInstance(String instanceId) {
        if (currentInstances.size() <= 1)
            return;

        TerminateInstancesRequest termInstanceReq = new TerminateInstancesRequest();
        termInstanceReq.withInstanceIds(instanceId);
        ec2.terminateInstances(termInstanceReq);
        currentInstances.remove(instanceId);
    }

    public static InstanceData getMostEmptyInstance() {
        InstanceData bestInstance = null;

        for (InstanceData instanceData: currentInstances.values()) {
            if (bestInstance == null || bestInstance.getCurrentWork() > instanceData.getCurrentWork())
                bestInstance = instanceData;
        }

        return bestInstance;
    }

    public static Double getAvgSystemCPUUtilization() {
        Double avg = 0.0;

        for (InstanceData instanceData: currentInstances.values()) {
            avg += instanceData.getCpuUsage();
        }

        if (currentInstances.isEmpty())
            return 0.0;
        return avg/currentInstances.size();
    }

    public static Instance getFirstInstance() {
        if (currentInstances.isEmpty())
            return null;
        return ((InstanceData) currentInstances.values().toArray()[0]).getInstance();
    }

    public static String runLambdaFunction(String functionName, String json) {
        SdkBytes payload = SdkBytes.fromUtf8String(json) ;
        InvokeRequest request = InvokeRequest.builder().functionName(functionName).payload(payload).build();
        InvokeResponse res = awsLambda.invoke(request);
        return res.payload().asUtf8String();
    }

    public static void createDBTable() throws InterruptedException {
        // Create a table with a primary hash key named 'name', which holds a string
        CreateTableRequest createTableRequest = new CreateTableRequest().withTableName(tableName)
                .withKeySchema(new KeySchemaElement().withAttributeName("name").withKeyType(KeyType.HASH))
                .withAttributeDefinitions(new AttributeDefinition().withAttributeName("name").withAttributeType(ScalarAttributeType.S))
                .withProvisionedThroughput(new ProvisionedThroughput().withReadCapacityUnits(1L).withWriteCapacityUnits(1L));

        // Create table if it does not exist yet
        TableUtils.createTableIfNotExists(dynamoDB, createTableRequest);
        // wait for the table to move into ACTIVE state
        TableUtils.waitUntilActive(dynamoDB, tableName);

        DescribeTableRequest describeTableRequest = new DescribeTableRequest().withTableName(tableName);
        TableDescription tableDescription = dynamoDB.describeTable(describeTableRequest).getTable();
        System.out.println("Table Description: " + tableDescription);
    }

    public static void putItem(Map<String, AttributeValue> item) {
        dynamoDB.putItem(new PutItemRequest(tableName, item));
    }

    public static ScanResult fetchItems() {
        ScanRequest scanRequest = new ScanRequest(tableName);
        ScanResult scanResult = dynamoDB.scan(scanRequest);
        return scanResult;
    }

    public static void fetchItems(String workload) {
        HashMap<String, Condition> scanFilter = new HashMap<String, Condition>();
        Condition condition = new Condition()
                .withComparisonOperator(ComparisonOperator.EQ.toString())
                .withAttributeValueList(new AttributeValue().withS(workload));
        scanFilter.put("workload", condition);
        ScanRequest scanRequest = new ScanRequest(tableName).withScanFilter(scanFilter);
        ScanResult scanResult = dynamoDB.scan(scanRequest);

        switch (workload) {
            case "gameoflife":
                lastGameOfLifeRes = scanResult;

                if (scanResult.getCount() != 0) {
                    WeightedObservedPoints obs = new WeightedObservedPoints();
                    gameOfLifeIterPred = new SimpleRegression();
                    for (Map<String, AttributeValue> item: scanResult.getItems()) {
                        Long rows = Long.parseLong(item.get("rows").getN());
                        Long cols = Long.parseLong(item.get("cols").getN());
                        Long iterations = Long.parseLong(item.get("iterations").getN());
                        Long memInsts = Long.parseLong(item.get("memInsts").getN());

                        obs.add(rows * cols, memInsts*0.65/1000);
                        gameOfLifeIterPred.addData(iterations, memInsts*0.35/1000);
                    }

                    PolynomialCurveFitter fitter = PolynomialCurveFitter.create(2);
                    gameOfLifeSizePred = new PolynomialFunction(fitter.fit(obs.toList()));
                }
                break;
            case "fifteenpuzzle":
                lastFifteenPuzzleRes = scanResult;

                if (scanResult.getCount() != 0) {
                    WeightedObservedPoints obs = new WeightedObservedPoints();
                    fifteenPuzzleShufflesPred = new SimpleRegression();
                    for (Map<String, AttributeValue> item: scanResult.getItems()) {
                        Long size = Long.parseLong(item.get("size").getN());
                        Long shuffles = Long.parseLong(item.get("shuffles").getN());
                        Long memInsts = Long.parseLong(item.get("memInsts").getN());

                        obs.add(size, memInsts*0.65/1000);
                        fifteenPuzzleShufflesPred.addData(shuffles, Math.log(memInsts*0.35/1000));
                    }

                    PolynomialCurveFitter fitter = PolynomialCurveFitter.create(2);
                    fifteenPuzzleSizePred = new PolynomialFunction(fitter.fit(obs.toList()));
                }
                break;
            case "capturetheflag":
                lastCaptureTheFlagRes = scanResult;

                if (scanResult.getCount() != 0) {
                    WeightedObservedPoints obs = new WeightedObservedPoints();
                    captureTheFlagPlayersPred = new SimpleRegression();
                    for (Map<String, AttributeValue> item: scanResult.getItems()) {
                        // TODO: handle flag placement
                        Long size = Long.parseLong(item.get("rows").getN());
                        Long numBlueAgents = Long.parseLong(item.get("cols").getN());
                        Long numRedAgents = Long.parseLong(item.get("iterations").getN());
                        Long memInsts = Long.parseLong(item.get("memInsts").getN());

                        obs.add(size, memInsts*0.65/1000);
                        captureTheFlagPlayersPred.addData(numBlueAgents + numRedAgents, memInsts*0.35/1000);
                    }

                    PolynomialCurveFitter fitter = PolynomialCurveFitter.create(2);
                    captureTheFlagSizePred = new PolynomialFunction(fitter.fit(obs.toList()));
                }
                break;
            default:
                System.err.println("Unknown workload: " + workload);
                break;
        }
    }

    // TODO: If we have information about the request, give it
    public static Double estimateGameOfLifeWorkload(int rows, int cols, int iterations) {
        // Result for request (glider-10-10.json, 100000)
        if (lastGameOfLifeRes == null || lastGameOfLifeRes.getCount() == 0)
            return 2047100019.0/1000;

        return 0.65 * gameOfLifeSizePred.value(rows*cols) + 0.35 * gameOfLifeIterPred.predict(iterations);
    }

    // TODO: If NAN return default
    public static Double estimateFifteenPuzzleWorkload(int size, int shuffles) {
        // Result for request (450, 50)
        if (lastFifteenPuzzleRes == null || lastFifteenPuzzleRes.getCount() == 0)
            return 4037462499.0/1000;

        double b = fifteenPuzzleShufflesPred.getSlope();
        double lnA = fifteenPuzzleShufflesPred.getIntercept();
        double a = Math.exp(lnA);
        double predictedY = a * Math.exp(b * shuffles);

        return 0.65 * fifteenPuzzleSizePred.value(size) + 0.35 * predictedY;
    }

    public static Double estimateCaptureTheFlagWorkload(int size, int numBlueAgents, int numRedAgents, char flagPlacementType) {
        // TODO: Handle flag placement type
        // Result for request (80, 20, 20, A)
        if (lastCaptureTheFlagRes == null || lastCaptureTheFlagRes.getCount() == 0)
            return 8291112522.0/1000.0;

        return 0.65 * captureTheFlagSizePred.value(size) + 0.35 * captureTheFlagPlayersPred.predict(numBlueAgents + numRedAgents);
    }
}
