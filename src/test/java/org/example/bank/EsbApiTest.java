package org.example.bank;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.aeonbits.owner.ConfigFactory;
import org.example.bank.dto.esb.ConnectionApplication;
import org.example.bank.dto.esb.ConnectionApplicationsResponse;
import org.example.bank.dto.esb.ConnectionApplicationConfirmations;
import org.example.bank.dto.esb.ConnectionApplicationDraftRequest;
import org.example.bank.dto.esb.CreateConnectionApplicationResponse;
import org.junit.jupiter.api.*;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class EsbApiTest {

    private static WireMockServer wireMockServer;
    private static ProjectConfig config;

    @BeforeAll
    public static void globalSetup() {
        config = ConfigFactory.create(ProjectConfig.class);

        if (config.isMockEnv()) {
            // Инициализация локального сервера WireMock с поддержкой динамического порта и шаблонизации ответов
            wireMockServer = new WireMockServer(com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig()
                    .dynamicPort()
                    .globalTemplating(true)
            );
            wireMockServer.start();
        }
    }

    @BeforeEach
    public void setUpEach() {
        if (config.isMockEnv()) {
            // Сброс состояния виртуального сервера перед каждым тестом для обеспечения изоляции сценариев
            wireMockServer.resetAll();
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
    @DisplayName("ИШД_7.1.1 Успешное получение списка заявлений организации через шину (GET)")
    public void testGetEsbConnectionApplicationsList() {
        // Подготовка эталонных данных ответа на основе спецификации esb-api.yaml
        ConnectionApplication application = new ConnectionApplication();
        application.setId("application-123");
        application.setNumber("1234");
        application.setDate("31.08.2026");
        application.setStatus("IN_REVIEW");

        ConnectionApplicationsResponse expectedResponse = new ConnectionApplicationsResponse();
        expectedResponse.setApplications(List.of(application));

        // Конфигурация заглушки WireMock для эндпоинта получения реестра заявлений
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение HTTP GET запроса через RestAssured и десериализация ответа в DTO-модель
        ConnectionApplicationsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationsResponse.class);

        // Верификация корректности полученных данных структуры ответа
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getApplications());
        assertEquals(1, actualResponse.getApplications().size());
        assertEquals("application-123", actualResponse.getApplications().get(0).getId());
        assertEquals("1234", actualResponse.getApplications().get(0).getNumber());
        assertEquals("IN_REVIEW", actualResponse.getApplications().get(0).getStatus());
    }

    @Test
    @DisplayName("ИШД_7.1.2 Успешная передача запроса на создание заявления во внутренний контур (POST)")
    public void testCreateEsbConnectionApplication() {
        // Формирование структуры обязательных подтверждений первого шага заявления
        ConnectionApplicationConfirmations esbConfirmations = new ConnectionApplicationConfirmations();
        esbConfirmations.setRulesAccepted(true);
        esbConfirmations.setBankRequirementsMet(true);
        esbConfirmations.setHasFpfAgreement(true);
        esbConfirmations.setHasConfidentialityAgreement(true);
        esbConfirmations.setIdentificationCompleted(true);
        esbConfirmations.setPersonalDataRequirementsMet(true);

        // Подготовка тела POST-запроса с перечнем идентификаторов подключаемых пользователей
        ConnectionApplicationDraftRequest requestBody = new ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-esb-111", "user-esb-222"));
        requestBody.setConfirmations(esbConfirmations);

        // Подготовка ожидаемого ответа с уникальным идентификатором созданного черновика заявления
        CreateConnectionApplicationResponse expectedResponse = new CreateConnectionApplicationResponse();
        expectedResponse.setApplicationId("esb-draft-id-777");

        // Конфигурация заглушки WireMock для эндпоинта создания заявления
        wireMockServer.stubFor(post(urlPathEqualTo("/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение HTTP POST запроса и передача JSON-тела через RestAssured
        CreateConnectionApplicationResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(CreateConnectionApplicationResponse.class);

        // Проверка возвращаемого значения applicationId на соответствие контракту интеграции
        assertNotNull(actualResponse);
        assertEquals("esb-draft-id-777", actualResponse.getApplicationId());
    }

    @Test
    @DisplayName("ИШД_7.1.3 НЕГАТИВНЫЙ КЕЙС: Симуляция недоступности внутреннего контура ВЭБ.РФ (503)")
    public void testGetEsbConnectionApplicationsServiceUnavailable() {
        // Конфигурация заглушки WireMock для возврата ошибки 503 Service Unavailable
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/connection-applications"))
                .willReturn(aResponse()
                        .withStatus(503)));

        // Выполнение запроса через RestAssured и верификация получения статус-кода 503
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/connection-applications")
                .then()
                .statusCode(503);
    }

}
