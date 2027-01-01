import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Measures how long each tool needs from starting Java to its first answer.
 *
 * <p>Every measurement starts a new Java process. The answer comes from a small server on the same computer,
 * so the internet has no part in the result. The tools take turns, and the turn order moves in every round,
 * so a slow moment of the computer does not hit the same tool each time.
 */
public class MeasureStartTimes {

    private static final int WARM_UP_ROUNDS = 3;
    private static final int MEASURED_ROUNDS = 30;
    private static final String EXPECTED_ANSWER = "200";

    public static void main(String[] arguments) throws Exception {
        List<Tool> tools = List.of(
                new Tool("Java alone, no request", "java-alone"),
                new Tool("Built-in HttpClient", "built-in-client"),
                new Tool("OkHttp 5.5.1", "okhttp"),
                new Tool("REST Assured 7.0.1", "rest-assured-7"),
                new Tool("REST Assured 6.3.0", "rest-assured-6"),
                new Tool("Built-in HttpClient + Jackson, checks JSON", "built-in-client-json"),
                new Tool("REST Assured 7.0.1, checks JSON", "rest-assured-7-json"),
                new Tool("REST Assured 6.3.0, checks JSON", "rest-assured-6-json"));

        HttpServer server = startServer();
        try {
            String address = "http://" + server.getAddress().getAddress().getHostAddress()
                    + ":" + server.getAddress().getPort() + "/get";
            for (int round = 0; round < WARM_UP_ROUNDS + MEASURED_ROUNDS; round++) {
                for (int turn = 0; turn < tools.size(); turn++) {
                    Tool tool = tools.get((round + turn) % tools.size());
                    long milliseconds = measureOnce(tool, address);
                    if (round >= WARM_UP_ROUNDS) {
                        tool.times.add(milliseconds);
                    }
                }
            }
        } finally {
            server.stop(0);
        }

        report(tools);
    }

    private static HttpServer startServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        byte[] answer = "{\"message\": \"hello\"}".getBytes(StandardCharsets.UTF_8);
        server.createContext("/get", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
        return server;
    }

    private static long measureOnce(Tool tool, String address) throws Exception {
        Path errors = Files.createTempFile("start-times", ".log");
        ProcessBuilder builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", tool.classPath(), "FirstRequest", address);
        builder.redirectError(errors.toFile());

        long start = System.nanoTime();
        Process process = builder.start();
        String answer;
        try (BufferedReader output = process.inputReader()) {
            answer = output.readLine();
            long end = System.nanoTime();
            if (!EXPECTED_ANSWER.equals(answer)) {
                throw new IllegalStateException(tool.name + " answered " + answer + "\n" + Files.readString(errors));
            }
            // The time stops at the answer. What a tool does while it closes is not part of its start.
            process.destroy();
            process.waitFor();
            Files.deleteIfExists(errors);
            return TimeUnit.NANOSECONDS.toMillis(end - start);
        }
    }

    private static void report(List<Tool> tools) throws IOException {
        StringBuilder table = new StringBuilder();
        table.append("Java ").append(Runtime.version()).append(", ")
                .append(System.getProperty("os.name")).append(", ")
                .append(MEASURED_ROUNDS).append(" starts for each tool\n\n");
        table.append("| Tool | Middle time | Fastest | Slowest | Files it brings | Their size |\n");
        table.append("|------|------------:|--------:|--------:|----------------:|-----------:|\n");
        StringBuilder allTimes = new StringBuilder("tool,start,milliseconds\n");
        for (Tool tool : tools) {
            for (int index = 0; index < tool.times.size(); index++) {
                allTimes.append(tool.folder).append(',').append(index + 1).append(',')
                        .append(tool.times.get(index)).append('\n');
            }
            List<Long> sorted = new ArrayList<>(tool.times);
            Collections.sort(sorted);
            long middle = Math.round((sorted.get(sorted.size() / 2 - 1) + sorted.get(sorted.size() / 2)) / 2.0);
            List<Path> libraries = tool.libraries();
            long bytes = 0;
            for (Path library : libraries) {
                bytes += Files.size(library);
            }
            table.append(String.format(Locale.ROOT, "| %s | %d ms | %d ms | %d ms | %d | %.1f MB |%n",
                    tool.name, middle, sorted.getFirst(), sorted.getLast(), libraries.size(), bytes / 1_000_000.0));
        }
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "result.md"), table);
        Files.writeString(Path.of("target", "all-times.csv"), allTimes);
        System.out.println(table);
        System.out.println(allTimes);
    }

    private static class Tool {

        private final String name;
        private final String folder;
        private final List<Long> times = new ArrayList<>();

        private Tool(String name, String folder) {
            this.name = name;
            this.folder = folder;
        }

        private List<Path> libraries() throws IOException {
            Path folderOfLibraries = Path.of(folder, "target", "libraries");
            if (!Files.isDirectory(folderOfLibraries)) {
                return List.of();
            }
            try (var files = Files.list(folderOfLibraries)) {
                return files.sorted().toList();
            }
        }

        private String classPath() throws IOException {
            StringBuilder path = new StringBuilder(Path.of(folder, "target", "classes").toString());
            for (Path library : libraries()) {
                path.append(File.pathSeparator).append(library);
            }
            return path.toString();
        }
    }
}
