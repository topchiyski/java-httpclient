import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Sends one GET request with OkHttp and prints the status code.
 */
public class FirstRequest {

    public static void main(String[] arguments) throws Exception {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(arguments[0]).build();
        try (Response response = client.newCall(request).execute()) {
            response.body().string();
            System.out.println(response.code());
        }
    }
}
