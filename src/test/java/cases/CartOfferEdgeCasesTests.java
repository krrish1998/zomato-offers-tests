package cases;

import base.TestBase;
import helpers.MockServerHelper;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CartOfferEdgeCasesTests extends TestBase {

    @Test(priority = 1)
    public void flatx_percent_10_offer_from_200_to_180() {
        int R = 20001;
        int U = 11;

        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":10,"customer_segment":["p1"]}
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

        assertThat(got).isEqualTo(180.0f);
    }

    @Test(priority = 2)
    public void best_of_multiple_offers_choose_max_savings() {
        int R = 20002;
        int U = 12;

        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":5,"customer_segment":["p1"]}
                        """.formatted(R))
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(200);

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":10,"customer_segment":["p1"]}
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

        assertThat(got).isEqualTo(180.0f);
    }

    @Test(priority = 3)
    public void segment_mismatch_no_change() {
        int R = 20003;
        int U = 13;

        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p2");

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":30,"customer_segment":["p1"]}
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

        assertThat(got).isEqualTo(200.0f);
    }

    @Test(priority = 4)
    public void lower_bound_flat_discount_cannot_go_below_zero() {
        int R = 20004;
        int U = 14;

        MockServerHelper.reset(MOCK_BASE);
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
                                {"cart_value":8,"user_id":%d,"restaurant_id":%d}
                                """.formatted(U, R))
                        .when()
                        .post("/api/v1/cart/apply_offer")
                        .then()
                        .statusCode(200)
                        .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(0.0f);
    }

    @Test(priority = 5)
    public void upstream_failure_user_segment_500_returns_503() {
        int R = 20005;
        int U = 15;

        MockServerHelper.reset(MOCK_BASE);

        String expectation = """
                {
                  "httpRequest": {
                    "method":"GET",
                    "path":"/api/v1/user_segment",
                    "queryStringParameters":{"user_id":["%d"]}
                  },
                  "httpResponse": { "statusCode": 500 }
                }
                """.formatted(U);

        given()
                .baseUri(MOCK_BASE)
                .contentType("application/json")
                .body(expectation)
                .when()
                .put("/mockserver/expectation")
                .then()
                .statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(201),
                        org.hamcrest.Matchers.is(202)));

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1","p2","p3"]}
                        """.formatted(R))
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(200);

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"cart_value":200,"user_id":%d,"restaurant_id":%d}
                        """.formatted(U, R))
                .when()
                .post("/api/v1/cart/apply_offer")
                .then()
                .statusCode(503);
    }

    @Test(priority = 6)
    public void validation_bad_payload_returns_400() {
        int R = 20006;
        int U = 16;

        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATX","offer_value":-5,"customer_segment":["p1"]}
                        """.formatted(R))
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(400);

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":120,"customer_segment":["p1"]}
                        """.formatted(R))
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(400);

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
                        """)
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(400);

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body("""
                        {"cart_value":-1,"user_id":%d,"restaurant_id":%d}
                        """.formatted(U, R))
                .when()
                .post("/api/v1/cart/apply_offer")
                .then()
                .statusCode(400);
    }

    @Test(priority = 7)
    public void offer_rejects_non_json_payload_415() {
        given()
                .baseUri(APP_BASE)
                .contentType("text/plain")
                .body("not json")
                .when()
                .post("/api/v1/offer")
                .then()
                .statusCode(415);
    }

    @Test(priority = 8)
    public void apply_offer_malformed_json_400() {
        String broken = "{\"cart_value\":200,\"user_id\":1,\"restaurant_id\":1"; // missing closing }

        given()
                .baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body(broken)
                .when()
                .post("/api/v1/cart/apply_offer")
                .then()
                .statusCode(400);
    }
}
