package cases;

import base.TestBase;
import helpers.MockServerHelper;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CartHappyPathTests extends TestBase {

    @Test
    public void flatX_for_p1_from_200_to_190() {
        int R = 10001;
        int U = 1;

        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
                        """.formatted(R))
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(200);

        float got =
                given()
                        .baseUri(APP_BASE)
                        .contentType(ContentType.JSON)
                        .body("""
                                {"cart_value":200,"user_id":%d,"restaurant_id":%d}
                                """.formatted(U, R))
                        .when()
                        .post("/api/v1/cart/apply_offer")
                        .then()
                        .statusCode(200)
                        .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(190.0f);
    }
}
