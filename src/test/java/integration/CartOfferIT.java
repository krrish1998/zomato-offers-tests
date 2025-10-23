package integration;

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CartOfferIT {

    @Test
    public void checkFlatXForOneSegment() {
        var body = """
      {"restaurant_id":9001,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
    """;

        int status =
                given().baseUri(System.getProperty("app.base", "http://localhost:8080"))
                        .contentType(ContentType.JSON)
                        .body(body)
                        .when()
                        .post("/api/v1/offer")
                        .then()
                        .extract().statusCode();

        assertThat(status)
                .as("Expected offer to be added successfully")
                .isEqualTo(200);
    }
}
