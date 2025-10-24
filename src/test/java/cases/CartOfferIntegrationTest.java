package cases;

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;

public class CartOfferIntegrationTest {

    @Test
    public void check_flatx_offer_for_one_segment() {
        given()
                .baseUri(System.getProperty("app.base", "http://localhost:8080"))
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":9001,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
                        """)
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(200);
    }
}
