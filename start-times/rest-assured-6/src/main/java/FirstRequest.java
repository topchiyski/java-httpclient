import io.restassured.RestAssured;
import io.restassured.response.Response;

/**
 * Sends one GET request with REST Assured and prints the status code.
 */
public class FirstRequest {

    public static void main(String[] arguments) {
        Response response = RestAssured.given().get(arguments[0]);
        response.asString();
        System.out.println(response.statusCode());
    }
}
