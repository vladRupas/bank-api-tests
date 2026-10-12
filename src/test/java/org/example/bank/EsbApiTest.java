package org.example.bank;

import io.restassured.http.ContentType;
import org.example.bank.dto.esb.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class EsbApiTest extends BaseTest { // Добавили наследование
    // Блоки @BeforeAll, @BeforeEach, @AfterAll и объявление переменных wireMockServer/config УДАЛЕНЫ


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
        assertEquals("application-123", actualResponse.getApplications().getFirst().getId());
        assertEquals("1234", actualResponse.getApplications().getFirst().getNumber());
        assertEquals("IN_REVIEW", actualResponse.getApplications().getFirst().getStatus());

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

    @Test
    @DisplayName("ИШД_7.1.4 Успешное получение списка сотрудников без доступа к Платформе (GET)")
    public void testGetEsbConnectionEligibleUsers() {
        // Подготовка тестовых данных одного сотрудника на основе контракта ИШД
        org.example.bank.dto.esb.EligibleConnectionUser user = new org.example.bank.dto.esb.EligibleConnectionUser();
        user.setId("user-123");
        user.setRole("EMPLOYEE");
        user.setFullName("Петров Пётр Петрович");
        user.setPosition("Главный специалист");
        user.setPhone("+7 900 000-00-00");
        user.setEmail("user@example.com");

        // Формирование итогового объекта ответа
        org.example.bank.dto.esb.EligibleUsersResponse expectedResponse = new org.example.bank.dto.esb.EligibleUsersResponse();
        expectedResponse.setEligibleUsers(List.of(user));

        // Конфигурация заглушки WireMock для эндпоинта доступных пользователей
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/connection-eligible-users"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение запроса через RestAssured и десериализация ответа
        org.example.bank.dto.esb.EligibleUsersResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/connection-eligible-users")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.EligibleUsersResponse.class);

        // Верификация полей ответа на соответствие переданным в мок данным
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getEligibleUsers());
        assertEquals(1, actualResponse.getEligibleUsers().size());

        org.example.bank.dto.esb.EligibleConnectionUser actualUser = actualResponse.getEligibleUsers().getFirst();
        assertEquals("user-123", actualUser.getId());
        assertEquals("EMPLOYEE", actualUser.getRole());
        assertEquals("Петров Пётр Петрович", actualUser.getFullName());
        assertEquals("Главный специалист", actualUser.getPosition());
        assertEquals("+7 900 000-00-00", actualUser.getPhone());
        assertEquals("user@example.com", actualUser.getEmail());
    }

    @Test
    @DisplayName("ИШД_7.1.5 НЕГАТИВНЫЙ КЕЙС: Некорректный формат или отсутствие параметра partner (400)")
    public void testGetEsbConnectionEligibleUsersBadRequest() {
        // Конфигурация заглушки WireMock для симуляции ошибки 400 Bad Request
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/connection-eligible-users"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Выполнение запроса без query-параметра partner и верификация получения статус-кода 400
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/subparticipation/connection-eligible-users")
                .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("ИШД_7.1.6 Успешное получение детальных данных заявления из внутреннего контура (GET)")
    public void testGetEsbConnectionApplicationDetails() {
        String targetApplicationId = "application-123";

        // Формирование структуры сохранённых подтверждений заявления
        org.example.bank.dto.esb.ConnectionApplicationConfirmations esbConfirmations =
                new org.example.bank.dto.esb.ConnectionApplicationConfirmations();
        esbConfirmations.setRulesAccepted(true);
        esbConfirmations.setBankRequirementsMet(true);
        esbConfirmations.setHasFpfAgreement(true);
        esbConfirmations.setHasConfidentialityAgreement(true);
        esbConfirmations.setIdentificationCompleted(true);
        esbConfirmations.setPersonalDataRequirementsMet(true);

        // Формирование вложенных данных первого шага заявления
        org.example.bank.dto.esb.ConnectionApplicationData applicationData =
                new org.example.bank.dto.esb.ConnectionApplicationData();
        applicationData.setUserIds(List.of("user-esb-111"));
        applicationData.setConfirmations(esbConfirmations);

        // Подготовка эталонного объекта ответа с использованием строго типизированного StatusEnum
        org.example.bank.dto.esb.ConnectionApplicationDetailsResponse expectedResponse =
                new org.example.bank.dto.esb.ConnectionApplicationDetailsResponse();
        expectedResponse.setApplicationId(targetApplicationId);
        expectedResponse.setNumber("1234");
        expectedResponse.setDate("02.09.2026");
        expectedResponse.setStatus(org.example.bank.dto.esb.ConnectionApplicationDetailsResponse.StatusEnum.DRAFT);
        expectedResponse.setApplicationData(applicationData);

        // Конфигурация заглушки WireMock с подстановкой path-параметра applicationId
        wireMockServer.stubFor(get(urlEqualTo("/subparticipation/connection-applications/" + targetApplicationId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение HTTP GET запроса через RestAssured и десериализация ответа
        org.example.bank.dto.esb.ConnectionApplicationDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", targetApplicationId)
                .when()
                .get("/subparticipation/connection-applications/{applicationId}")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.ConnectionApplicationDetailsResponse.class);

        // Поля верификации структуры полученного черновика заявления
        assertNotNull(actualResponse);
        assertEquals(targetApplicationId, actualResponse.getApplicationId());
        assertEquals("1234", actualResponse.getNumber());
        assertEquals("02.09.2026", actualResponse.getDate());
        // ИСПРАВЛЕНО: Проверка значения через сгенерированный Enum
        assertEquals(org.example.bank.dto.esb.ConnectionApplicationDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());

        assertNotNull(actualResponse.getApplicationData());
        assertEquals(1, actualResponse.getApplicationData().getUserIds().size());
        assertEquals("user-esb-111", actualResponse.getApplicationData().getUserIds().getFirst());

        org.example.bank.dto.esb.ConnectionApplicationConfirmations actualConfirmations =
                actualResponse.getApplicationData().getConfirmations();
        assertNotNull(actualConfirmations);
        // Используем стандартный assertEquals для булевых значений (совместимо со всеми импортами Assertions)
        assertEquals(true, actualConfirmations.getRulesAccepted());
        assertEquals(true, actualConfirmations.getBankRequirementsMet());
    }

    @Test
    @DisplayName("ИШД_7.1.7 НЕГАТИВНЫЙ КЕЙС: Заявление во внутреннем контуре не найдено (404)")
    public void testGetEsbConnectionApplicationDetailsNotFound() {
        String nonExistentApplicationId = "application-not-found-999";

        // Конфигурация заглушки WireMock для симуляции ошибки 404 Not Found
        wireMockServer.stubFor(get(urlEqualTo("/subparticipation/connection-applications/" + nonExistentApplicationId))
                .willReturn(aResponse()
                        .withStatus(404)));

        // Выполнение запроса с несуществующим ID и верификация получения статус-кода 404
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", nonExistentApplicationId)
                .when()
                .get("/subparticipation/connection-applications/{applicationId}")
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("ИШД_7.1.8 Успешное обновление данных существующего черновика заявления (PUT)")
    public void testUpdateEsbConnectionApplication() {
        String targetApplicationId = "application-123";

        // Формирование изменённой структуры подтверждений черновика заявления
        org.example.bank.dto.esb.ConnectionApplicationConfirmations esbConfirmations =
                new org.example.bank.dto.esb.ConnectionApplicationConfirmations();
        esbConfirmations.setRulesAccepted(true);
        esbConfirmations.setBankRequirementsMet(true);
        esbConfirmations.setHasFpfAgreement(true);
        esbConfirmations.setHasConfidentialityAgreement(true);
        esbConfirmations.setIdentificationCompleted(true);
        esbConfirmations.setPersonalDataRequirementsMet(true);

        // Подготовка изменённого тела запроса с обновлённым списком пользователей
        org.example.bank.dto.esb.ConnectionApplicationDraftRequest requestBody =
                new org.example.bank.dto.esb.ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-esb-updated-333"));
        requestBody.setConfirmations(esbConfirmations);

        // Конфигурация заглушки WireMock для PUT-запроса (возвращает статус 200 без тела)
        wireMockServer.stubFor(put(urlEqualTo("/subparticipation/connection-applications/" + targetApplicationId))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Выполнение HTTP PUT запроса через RestAssured и верификация статус-кода 200
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", targetApplicationId)
                .body(requestBody)
                .when()
                .put("/subparticipation/connection-applications/{applicationId}")
                .then()
                .statusCode(200);
    }

    @Test
    @DisplayName("ИШД_7.1.9 НЕГАТИВНЫЙ КЕЙС: Попытка изменения заявления в недопустимом статусе (409)")
    public void testUpdateEsbConnectionApplicationConflict() {
        String targetApplicationId = "application-locked-555";

        // Формирование структуры обязательных подтверждений черновика заявления
        org.example.bank.dto.esb.ConnectionApplicationConfirmations esbConfirmations =
                new org.example.bank.dto.esb.ConnectionApplicationConfirmations();
        esbConfirmations.setRulesAccepted(true);
        esbConfirmations.setBankRequirementsMet(true);
        esbConfirmations.setHasFpfAgreement(true);
        esbConfirmations.setHasConfidentialityAgreement(true);
        esbConfirmations.setIdentificationCompleted(true);
        esbConfirmations.setPersonalDataRequirementsMet(true);

        // Подготовка тела запроса для отправки
        org.example.bank.dto.esb.ConnectionApplicationDraftRequest requestBody =
                new org.example.bank.dto.esb.ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-esb-111"));
        requestBody.setConfirmations(esbConfirmations);

        // Конфигурация заглушки WireMock для симуляции бизнес-конфликта 409 Conflict
        wireMockServer.stubFor(put(urlEqualTo("/subparticipation/connection-applications/" + targetApplicationId))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Отправка PUT-запроса через RestAssured и верификация получения статус-кода 409
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", targetApplicationId)
                .body(requestBody)
                .when()
                .put("/subparticipation/connection-applications/{applicationId}")
                .then()
                .statusCode(409);
    }

    @Test
    @DisplayName("ИШД_7.1.10 Успешное изменение статуса заявления на SUBMITTED (PUT)")
    public void testUpdateEsbConnectionApplicationStatus() {
        String targetApplicationId = "application-123";

        // Формирование тела запроса для обновления статуса на SUBMITTED
        org.example.bank.dto.esb.ConnectionApplicationStatusUpdateRequest requestBody =
                new org.example.bank.dto.esb.ConnectionApplicationStatusUpdateRequest();
        requestBody.setStatus(org.example.bank.dto.esb.ConnectionApplicationStatusUpdateRequest.StatusEnum.SUBMITTED);

        // Конфигурация заглушки WireMock (возвращает статус 200 без тела ответа)
        wireMockServer.stubFor(put(urlEqualTo("/subparticipation/connection-applications/" + targetApplicationId + "/status"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Отправка PUT-запроса через RestAssured и верификация получения код-статуса 200
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", targetApplicationId)
                .body(requestBody)
                .when()
                .put("/subparticipation/connection-applications/{applicationId}/status")
                .then()
                .statusCode(200);
    }

    @Test
    @DisplayName("ИШД_7.1.11 Успешная передача запроса на отзыв заявления во внутренний контур (POST)")
    public void testWithdrawEsbConnectionApplication() {
        String targetApplicationId = "application-123";

        // Конфигурация заглушки WireMock для POST-запроса отзыва (возвращает статус 200 без тела)
        wireMockServer.stubFor(post(urlEqualTo("/subparticipation/connection-applications/" + targetApplicationId + "/withdraw"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Выполнение HTTP POST запроса через RestAssured и верификация код-статуса 200
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", targetApplicationId)
                .when()
                .post("/subparticipation/connection-applications/{applicationId}/withdraw")
                .then()
                .statusCode(200);
    }

    @Test
    @DisplayName("ИШД_7.1.12 Успешная передача запроса на выполнение предусловий во внутренний контур (POST)")
    public void testCreateEsbPrerequisiteRequest() {
        // 1. Формирование тела POST-запроса на выполнение предусловий
        org.example.bank.dto.esb.PrerequisiteRequest requestBody = new org.example.bank.dto.esb.PrerequisiteRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setPrerequisiteCodes(List.of(org.example.bank.dto.esb.PrerequisiteCode.KYC));

        // 2. Подготовка эталонного объекта ответа со статусами предусловий после запроса
        org.example.bank.dto.esb.Prerequisite prerequisite = new org.example.bank.dto.esb.Prerequisite();
        prerequisite.setCode(org.example.bank.dto.esb.Prerequisite.CodeEnum.KYC);
        prerequisite.setStatus(org.example.bank.dto.esb.Prerequisite.StatusEnum.REQUEST_SENT);

        org.example.bank.dto.esb.PrerequisitesResponse expectedResponse = new org.example.bank.dto.esb.PrerequisitesResponse();
        expectedResponse.setPrerequisites(List.of(prerequisite));

        // 3. Конфигурация заглушки WireMock для эндпоинта предусловий
        wireMockServer.stubFor(post(urlPathEqualTo("/subparticipation/prerequisite-requests"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // 4. Выполнение HTTP POST запроса через RestAssured и десериализация ответа
        org.example.bank.dto.esb.PrerequisitesResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/subparticipation/prerequisite-requests")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.PrerequisitesResponse.class);

        // 5. Верификация возвращаемых статусов предусловий
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getPrerequisites());
        assertEquals(1, actualResponse.getPrerequisites().size());
        assertEquals(org.example.bank.dto.esb.Prerequisite.CodeEnum.KYC, actualResponse.getPrerequisites().getFirst().getCode());
        assertEquals(org.example.bank.dto.esb.Prerequisite.StatusEnum.REQUEST_SENT, actualResponse.getPrerequisites().getFirst().getStatus());
    }

}
