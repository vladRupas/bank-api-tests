package org.example.bank;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.aeonbits.owner.ConfigFactory;
import org.example.bank.dto.*; // Импортируем все DTO
import org.junit.jupiter.api.*;

import java.util.Collections;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

public class BankApiTest {

    private static WireMockServer wireMockServer;
    private static ProjectConfig config;

    @BeforeAll
    public static void globalSetup() {
        config = ConfigFactory.create(ProjectConfig.class);

        if (config.isMockEnv()) {
            // ПУНКТ ИЗ ЧЕК-ЛИСТА: Включаем динамический случайный порт вместо жесткого 8080!
            wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
            wireMockServer.start();
        }
    }

    @BeforeEach
    public void setUpEach() {
        if (config.isMockEnv()) {
            // ПУНКТ ИЗ ЧЕК-ЛИСТА: Полная изоляция! Сбрасываем все заглушки перед каждым тестом
            wireMockServer.resetAll();

            // Динамически подставляем в RestAssured тот порт, который сейчас выбрал WireMock
            RestAssured.baseURI = "http://localhost:" + wireMockServer.port();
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
    @DisplayName("7.2.3.1 Успешное получение контекста платформы (GET)")
    public void testGetAccessContextWithMock() {
        AccessContextResponse mockResponseData = new AccessContextResponse();
        mockResponseData.setScenario(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED);
        mockResponseData.setPrerequisites(Collections.emptyList());

        wireMockServer.stubFor(get(urlEqualTo("/api/subparticipation/access-context"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(mockResponseData))));

        AccessContextResponse response = given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/access-context")
                .then()
                .statusCode(200)
                .extract()
                .as(AccessContextResponse.class);

        assertNotNull(response);
        assertEquals(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED, response.getScenario());
    }

    @Test
    @DisplayName("7.2.3.3 Успешное создание нового заявления (POST)")
    public void testCreateConnectionApplication() {
        ApplicationConfirmations confirmations = new ApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ApplicationSaveRequest requestBody = new ApplicationSaveRequest();
        requestBody.setUserIds(List.of("user-id-111", "user-id-222"));
        requestBody.setConfirmations(confirmations);

        ApplicationCreateResponse expectedResponse = new ApplicationCreateResponse();
        expectedResponse.setApplicationId("generated-draft-id-999");

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        ApplicationCreateResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(ApplicationCreateResponse.class);

        assertNotNull(actualResponse);
        assertEquals("generated-draft-id-999", actualResponse.getApplicationId());
    }

    @Test
    @DisplayName("7.5.2.1 Успешное получение списка проектов организации (GET)")
    public void testGetProjectsList() {
        ProjectRegistryItem project1 = new ProjectRegistryItem();
        project1.setId("proj-aaa-111");
        project1.setName("Модернизация инфраструктуры водоснабжения");
        project1.setStatus(ProjectRegistryItem.StatusEnum.AVAILABLE);
        project1.setDescription("Проект по обновлению очистных сооружений");

        ProjectsListResponse expectedResponse = new ProjectsListResponse();
        expectedResponse.setProjects(List.of(project1));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/projects"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        ProjectsListResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/projects")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectsListResponse.class);

        assertNotNull(actualResponse);
        assertEquals(1, actualResponse.getProjects().size());
    }

    @Test
    @DisplayName("НЕГАТИВНЫЙ КЕЙС: Симуляция 500 ошибки сервера банка")
    public void testGetProjectsListInternalServerError() {
        // ПУНКТ ИЗ ЧЕК-ЛИСТА: Всего одной строчкой заставляем мок вернуть ошибку 500 Internal Server Error
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/projects"))
                .willReturn(aResponse()
                        .withStatus(500))); // Сервер сломался!

        // RestAssured отправляет запрос и обязан зафиксировать падение сервера статусом 500
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/projects")
                .then()
                .statusCode(500); // Проверяем, что тест корректно обрабатывает падение бэкенда!
    }
}
