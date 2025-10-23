package base;

import io.restassured.RestAssured;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import helpers.MockServerHelper;

public class TestBase {
    protected String APP_BASE;
    protected String MOCK_BASE;

    @BeforeClass(alwaysRun = true)
    public void globalSetup() {
        APP_BASE = System.getProperty("app.base", "http://localhost:8080");
        MOCK_BASE = System.getProperty("mock.base", "http://localhost:1080");
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @BeforeMethod(alwaysRun = true)
    public void resetMocks() {
        MockServerHelper.reset(MOCK_BASE);
    }
}
