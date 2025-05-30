package pt.ulisboa.tecnico.cnv.webserver;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.sun.net.httpserver.HttpServer;

import pt.ulisboa.tecnico.cnv.capturetheflag.CaptureTheFlagHandler;
import pt.ulisboa.tecnico.cnv.fifteenpuzzle.FifteenPuzzleHandler;
import pt.ulisboa.tecnico.cnv.gameoflife.GameOfLifeHandler;

import static java.nio.file.StandardOpenOption.*;

public class WebServer {
    public static void main(String[] args) throws Exception {
        Path p1 = Paths.get("/home/ec2-user/stats/capturetheflag.csv");
        Path p2 = Paths.get("/home/ec2-user/stats/fifteenpuzzle.csv");
        Path p3 = Paths.get("/home/ec2-user/stats/gameoflife.csv");

        try (OutputStream out = new BufferedOutputStream(
                Files.newOutputStream(p1, CREATE, TRUNCATE_EXISTING, WRITE))) {
            out.write(("grid_size, num_blue_agents, num_red_agents, flag_placement_type, memInsts, time\n").getBytes());
        } catch (IOException e) {
            System.err.println(e);
        }

        try (OutputStream out = new BufferedOutputStream(
                Files.newOutputStream(p2, CREATE, TRUNCATE_EXISTING, WRITE))) {
            out.write(("size, shuffles, memInsts, time\n").getBytes());
        } catch (IOException e) {
            System.err.println(e);
        }

        try (OutputStream out = new BufferedOutputStream(
                Files.newOutputStream(p3, CREATE, TRUNCATE_EXISTING, WRITE))) {
            out.write(("size, map_filename, memInsts, time\n").getBytes());
        } catch (IOException e) {
            System.err.println(e);
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.createContext("/", new RootHandler());
        server.createContext("/gameoflife", new GameOfLifeHandler());
        server.createContext("/fifteenpuzzle", new FifteenPuzzleHandler());
        server.createContext("/capturetheflag", new CaptureTheFlagHandler());
        server.start();
    }
}
