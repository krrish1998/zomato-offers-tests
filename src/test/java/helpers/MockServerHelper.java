package helpers;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

public class MockServerHelper {

    public static void reset(String mockBase) {
        given().baseUri(mockBase)
                .when().put("/mockserver/reset")
                .then().statusCode(anyOf(is(200), is(202)));
    }

    public static void mockUserSegment(String mockBase, int userId, String segment) {
        String body = """
        {
          "httpRequest": {
            "method":"GET",
            "path":"/api/v1/user_segment",
            "queryStringParameters":{"user_id":["%d"]}
          },
          "httpResponse": {
            "statusCode":200,
            "headers":[{"name":"Content-Type","values":["application/json"]}],
            "body":"{\\"segment\\":\\"%s\\"}"
          }
        }
        """.formatted(userId, segment);

        given().baseUri(mockBase)
                .contentType("application/json")
                .body(body)
                .when().put("/mockserver/expectation")
                .then().statusCode(anyOf(is(201), is(202)));
    }
}
