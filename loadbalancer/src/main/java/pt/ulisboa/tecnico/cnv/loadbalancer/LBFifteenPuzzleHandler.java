package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.services.ec2.model.Instance;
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

public class LBFifteenPuzzleHandler implements HttpHandler {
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

        System.out.println("Received request!");

        URI requestedUri = he.getRequestURI();
        String query = requestedUri.getRawQuery();
        Map<String, String> parameters = queryToMap(query);

        int size = Integer.parseInt(parameters.get("size"));
        int shuffles = Integer.parseInt(parameters.get("shuffles"));

        System.out.println("Got size " + size + " and shuffles " + shuffles);

        try {
            System.out.println("Updating instances");
            AWSUtils.updateInstancesCPU();
            System.out.println("Updated instances");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        Instance bestInstance = AWSUtils.getLeastCPUInstance();
        System.out.println("Got an instance: " + bestInstance.getInstanceId());
        String response = null;

        try {
            System.out.println("Made request");
            response = makeRequest(bestInstance.getPublicIpAddress(), size, shuffles);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        he.sendResponseHeaders(200, response.length());
        OutputStream os = he.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    private String makeRequest(String publicIp, int size, int shuffles) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + publicIp + ":" + 8000 + "/fifteenpuzzle?size=" + size + "&shuffles=" + shuffles)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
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
