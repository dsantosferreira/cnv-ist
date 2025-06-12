package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public class LoadBalancer {
    public static void main(String[] args) throws Exception {
        AWSUtils.setup();
        AWSUtils.updateInstances();
        AWSUtils.createDBTable();

        HttpServer server = HttpServer.create(new InetSocketAddress(9000), 0);
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.createContext("/gameoflife", new LBGameOfLifeHandler());
        server.createContext("/capturetheflag", new LBCaptureTheFlagHandler());
        server.createContext("/fifteenpuzzle", new LBFifteenPuzzleHandler());

        AutoScaler autoScaler = new AutoScaler();

        new Thread(() -> {
            try {
                autoScaler.start();
            } catch (Exception e) {
                System.out.println(e);
                throw new RuntimeException(e);
            }
        }).start();

        server.start();
    }
}
