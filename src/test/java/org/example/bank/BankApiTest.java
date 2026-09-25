package org.example.bank;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.aeonbits.owner.ConfigFactory;
import org.example.bank.dto.AccessContextResponse; // Наш сгенерированный DTO
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class BankApiTest {

    private static WireMockServer wireMockServer;

    @BeforeAll
    public static void setup() {
        ProjectConfig config = ConfigFactory.create(ProjectConfig.class);

        if (config.isMockEnv()) {
            wireMockServer = new WireMockServer(8080);
            wireMockServer.start();

            RestAssured.baseURI = config.baseUrl();

            // 1. Создаем тестовые данные как обычный Java-объект
            AccessContextResponse mockResponseData = new AccessContextResponse();
            mockResponseData.setScenario(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED);
            mockResponseData.setPrerequisites(Collections.emptyList());

            // 2. Утилита WireMock переводит объект в JSON-строку
            wireMockServer.stubFor(get(urlEqualTo("/access-context"))
                    .willReturn(aResponse()
                            .withStatus(200)
                            .withHeader("Content-Type", "application/json")
                            .withBody(com.github.tomakehurst.wiremock.common.Json.write(mockResponseData))));
        } else {
            RestAssured.baseURI = config.bankUrl();
        }
    }

    @AfterAll
    public static void teardown() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @Test
    public void testGetAccessContextWithMock() {
        AccessContextResponse response = given()
                .contentType(ContentType.JSON)
                .when()
                .get("/access-context")
                .then()
                .statusCode(200)
                .extract()
                .as(AccessContextResponse.class);

        // 1. Проверяем, что ответ вообще пришел
        assertNotNull(response, "Мок-ответ не должен быть пустым!");

        // 2. Проверяем, что поле scenario равно именно PREREQUISITES_REQUIRED
        assertEquals(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED, response.getScenario(),
                "Сценарий в ответе не совпадает с ожидаемым!");

        // 3. Надежно проверяем, что список prerequisites пустой и не null
        assertEquals(Collections.emptyList(), response.getPrerequisites(),
                "Список предварительных условий должен быть пустым!");
    }
}
