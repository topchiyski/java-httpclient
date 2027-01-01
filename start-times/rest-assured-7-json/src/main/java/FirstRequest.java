import io.restassured.RestAssured;

import static org.hamcrest.Matchers.equalTo;

/**
 * Sends one GET request with REST Assured and checks the status code and one JSON value, as most tests do.
 */
public class FirstRequest {

    public static void main(String[] arguments) {
        RestAssured.given().get(arguments[0]).then().statusCode(200).body("message", equalTo("hello"));
        System.out.println(200);
    }
}
