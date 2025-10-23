package cases;

import base.TestBase;
import helpers.MockServerHelper;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class CartOfferEdgeCasesTests extends TestBase {

    @Test
    public void percent_offer_flatx_percent_10_from_200_to_180() {
        int R = 20001, U = 11;
        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        // create percent offer (accepts FLATXPERCENT or FLATX%)
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":10,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        float got = given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":200,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer").then().statusCode(200)
                .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(180.0f);
    }

    @Test
    public void best_of_multiple_offers_choose_max_savings() {
        int R = 20002, U = 12;
        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        // two offers: flat 5 and 10% -> best should be 10% on 200 = 180
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATX","offer_value":5,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":10,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        float got = given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":200,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer").then().statusCode(200)
                .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(180.0f);
    }

    @Test
    public void segment_mismatch_no_change() {
        int R = 20003, U = 13;
        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p2"); // user is p2

        // offer only for p1
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATX","offer_value":30,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        float got = given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":200,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer").then().statusCode(200)
                .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(200.0f);
    }

    @Test
    public void lower_bound_flat_discount_cannot_go_below_zero() {
        int R = 20004, U = 14;
        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        float got = given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":8,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer").then().statusCode(200)
                .extract().jsonPath().getFloat("cart_value");

        assertThat(got).isEqualTo(0.0f);
    }

    @Test
    public void upstream_failure_user_segment_500_returns_503() {
        int R = 20005, U = 15;
        MockServerHelper.reset(MOCK_BASE);

        // make the segment API fail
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
        io.restassured.RestAssured.given().baseUri(MOCK_BASE)
                .contentType("application/json").body(expectation)
                .when().put("/mockserver/expectation").then().statusCode(org.hamcrest.Matchers.anyOf(org.hamcrest.Matchers.is(201), org.hamcrest.Matchers.is(202)));

        // create any offer that would apply if segment were known
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATX","offer_value":10,"customer_segment":["p1","p2","p3"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(200);

        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":200,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer")
                .then().statusCode(503);
    }

    @Test
    public void validation_bad_payload_returns_400() {
        int R = 20006, U = 16;
        MockServerHelper.reset(MOCK_BASE);
        MockServerHelper.mockUserSegment(MOCK_BASE, U, "p1");

        // negative offer_value
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATX","offer_value":-5,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(400);

        // percent > 100
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"restaurant_id":%d,"offer_type":"FLATXPERCENT","offer_value":120,"customer_segment":["p1"]}
        """.formatted(R)).when().post("/api/v1/offer").then().statusCode(400);

        // missing field
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"offer_type":"FLATX","offer_value":10,"customer_segment":["p1"]}
        """).when().post("/api/v1/offer").then().statusCode(400);

        // negative cart_value
        given().baseUri(APP_BASE).contentType(ContentType.JSON).body("""
            {"cart_value":-1,"user_id":%d,"restaurant_id":%d}
        """.formatted(U,R)).when().post("/api/v1/cart/apply_offer").then().statusCode(400);
    }

    @Test
    public void offer_rejects_non_json_payload_415() {
        given().baseUri(APP_BASE)
                .contentType("text/plain")
                .body("not json")
                .when().post("/api/v1/offer")
                .then().statusCode(415);
    }

    @Test
    public void apply_offer_malformed_json_400() {
        String broken = "{\"cart_value\":200,\"user_id\":1,\"restaurant_id\":1"; // missing closing }
        given().baseUri(APP_BASE)
                .contentType(ContentType.JSON)
                .body(broken)
                .when().post("/api/v1/cart/apply_offer")
                .then().statusCode(400);
    }
}
