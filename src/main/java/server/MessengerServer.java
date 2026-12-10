package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import messenger.Alice;
import messenger.Bob;
import messenger.Eva;
import rsa.ModPowTrace;
import rsa.PublicKey;
import rsa.SimpleRsa;
import rsa.TextCodec;

import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Starts the RSA Secret Messenger on http://localhost:8080
 *
 * The browser (web/) only draws things. Every RSA calculation happens here in Java:
 * the browser sends a request, Alice, Bob or Eva do the work, and the answer goes back as JSON.
 */
public class MessengerServer {

    private static final int PORT = 8080;
    private static final Path WEB_FOLDER = Path.of("web").toAbsolutePath().normalize();

    // One Alice, one Bob and one Eva for the whole simulation
    private final Alice alice = new Alice();
    private final Bob bob = new Bob();
    private final Eva eva = new Eva();

    public static void main(String[] args) throws IOException {
        new MessengerServer().start();
    }

    private void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);

        api(server, "/api/keys", this::bobGeneratesKeys);
        api(server, "/api/encrypt", this::aliceEncrypts);
        api(server, "/api/decrypt", this::bobDecrypts);
        api(server, "/api/decrypt-wrong-key", this::bobUsesWrongKey);
        api(server, "/api/crack", this::evaCracks);
        api(server, "/api/trace", this::traceModPow);
        server.createContext("/", this::serveFile);

        server.start();
        System.out.println("RSA Secret Messenger is running on http://localhost:" + PORT + "  (stop with Ctrl+C)");
        openBrowser();
    }

    // ===================== The API: one method per action in the UI =====================

    private Object bobGeneratesKeys(Map<String, String> input) {
        SimpleRsa keys = bob.generateKeys(number(input, "p"), number(input, "q"), number(input, "e"));
        return Json.object(
                "p", keys.getP(), "q", keys.getQ(), "n", keys.getN(),
                "phi", keys.getPhi(), "e", keys.getE(), "d", keys.getD());
    }

    private Object aliceEncrypts(Map<String, String> input) {
        String message = input.getOrDefault("message", "");
        PublicKey bobsPublicKey = bob.publicKey(); // Bob sends ONLY his public key to Alice
        long[] cipher = alice.encrypt(message, bobsPublicKey);
        return Json.object("numbers", TextCodec.toNumbers(message), "cipher", cipher);
    }

    private Object bobDecrypts(Map<String, String> input) {
        long[] numbers = bob.decrypt(numbers(input, "cipher"));
        return Json.object("numbers", numbers, "message", TextCodec.toText(numbers));
    }

    private Object bobUsesWrongKey(Map<String, String> input) {
        long[] numbers = bob.decryptWithWrongKey(numbers(input, "cipher"), number(input, "d"));
        return Json.object("numbers", numbers, "message", TextCodec.toText(numbers));
    }

    private Object evaCracks(Map<String, String> input) {
        // Eva only gets what travels on the network: Bob's public key and the cipher
        Eva.CrackResult result = eva.crack(bob.publicKey(), numbers(input, "cipher"));
        return Json.object(
                "p", result.p(), "q", result.q(), "phi", result.phi(), "d", result.d(),
                "attempts", result.attempts(),
                "numbers", result.numbers(), "message", TextCodec.toText(result.numbers()));
    }

    private Object traceModPow(Map<String, String> input) {
        List<ModPowTrace.Step> steps = ModPowTrace.trace(
                number(input, "base"), number(input, "exponent"), number(input, "modulus"));
        return steps.stream()
                .map(step -> Json.object(
                        "exponent", step.exponent(), "base", step.base(),
                        "result", step.result(), "explanation", step.explanation()))
                .toList();
    }

    // ===================== HTTP plumbing =====================

    /** Registers an API path. Errors from the RSA code become a 400 answer with a readable message. */
    private void api(HttpServer server, String path, Function<Map<String, String>, Object> action) {
        server.createContext(path, exchange -> {
            try {
                Object answer = action.apply(readForm(exchange));
                send(exchange, 200, "application/json", Json.write(answer));
            } catch (IllegalArgumentException | IllegalStateException error) {
                send(exchange, 400, "application/json", Json.write(Json.object("error", error.getMessage())));
            } catch (RuntimeException error) {
                error.printStackTrace();
                send(exchange, 500, "application/json", Json.write(Json.object("error", error.toString())));
            }
        });
    }

    /** Reads a form body like "p=61&q=53&e=17" into a map. */
    private static Map<String, String> readForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> form = new HashMap<>();
        for (String pair : body.split("&")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                form.put(URLDecoder.decode(pair.substring(0, equals), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8));
            }
        }
        return form;
    }

    private static long number(Map<String, String> input, String name) {
        try {
            return Long.parseLong(input.getOrDefault(name, "").trim());
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException(name + " must be a whole number.");
        }
    }

    /** "2790,1307,..." -> [2790, 1307, ...] */
    private static long[] numbers(Map<String, String> input, String name) {
        String text = input.getOrDefault(name, "").trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("There is no " + name + " to work with yet.");
        }
        try {
            String[] parts = text.split(",");
            long[] numbers = new long[parts.length];
            for (int i = 0; i < parts.length; i++) {
                numbers[i] = Long.parseLong(parts[i].trim());
            }
            return numbers;
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException(name + " must be whole numbers separated by commas.");
        }
    }

    /** Sends index.html, style.css and app.js from the web folder. */
    private void serveFile(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        Path file = WEB_FOLDER.resolve(path.equals("/") ? "index.html" : path.substring(1)).normalize();

        if (!file.startsWith(WEB_FOLDER) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain", "Not found");
            return;
        }
        send(exchange, 200, contentType(file), Files.readAllBytes(file));
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString();
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        send(exchange, status, contentType + (contentType.contains("charset") ? "" : "; charset=utf-8"),
                body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static void openBrowser() {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create("http://localhost:" + PORT));
            }
        } catch (IOException | UnsupportedOperationException ignored) {
            // No browser available: the URL is printed in the console instead
        }
    }
}
