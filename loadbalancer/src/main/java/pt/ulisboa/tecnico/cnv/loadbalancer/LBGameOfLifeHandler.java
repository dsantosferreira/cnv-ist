package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.amazonaws.services.ec2.model.Instance;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

public class LBGameOfLifeHandler implements HttpHandler {
    private final static ObjectMapper MAPPER = new ObjectMapper();

    private static class GameOfLifeInput {
        public int[][] map;

        public GameOfLifeInput(int[][] map) {
            this.map = map;
        }

        public GameOfLifeInput() {}
    }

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

        int iterations = Integer.parseInt(parameters.get("iterations"));
        String mapFilename = parameters.get("mapFilename");

        int[][] intMap;
        try (InputStream mapFileInputStream = new FileInputStream(new File("/home/dsferreira/ist/cnv/cnv25-g02/gameoflife/src/main/resources/" + mapFilename))) {
            intMap = MAPPER.readValue(mapFileInputStream, GameOfLifeInput.class).map;
        } catch (IOException | NullPointerException e) {
            e.printStackTrace();
            System.exit(1);
            return;
        }

        Double predictedWork = AWSUtils.estimateGameOfLifeWorkload(intMap.length, (intMap.length > 0) ? intMap[0].length : 0, iterations);

        System.out.println("Predicted work for game of life request for map " + mapFilename + " and " + iterations + " iterations: " + predictedWork);

        String response = null;

        if (AWSUtils.getInstanceLaunching()) {
            response = runLambdaFunction(iterations, mapFilename);
        }
        while (true) {
            boolean repeat = false;

            InstanceData bestInstance = AWSUtils.getMostEmptyInstance();
            bestInstance.incrementCurrentWork(predictedWork);

            try {
                response = makeRequest(bestInstance.getInstance().getPublicIpAddress(), iterations, mapFilename);
            } catch (IOException e) {
                System.out.println("Instance " + bestInstance.getInstance().getInstanceId() +
                        " terminated while running game of life in map " + mapFilename + " and " + iterations + " iterations");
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

        he.sendResponseHeaders(200, response.length());
        OutputStream os = he.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }

    private String makeRequest(String publicIp, int iterations, String mapFilename) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + publicIp + ":" + 8000 + "/gameoflife?iterations=" + iterations + "&mapFilename=" + mapFilename)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private byte[] convertMapToByteArray(int[][] map, int rows, int cols) {
        byte[] byteArray = new byte[rows * cols];

        int index = 0;
        for (int[] row : map) {
            for (int cell : row) {
                byteArray[index++] = (byte) cell;
            }
        }

        return byteArray;
    }

    private String runLambdaFunction(int iterations, String mapFilename) {
        String json = "{\"iterations\": \"" + iterations + "\", \"mapFilename\": \""+ mapFilename +"\"}";
        return AWSUtils.runLambdaFunction("fifteenpuzzle-lambda", json);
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
