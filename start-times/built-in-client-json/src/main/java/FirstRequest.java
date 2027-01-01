import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Sends one GET request with Java's built-in HTTP client and checks the status code and one JSON value with Jackson.
 */
public class FirstRequest {

    public static void main(String[] arguments) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(arguments[0])).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String message = new ObjectMapper().readTree(response.body()).get("message").asText();
        if (response.statusCode() != 200 || !"hello".equals(message)) {
            throw new AssertionError("Unexpected answer: " + response.statusCode() + " " + message);
        }
        System.out.println(200);
    }
}
