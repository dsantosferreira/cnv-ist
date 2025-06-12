package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

public class LBCaptureTheFlagHandler implements HttpHandler {
    @Override
    public void handle(HttpExchange he) throws IOException {
        // Handling CORS.
        he.getResponseHeaders().add("Access-Control-Allow-Origin", "*");

        if ("OPTIONS".equalsIgnoreCase(he.getRequestMethod())) {
            he.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
            he.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type,Authorization");
            he.sendResponseHeaders(204, -1);
            return;
        }

        URI requestedUri = he.getRequestURI();
        String query = requestedUri.getRawQuery();
        Map<String, String> parameters = queryToMap(query);

        int gridSize = Integer.parseInt(parameters.get("gridSize"));
        int numBlueAgents = Integer.parseInt(parameters.get("numBlueAgents"));
        int numRedAgents = Integer.parseInt(parameters.get("numRedAgents"));
        char flagPlacementType = parameters.get("flagPlacementType").toUpperCase().charAt(0);

        Double predictedWork = AWSUtils.estimateCaptureTheFlagWorkload(gridSize, numBlueAgents, numRedAgents, flagPlacementType);

        System.out.println("Predicted work for capture the flag request size " + gridSize + ", " +
                numBlueAgents + "blue agents, " + numRedAgents + " red agents and" + flagPlacementType + " flag placement: " + predictedWork);

        String response = null;

        System.out.println("IS INSTANCE LAUNCHING? " + AWSUtils.getInstanceLaunching());

        if (AWSUtils.getInstanceLaunching()) {
            response = runLambdaFunction(gridSize, numBlueAgents, numRedAgents, flagPlacementType);
        } else {
            while (true) {
                boolean repeat = false;

                InstanceData bestInstance = AWSUtils.getMostEmptyInstance();
                bestInstance.incrementCurrentWork(predictedWork);

                try {
                    response = makeRequest(bestInstance.getInstance().getPublicIpAddress(), gridSize, numBlueAgents, numRedAgents, flagPlacementType);
                } catch (IOException e) {
                    System.out.println("Instance " + bestInstance.getInstance().getInstanceId() +
                            " terminated while running capture the flag request size " + gridSize + ", " +
                            numBlueAgents + "blue agents, " + numRedAgents + " red agents and" + flagPlacementType + " flag placement");
                    AWSUtils.terminateInstance(bestInstance.getInstance().getInstanceId());
                    repeat = true;
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }

                if (repeat)
                    continue;

                bestInstance.decrementCurrentWork(predictedWork);
                break;
            }
        }

        he.sendResponseHeaders(200, response.length());
        OutputStream os = he.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    private String makeRequest(String publicIp, int gridSize, int numBlueAgents, int numRedAgents, char flagPlacementType) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + publicIp + ":" + 8000 + "/capturetheflag?gridSize=" + gridSize + "&numBlueAgents=" + numBlueAgents +
                        "&numRedAgents=" + numRedAgents + "&flagPlacementType=" + flagPlacementType)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String runLambdaFunction(int gridSize, int numBlueAgents, int numRedAgents, char flagPlacementType) {
        String json = "{\"gridSize\": \"" + gridSize + "\", \"numBlueAgents\": \""+ numBlueAgents +"\", \"numRedAgents\": \""+numRedAgents+"\", \"flagPlacementType\": \""+flagPlacementType+"\"}";
        return AWSUtils.runLambdaFunction("capturetheflag-lambda", json);
    }

    private Map<String, String> queryToMap(String query) {
        if (query == null) {
            return null;
        }
        Map<String, String> result = new HashMap<>();
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                result.put(entry[0], entry[1]);
            } else {
                result.put(entry[0], "");
            }
        }
        return result;
    }
}
