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
        int R = 10001; // unique restaurant per test
        int U = 1;

        // 1) Mock user segment
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        // 2) Create offer
        String offerJson = """
        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
        """.formatted(R);

        given().baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body(offerJson)
                .when().post("/api/v1/offer")
                .then().statusCode(200);

        // 3) Apply offer and assert final cart_value
        String applyJson = """
        {"cart_value":200,"user_id":%d,"restaurant_id":%d}
        """.formatted(U, R);

        float got = given().baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body(applyJson)
                .when().post("/api/v1/cart/apply_offer")
                .then().statusCode(200)
                .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(190.0f);
    }
}
