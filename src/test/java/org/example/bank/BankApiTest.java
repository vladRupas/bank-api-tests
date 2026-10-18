package org.example.bank;

import io.restassured.http.ContentType;
import org.example.bank.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class BankApiTest extends BaseTest { // Добавили наследование
    // Блоки @BeforeAll, @BeforeEach, @AfterAll и объявление переменных wireMockServer/config УДАЛЕНЫ

    @Test
    @DisplayName("ЧТЗ_7.2.3.1 Успешное получение контекста платформы и стартового сценария (GET)")
    public void testGetAccessContextWithMock() {
        // Arrange: подготовка тестовых данных ответа контракта
        AccessContextResponse mockResponseData = new AccessContextResponse();
        mockResponseData.setScenario(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED);
        mockResponseData.setPrerequisites(Collections.emptyList());

        wireMockServer.stubFor(get(urlEqualTo("/api/subparticipation/access-context"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(mockResponseData))));

        // Act: выполнение HTTP GET запроса через RestAssured
        AccessContextResponse response = given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/access-context")
                .then()
                .statusCode(200)
                .extract()
                .as(AccessContextResponse.class);

        // Assert: верификация структуры ответа контекста
        assertNotNull(response);
        assertEquals(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED, response.getScenario());
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.1 НЕГАТИВНЫЙ КЕЙС: Симуляция недоступности интеграционной шины ИШД при получении контекста (503)")
    public void testGetAccessContextServiceUnavailable() {
        // Arrange: конфигурация виртуального сервера для эмуляции ошибки 503 Service Unavailable
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/access-context"))
                .willReturn(aResponse()
                        .withStatus(503)));

        // Act: выполнение HTTP GET запроса через RestAssured
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/access-context")
                .then()
                // Assert: верификация статус-кода ошибки ИШД
                .statusCode(503);
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.3 Успешное получение реестра заявлений организации (GET)")
    public void testGetConnectionApplicationsRegistry() {
        // Arrange: подготовка тестовых данных реестра заявлений организации
        ConnectionApplication application = new ConnectionApplication();
        application.setId("application-123");
        application.setNumber("1234");
        application.setDate("31.08.2026");
        application.setStatus("IN_REVIEW");

        ConnectionApplicationsResponse expectedResponse = new ConnectionApplicationsResponse();
        expectedResponse.setCanCreateApplication(false);
        expectedResponse.setApplications(List.of(application));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса через RestAssured
        ConnectionApplicationsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationsResponse.class);

        // Assert: проверка структуры реестра с использованием методов коллекций Java 21
        assertNotNull(actualResponse);
        assertEquals(false, actualResponse.getCanCreateApplication());
        assertNotNull(actualResponse.getApplications());
        assertEquals(1, actualResponse.getApplications().size());

        ConnectionApplication actualApp = actualResponse.getApplications().getFirst();
        assertEquals("application-123", actualApp.getId());
        assertEquals("1234", actualApp.getNumber());
        assertEquals("31.08.2026", actualApp.getDate());
        assertEquals("IN_REVIEW", actualApp.getStatus());
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.3 НЕГАТИВНЫЙ КЕЙС: Отсутствие обязательного параметра partner при запросе реестра заявлений (400)")
    public void testGetConnectionApplicationsBadRequest() {
        // Arrange: конфигурация виртуального сервера WireMock на возврат ошибки 400 Bad Request
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: выполнение HTTP GET запроса без передачи query-параметра partner
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/connection-applications")
                .then()
                // Assert: проверка получения статус-кода 400 от виртуального сервера
                .statusCode(400);
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.5 Успешное направление запроса на выполнение предусловий (POST)")
    public void testCreatePrerequisiteRequestSuccess() {
        // Arrange: подготовка структуры полей и тела запроса согласно OpenAPI схеме PrerequisiteRequest
        PrerequisiteRequest requestBody = new PrerequisiteRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setPrerequisiteCodes(List.of(PrerequisiteCode.FPF, PrerequisiteCode.KYC));

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/prerequisite-requests"))
                .willReturn(aResponse()
                        .withStatus(204)));

        // Act: выполнение HTTP POST запроса через спецификацию RestAssured
        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/subparticipation/prerequisite-requests")
                .then()
                // Assert: верификация успешного статус-кода безрискового ответа 204 No Content
                .statusCode(204);
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.5 НЕГАТИВНЫЙ КЕЙС: Бизнес-конфликт при направлении запроса для уже выполненного предусловия (409)")
    public void testCreatePrerequisiteRequestConflict() {
        // Arrange: формирование запроса, вызывающего конфликт с текущим состоянием данных
        PrerequisiteRequest requestBody = new PrerequisiteRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setPrerequisiteCodes(List.of(PrerequisiteCode.CONFIDENTIALITY));

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/prerequisite-requests"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка POST-запроса, инициирующего конфликт бизнес-логики
        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/subparticipation/prerequisite-requests")
                .then()
                // Assert: проверка возвращения статус-кода ошибки бизнес-конфликта 409 Conflict
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.2.1.1 Успешное получение динамических данных для заполнения формы заявления (GET)")
    public void testGetConnectionApplicationFormDataSuccess() {
        // Arrange: формирование структуры данных ответа заполнения формы заявления
        AvailableConnectionUser availableUser = new AvailableConnectionUser();
        availableUser.setId("user-123");
        availableUser.setRole("EMPLOYEE");
        availableUser.setFullName("Петров Пётр Петрович");
        availableUser.setPosition("Главный специалист");
        availableUser.setPhone("+7 900 000-00-00");
        availableUser.setEmail("user@example.com");
        availableUser.setIsInitiator(true);

        ApplicationFileType fileType = new ApplicationFileType();
        fileType.setId("file-123");
        fileType.setCode("PROCEDURE_TERMS");
        fileType.setName("Условия порядка.pdf");
        fileType.setTypeId("document-type-123");

        ApplicationFormDataResponse expectedResponse = new ApplicationFormDataResponse();
        expectedResponse.setApplicantName("АО Банк");
        expectedResponse.setApplicantInn("7700000000");
        expectedResponse.setInitiatorFullName("Иванов Иван Иванович");
        expectedResponse.setApplicationDate("02.09.2026");
        expectedResponse.setCopy("ВЭБ.РФ");
        expectedResponse.setAvailableUsers(List.of(availableUser));
        expectedResponse.setFileTypes(List.of(fileType));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications/form-data"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса и получение DTO модели формы
        ApplicationFormDataResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/connection-applications/form-data")
                .then()
                .statusCode(200)
                .extract()
                .as(ApplicationFormDataResponse.class);

        // Assert: проверка полей верхнего уровня и вложенных массивов Java 21 методами
        assertNotNull(actualResponse);
        assertEquals("АО Банк", actualResponse.getApplicantName());
        assertEquals("7700000000", actualResponse.getApplicantInn());
        assertEquals("Иванов Иван Иванович", actualResponse.getInitiatorFullName());
        assertEquals("02.09.2026", actualResponse.getApplicationDate());
        assertEquals("ВЭБ.РФ", actualResponse.getCopy());

        assertNotNull(actualResponse.getAvailableUsers());
        AvailableConnectionUser actualUser = actualResponse.getAvailableUsers().getFirst();
        assertEquals("user-123", actualUser.getId());
        assertEquals("EMPLOYEE", actualUser.getRole());
        assertEquals(true, actualUser.getIsInitiator());

        assertNotNull(actualResponse.getFileTypes());
        ApplicationFileType actualFile = actualResponse.getFileTypes().getFirst();
        assertEquals("file-123", actualFile.getId());
        assertEquals("PROCEDURE_TERMS", actualFile.getCode());
    }

    @Test
    @DisplayName("ЧТЗ_7.3.2.1.1 НЕГАТИВНЫЙ КЕЙС: Попытка получения данных формы для несуществующей организации (404)")
    public void testGetConnectionApplicationFormDataNotFound() {
        // Arrange: настройка мока для возврата ошибки 404 при отсутствии организации в системе
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications/form-data"))
                .withQueryParam("partner", equalTo("partner-not-found-999"))
                .willReturn(aResponse()
                        .withStatus(404)));

        // Act: выполнение HTTP GET запроса с невалидным идентификатором организации
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-not-found-999")
                .when()
                .get("/api/subparticipation/connection-applications/form-data")
                .then()
                // Assert: проверка статус-кода 404 Not Found
                .statusCode(404);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.1 Успешное создание нового заявления (POST)")
    public void testCreateConnectionApplication() {
        // Arrange: подготовка структуры полей подтверждений и тела POST-запроса черновика
        ConnectionApplicationConfirmations confirmations = new ConnectionApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ConnectionApplicationDraftRequest requestBody = new ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-id-111", "user-id-222"));
        requestBody.setConfirmations(confirmations);

        CreateConnectionApplicationResponse expectedResponse = new CreateConnectionApplicationResponse();
        expectedResponse.setApplicationId("generated-draft-id-999");

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: выполнение HTTP POST запроса с передачей сериализуемого JSON тела
        CreateConnectionApplicationResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(CreateConnectionApplicationResponse.class);

        // Assert: проверка корректности полученного уникального идентификатора черновика заявления
        assertNotNull(actualResponse);
        assertEquals("generated-draft-id-999", actualResponse.getApplicationId());
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.1 НЕГАТИВНЫЙ КЕЙС: Попытка создания заявления от лица организации с ограниченными правами доступа (403)")
    public void testCreateConnectionApplicationForbidden() {
        // Arrange: формирование тела запроса черновика заявления
        ConnectionApplicationConfirmations confirmations = new ConnectionApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ConnectionApplicationDraftRequest requestBody = new ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-id-111"));
        requestBody.setConfirmations(confirmations);

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-restricted-403"))
                .willReturn(aResponse()
                        .withStatus(403)));

        // Act: отправка HTTP POST запроса для неавторизованной организации
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-restricted-403")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/connection-applications")
                .then()
                // Assert: проверка возвращения статус-кода ошибки нарушения прав доступа 403 Forbidden
                .statusCode(403);
    }
    @Test
    @DisplayName("ЧТЗ_7.3.4.1.1 Успешное получение карточки ранее созданного заявления (GET)")
    public void testGetConnectionApplicationDetailsSuccess() {
        // Arrange: инициализация ожидаемой структуры детальных данных заявления черновика
        ConnectionApplicationConfirmations confirmations = new ConnectionApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ConnectionApplicationData applicationData = new ConnectionApplicationData();
        applicationData.setUserIds(List.of("user-123"));
        applicationData.setConfirmations(confirmations);

        ConnectionApplicationDetailsResponse expectedResponse = new ConnectionApplicationDetailsResponse();
        expectedResponse.setApplicationId("application-123");
        expectedResponse.setNumber("1234");
        expectedResponse.setDate("02.09.2026");
        expectedResponse.setStatus(ConnectionApplicationDetailsResponse.StatusEnum.DRAFT);
        expectedResponse.setApplicationData(applicationData);
        expectedResponse.setDocuments(Collections.emptyList());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications/partner-123/application-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса для извлечения параметров карточки заявления
        ConnectionApplicationDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-123")
                .when()
                .get("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationDetailsResponse.class);

        // Assert: комплексная верификация полей верхнего уровня и вложенных структур модели данных
        assertNotNull(actualResponse);
        assertEquals("application-123", actualResponse.getApplicationId());
        assertEquals("1234", actualResponse.getNumber());
        assertEquals(ConnectionApplicationDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());
        assertNotNull(actualResponse.getApplicationData());
        assertEquals("user-123", actualResponse.getApplicationData().getUserIds().getFirst());
    }

    @Test
    @DisplayName("ЧТЗ_7.3.4.1.1 НЕГАТИВНЫЙ КЕЙС: Ошибка этапа процесса при несовпадении запрашиваемой структуры (409)")
    public void testGetConnectionApplicationDetailsConflict() {
        // Arrange: конфигурация заглушки виртуального сервера на возврат ошибки бизнес-состояния 409
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications/partner-123/application-conflict-409"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: выполнение запроса карточки заявления, находящегося в недопустимом для операции статусе
        given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-conflict-409")
                .when()
                .get("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                // Assert: проверка перехвата ошибки несоответствия текущего этапа бизнес-процесса
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.3 Успешное сохранение изменений существующего черновика (PUT)")
    public void testUpdateConnectionApplicationDraftSuccess() {
        // Arrange: подготовка обновленной структуры данных первого шага черновика заявления
        ConnectionApplicationConfirmations confirmations = new ConnectionApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ConnectionApplicationDraftRequest requestBody = new ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-123", "user-456"));
        requestBody.setConfirmations(confirmations);

        wireMockServer.stubFor(put(urlPathEqualTo("/api/subparticipation/connection-applications/partner-123/application-123"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: отправка HTTP PUT запроса для обновления существующего черновика заявления
        given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-123")
                .body(requestBody)
                .when()
                .put("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                // Assert: верификация успешного сохранения изменений без тела ответа
                .statusCode(200);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.3 НЕГАТИВНЫЙ КЕЙС: Попытка изменения заявления в некорректном статусе (409)")
    public void testUpdateConnectionApplicationDraftConflict() {
        // Arrange: подготовка структуры запроса для изменения заблокированного заявления
        ConnectionApplicationConfirmations confirmations = new ConnectionApplicationConfirmations();
        confirmations.setRulesAccepted(true);
        confirmations.setBankRequirementsMet(true);
        confirmations.setHasFpfAgreement(true);
        confirmations.setHasConfidentialityAgreement(true);
        confirmations.setIdentificationCompleted(true);
        confirmations.setPersonalDataRequirementsMet(true);

        ConnectionApplicationDraftRequest requestBody = new ConnectionApplicationDraftRequest();
        requestBody.setUserIds(List.of("user-123"));
        requestBody.setConfirmations(confirmations);

        wireMockServer.stubFor(put(urlPathEqualTo("/api/subparticipation/connection-applications/partner-123/application-locked-409"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка PUT запроса для изменения заявления, не находящегося в статусе DRAFT
        given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-locked-409")
                .body(requestBody)
                .when()
                .put("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                // Assert: проверка блокировки изменений для заявлений в необрабатываемых статусах
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.5 Успешное направление заявления в Банк (POST)")
    public void testSubmitConnectionApplicationSuccess() {
        // Arrange: настройка заглушки для успешного перевода черновика заявления в статус отправленного
        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/connection-applications/application-123/submit"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: отправка HTTP POST запроса на фиксацию отправки пакета документов заявления
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", "application-123")
                .queryParam("partnerId", "partner-123")
                .when()
                .post("/api/subparticipation/connection-applications/{applicationId}/submit")
                .then()
                // Assert: верификация успешного перехода статусной модели без возврата тела ответа
                .statusCode(200);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.3.1.5 НЕГАТИВНЫЙ КЕЙС: Конфликт статуса при повторном направлении заявления (409)")
    public void testSubmitConnectionApplicationConflict() {
        // Arrange: эмуляция ошибки бизнес-логики 409 при отправке уже обработанного заявления
        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/connection-applications/application-already-submitted-409/submit"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: попытка повторного вызова метода отправки для заблокированного ID процесса
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", "application-already-submitted-409")
                .queryParam("partnerId", "partner-123")
                .when()
                .post("/api/subparticipation/connection-applications/{applicationId}/submit")
                .then()
                // Assert: проверка перехвата бизнес-конфликта и защиты от повторных отправлений пакета
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.4.1.3 Успешный отзыв ранее направленного заявления (DELETE)")
    public void testWithdrawConnectionApplicationSuccess() {
        // Arrange: конфигурация заглушки для успешного отзыва заявления в статусе SUBMITTED
        wireMockServer.stubFor(delete(urlPathEqualTo("/api/subparticipation/connection-applications/application-123"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: отправка HTTP DELETE запроса на проведение операции отзыва заявления
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", "application-123")
                .queryParam("partnerId", "partner-123")
                .when()
                .delete("/api/subparticipation/connection-applications/{applicationId}")
                .then()
                // Assert: верификация успешного аннулирования процесса без тела ответа
                .statusCode(200);
    }

    @Test
    @DisplayName("ЧТЗ_7.3.4.1.3 НЕГАТИВНЫЙ КЕЙС: Конфликт статуса при попытке отзыва заявления (409)")
    public void testWithdrawConnectionApplicationConflict() {
        // Arrange: эмуляция ошибки бизнес-состояния 409 при отзыве заявления в невалидном статусе
        wireMockServer.stubFor(delete(urlPathEqualTo("/api/subparticipation/connection-applications/application-invalid-status-409"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: попытка вызова метода аннулирования процесса для недопустимого ID заявления
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", "application-invalid-status-409")
                .queryParam("partnerId", "partner-123")
                .when()
                .delete("/api/subparticipation/connection-applications/{applicationId}")
                .then()
                // Assert: проверка перехвата ошибки несовпадения текущего этапа бизнес-логики
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.5 Успешное создание нового чек-листа в статусе черновика (POST)")
    public void testCreateChecklistDraftSuccess() {
        // Arrange: формирование тела запроса первоначального сохранения параметров чек-листа
        ChecklistCreateRequest requestBody = new ChecklistCreateRequest();
        requestBody.setStatus(ChecklistCreateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(Collections.emptyList());
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 5 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(true);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(true);
        requestBody.setAcceptableSecurity("Залог основных активов проекта");

        CreateChecklistResponse expectedResponse = new CreateChecklistResponse();
        expectedResponse.setChecklistId("checklist-123");

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: исполнение отправки POST запроса для генерации записи чек-листа
        CreateChecklistResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/checklists")
                .then()
                .statusCode(200)
                .extract()
                .as(CreateChecklistResponse.class);

        // Assert: проверка корректности присвоенного уникального идентификатора чек-листа
        assertNotNull(actualResponse);
        assertEquals("checklist-123", actualResponse.getChecklistId());
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.5 НЕГАТИВНЫЙ КЕЙС: Попытка создания чек-листа при наличии активного процесса (409)")
    public void testCreateChecklistConflict() {
        // Arrange: подготовка запроса для организации, у которой уже запущен параллельный чек-лист
        ChecklistCreateRequest requestBody = new ChecklistCreateRequest();
        requestBody.setStatus(ChecklistCreateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(Collections.emptyList());

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-active-409"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка POST запраса, приводящего к дублированию бизнес-процессов
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-active-409")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/checklists")
                .then()
                // Assert: верификация защиты от создания дублирующих чек-листов организации
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.3 Успешное получение детальных данных выбранного чек-листа (GET)")
    public void testGetChecklistDetailsSuccess() {
        // Arrange: подготовка структуры ожидаемых параметров возвращаемой карточки чек-листа
        ChecklistDetailsResponse expectedResponse = new ChecklistDetailsResponse();
        expectedResponse.setId("checklist-123");
        expectedResponse.setNumber(null);
        expectedResponse.setDate(null);
        expectedResponse.setStatus(ChecklistDetailsResponse.StatusEnum.DRAFT);
        expectedResponse.setBankName("АО «Уральский-Банк»");
        expectedResponse.setPriorityIndustries(Collections.emptyList());
        expectedResponse.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        expectedResponse.setMaxBorrowerLimit("До 15% капитала банка");
        expectedResponse.setMaxSubparticipationRate("КС + 5 п.п.");
        expectedResponse.setLongTermParticipation(true);
        expectedResponse.setTrancheBParticipation(true);
        expectedResponse.setInvestmentStageParticipation(true);
        expectedResponse.setProjectRiskReadiness(true);
        expectedResponse.setAcceptableSecurity("Залог основных активов проекта");

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/checklists/checklist-123"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса для извлечения параметров конфигурации чек-листа
        ChecklistDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", "checklist-123")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ChecklistDetailsResponse.class);

        // Assert: верификация состава полей модели данных карточки чек-листа
        assertNotNull(actualResponse);
        assertEquals("checklist-123", actualResponse.getId());
        assertEquals(ChecklistDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());
        assertEquals("АО «Уральский-Банк»", actualResponse.getBankName());
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.3 НЕГАТИВНЫЙ КЕЙС: Попытка запроса данных несуществующего чек-листа (404)")
    public void testGetChecklistDetailsNotFound() {
        // Arrange: настройка мока виртуального сервера на отдачу кода ошибки 404 Not Found
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/checklists/missing-checklist-404"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(404)));

        // Act: исполнение запроса карточки с заведомо некорректным идентификатором
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", "missing-checklist-404")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/checklists/{checklistId}")
                .then()
                // Assert: проверка корректности перехвата отсутствующего в системе ресурса
                .statusCode(404);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.7 Успешное сохранение изменений черновика чек-листа (PUT)")
    public void testUpdateChecklistDraftSuccess() {
        // Arrange: подготовка структуры изменяемых данных на форме черновика чек-листа
        ChecklistUpdateRequest requestBody = new ChecklistUpdateRequest();
        requestBody.setStatus(ChecklistUpdateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(List.of("Промышленность"));
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(6000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 4 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(false);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(false);
        requestBody.setAcceptableSecurity("Поручительство спонсора проекта");

        wireMockServer.stubFor(put(urlPathEqualTo("/api/subparticipation/checklists/checklist-123"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: отправка HTTP PUT запроса для перезаписи параметров конфигурации черновика
        given()
                .contentType(ContentType.JSON)
                .queryParam("partnerId", "partner-123")
                .body(requestBody)
                .when()
                .put("/api/subparticipation/checklists/{checklistId}", "checklist-123")
                .then()
                // Assert: верификация успешного сохранения изменений без тела ответа
                .statusCode(200);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.7 НЕГАТИВНЫЙ КЕЙС: Попытка изменения чек-листа вне статуса черновика (409)")
    public void testUpdateChecklistDraftConflict() {
        // Arrange: подготовка тела запроса изменений для заблокированного чек-листа
        ChecklistUpdateRequest requestBody = new ChecklistUpdateRequest();
        requestBody.setStatus(ChecklistUpdateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(Collections.emptyList());

        wireMockServer.stubFor(put(urlPathEqualTo("/api/subparticipation/checklists/checklist-locked-409"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка PUT запроса для изменения чек-листа, находящегося на этапе рассмотрения ВЭБ.РФ
        given()
                .contentType(ContentType.JSON)
                .queryParam("partnerId", "partner-123")
                .body(requestBody)
                .when()
                .put("/api/subparticipation/checklists/{checklistId}", "checklist-locked-409")
                .then()
                // Assert: проверка блокировки изменений для процессов в финальных или активных статусах
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.1 Успешное получение полного реестра чек-листов организации (GET)")
    public void testGetChecklistsRegistrySuccess() {
        // Arrange: подготовка структуры ожидаемой сводной записи реестра чек-листов
        ChecklistSummary summaryItem = new ChecklistSummary();
        summaryItem.setId("checklist-123");
        summaryItem.setNumber(null);
        summaryItem.setDate(null);
        summaryItem.setPriorityIndustries(Collections.emptyList());
        summaryItem.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        summaryItem.setStatus(ChecklistSummary.StatusEnum.DRAFT);

        ChecklistsResponse expectedResponse = new ChecklistsResponse();
        expectedResponse.setChecklists(List.of(summaryItem));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса для извлечения массива чек-листов
        ChecklistsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/checklists")
                .then()
                .statusCode(200)
                .extract()
                .as(ChecklistsResponse.class);

        // Assert: комплексная верификация коллекций данных с помощью инструментов Java 21
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getChecklists());
        assertEquals(1, actualResponse.getChecklists().size());

        ChecklistSummary actualItem = actualResponse.getChecklists().getFirst();
        assertEquals("checklist-123", actualItem.getId());
        assertEquals(ChecklistSummary.StatusEnum.DRAFT, actualItem.getStatus());
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.1 НЕГАТИВНЫЙ КЕЙС: Некорректный формат или отсутствие параметра partner в запросе (400)")
    public void testGetChecklistsRegistryBadRequest() {
        // Arrange: настройка мока виртуального сервера на выдачу ошибки 400 Bad Request
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/checklists"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка GET запроса реестра без обязательного query-параметра partner
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/checklists")
                .then()
                // Assert: проверка корректности перехвата ошибки синтаксиса клиентского контракта
                .statusCode(400);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.9 Успешный отзыв ранее направленного чек-листа (DELETE)")
    public void testWithdrawChecklistSuccess() {
        // Arrange: конфигурация заглушки для успешного отзыва чек-листа в статусе SUBMITTED
        wireMockServer.stubFor(delete(urlPathEqualTo("/api/subparticipation/checklists/checklist-123"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: отправка HTTP DELETE запроса на проведение операции отзыва чек-листа
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", "checklist-123")
                .queryParam("partnerId", "partner-123")
                .when()
                .delete("/api/subparticipation/checklists/{checklistId}")
                .then()
                // Assert: верификация успешного аннулирования процесса без тела ответа
                .statusCode(200);
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.9 НЕГАТИВНЫЙ КЕЙС: Конфликт статуса при попытке отзыва чек-листа (409)")
    public void testWithdrawChecklistConflict() {
        // Arrange: эмуляция ошибки бизнес-состояния 409 при отзыве чек-листа в невалидном статусе
        wireMockServer.stubFor(delete(urlPathEqualTo("/api/subparticipation/checklists/checklist-invalid-status-409"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: попытка вызова метода аннулирования процесса для недопустимого ID чек-листа
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", "checklist-invalid-status-409")
                .queryParam("partnerId", "partner-123")
                .when()
                .delete("/api/subparticipation/checklists/{checklistId}")
                .then()
                // Assert: проверка перехвата ошибки несовпадения текущего этапа бизнес-логики
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.1 Успешное получение списка проектов, доступных организации (GET)")
    public void testGetAvailableProjectsRegistrySuccess() {
        // Arrange: подготовка структуры ожидаемой сводной записи проекта в реестре
        ProjectSummary summaryItem = new ProjectSummary();
        summaryItem.setId("101");
        summaryItem.setName("Строительство индустриального парка");
        summaryItem.setStatus(ProjectSummary.StatusEnum.AVAILABLE);
        summaryItem.setDescription("Проект предусматривает строительство современного индустриального парка класса А");

        ProjectsResponse expectedResponse = new ProjectsResponse();
        expectedResponse.setProjects(List.of(summaryItem));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса для извлечения доступных инвестиционных проектов
        ProjectsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectsResponse.class);

        // Assert: верификация структуры ответа и полей коллекции с помощью средств Java 21
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getProjects());
        assertEquals(1, actualResponse.getProjects().size());

        ProjectSummary actualItem = actualResponse.getProjects().getFirst();
        assertEquals("101", actualItem.getId());
        assertEquals(ProjectSummary.StatusEnum.AVAILABLE, actualItem.getStatus());
        assertEquals("Строительство индустриального парка", actualItem.getName());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.1 НЕГАТИВНЫЙ КЕЙС: Попытка запроса списка проектов неавторизованной организацией (403)")
    public void testGetAvailableProjectsRegistryForbidden() {
        // Arrange: настройка виртуальной заглушки на блокировку прав доступа с кодом ошибки 403
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation"))
                .withQueryParam("partner", equalTo("partner-restricted-403"))
                .willReturn(aResponse()
                        .withStatus(403)));

        // Act: исполнение запроса каталога проектов для контрагента с ограниченными правами
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-restricted-403")
                .when()
                .get("/api/subparticipation")
                .then()
                // Assert: проверка корректности перехвата ошибки авторизационного контекста безопасности
                .statusCode(403);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.3 Успешное получение подробных данных выбранного проекта (GET)")
    public void testGetProjectDetailsSuccess() {
        // Arrange: подготовка структуры детальных показателей проекта и вложенного транша
        ProjectTrancheSummary trancheItem = new ProjectTrancheSummary();
        trancheItem.setId("tranche-1");
        trancheItem.setName("Транш A");
        trancheItem.setAmount(java.math.BigDecimal.valueOf(150000000));
        trancheItem.setInterestRate(java.math.BigDecimal.valueOf(6.75));
        trancheItem.setLoanTerm(36);
        trancheItem.setCurrentDebt(java.math.BigDecimal.valueOf(100000000));
        trancheItem.setStatus("AVAILABLE");

        ProjectDetailsResponse expectedResponse = new ProjectDetailsResponse();
        expectedResponse.setId("101");
        expectedResponse.setName("Строительство индустриального парка");
        expectedResponse.setStatus("AVAILABLE");
        expectedResponse.setDescription("Проект предусматривает строительство современного индустриального парка класса А");
        expectedResponse.setTotalCost(java.math.BigDecimal.valueOf(1000000000));
        expectedResponse.setCurrency("RUB");
        expectedResponse.setFundingPeriod(60);
        expectedResponse.setLoanAmount(java.math.BigDecimal.valueOf(750000000));
        expectedResponse.setProjectType("Инвестиционный проект");
        expectedResponse.setIndustry("Промышленность");
        expectedResponse.setLocation("Московская область");
        expectedResponse.setBeneficiary("АО «Инвестор»");
        expectedResponse.setStartDate(java.time.LocalDate.parse("2026-01-01"));
        expectedResponse.setEndDate(java.time.LocalDate.parse("2030-12-31"));
        expectedResponse.setParticipants(List.of("ВЭБ.РФ", "АО Банк"));
        expectedResponse.setInterestRate(java.math.BigDecimal.valueOf(6.75));
        expectedResponse.setEconomyDirection("Развитие инфраструктуры");
        expectedResponse.setBorrower("ООО «Проект»");
        expectedResponse.setProjectPhase("Строительство");
        expectedResponse.setPlannedCommissioningDate(java.time.LocalDate.parse("2028-12-31"));
        expectedResponse.setActualCommissioningDate(null);
        expectedResponse.setImageUrl("https://example.com");
        expectedResponse.setTranches(List.of(trancheItem));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: извлечение расширенной карточки инвестиционного проекта по его идентификатору
        ProjectDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/{projectId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectDetailsResponse.class);

        // Assert: проверка состава полей верхнего уровня и структуры вложенных траншей Java 21 методами
        assertNotNull(actualResponse);
        assertEquals("101", actualResponse.getId());
        assertEquals("RUB", actualResponse.getCurrency());
        assertNotNull(actualResponse.getTranches());
        assertEquals(1, actualResponse.getTranches().size());
        assertEquals("tranche-1", actualResponse.getTranches().getFirst().getId());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.3 НЕГАТИВНЫЙ КЕЙС: Запрос детальной информации по несуществующему проекту (404)")
    public void testGetProjectDetailsNotFound() {
        // Arrange: конфигурация виртуальной заглушки на возврат ошибки отсутствия ресурса 404
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/missing-project-404"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(404)));

        // Act: отправка HTTP GET запроса карточки с невалидным идентификатором проекта
        given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "missing-project-404")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/{projectId}")
                .then()
                // Assert: верификация корректности перехвата отсутствующего бизнес-объекта
                .statusCode(404);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.5 Успешное получение подробных данных выбранного транша (GET)")
    public void testGetProjectTrancheDetailsSuccess() {
        // Arrange: подготовка структуры ожидаемых параметров детальной карточки транша
        TrancheDetailsResponse expectedResponse = new TrancheDetailsResponse();
        expectedResponse.setId("1");
        expectedResponse.setName("Транш A");
        expectedResponse.setStatus(TrancheDetailsResponse.StatusEnum.AVAILABLE);
        expectedResponse.setInterestRate(java.math.BigDecimal.valueOf(6.75));
        expectedResponse.setCreditLimit(java.math.BigDecimal.valueOf(150000000.00));
        expectedResponse.setCurrency("RUB");
        expectedResponse.setLoanEndDate("31.03.2028");
        expectedResponse.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000.00));
        expectedResponse.setAvailableParticipationAmount(java.math.BigDecimal.valueOf(45000000.00));
        expectedResponse.setCollateral(List.of(
                "Залог недвижимости (складские помещения, 45 000 кв. м)",
                "Поручительство АО «ГарантИнвест»",
                "Залог оборудования (линия розлива, 5 ед.)"
        ));
        expectedResponse.setGracePeriod(java.math.BigDecimal.valueOf(6));
        expectedResponse.setPrincipalRepayment("Ежемесячно, равными долями, начиная с 7-го месяца");
        expectedResponse.setInterestPayment("Ежемесячно, не позднее 25-го числа");
        expectedResponse.setFirstPaymentDate("31.03.2028");
        expectedResponse.setFinalRepaymentDate("31.03.2028");
        expectedResponse.setProjectId("101");

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101/tranches/1"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка HTTP GET запроса для извлечения параметров карточки транша
        TrancheDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .pathParam("trancheId", "1")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/{projectId}/tranches/{trancheId}")
                .then()
                .statusCode(200)
                .extract()
                .as(TrancheDetailsResponse.class);

        // Assert: проверка полей верхнего уровня модели данных транша и текстовых массивов
        assertNotNull(actualResponse);
        assertEquals("1", actualResponse.getId());
        assertEquals("Транш A", actualResponse.getName());
        assertEquals("101", actualResponse.getProjectId());
        assertNotNull(actualResponse.getCollateral());
        assertEquals(3, actualResponse.getCollateral().size());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.5 НЕГАТИВНЫЙ КЕЙС: Попытка запроса данных транша неавторизованной организацией (403)")
    public void testGetProjectTrancheDetailsForbidden() {
        // Arrange: конфигурация виртуальной заглушки на блокировку прав доступа с кодом ошибки 403
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101/tranches/1"))
                .withQueryParam("partner", equalTo("partner-restricted-403"))
                .willReturn(aResponse()
                        .withStatus(403)));

        // Act: отправка HTTP GET запроса транша для контрагента с ограниченными правами доступа
        given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .pathParam("trancheId", "1")
                .queryParam("partner", "partner-restricted-403")
                .when()
                .get("/api/subparticipation/{projectId}/tranches/{trancheId}")
                .then()
                // Assert: проверка перехвата ошибки авторизационного контекста безопасности
                .statusCode(403);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.7 Успешное направление запроса на предоставление доступа к досье проекта (POST)")
    public void testRequestProjectDossierAccessSuccess() {
        // Arrange: подготовка структуры тела запроса доступа согласно OpenAPI схеме ProjectDossierAccessRequest
        ProjectDossierAccessRequest requestBody = new ProjectDossierAccessRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setProjectId("101");
        requestBody.setStatus(ProjectDossierAccessRequest.StatusEnum.REQUESTED);

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/access-project-dossier"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(201)));

        // Act: выполнение HTTP POST запроса через спецификацию RestAssured
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/access-project-dossier")
                .then()
                // Assert: верификация успешного создания записи запроса со статусом 201 Created
                .statusCode(201);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.7 НЕГАТИВНЫЙ КЕЙС: Бизнес-конфликт при повторном запросе доступа к досье проекта (409)")
    public void testRequestProjectDossierAccessConflict() {
        // Arrange: формирование запроса, противоречащего текущему состоянию бизнес-процесса
        ProjectDossierAccessRequest requestBody = new ProjectDossierAccessRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setProjectId("101");
        requestBody.setStatus(ProjectDossierAccessRequest.StatusEnum.REQUESTED);

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/access-project-dossier"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка POST запроса, инициирующего конфликт параллельной обработки данных
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/access-project-dossier")
                .then()
                // Assert: проверка перехвата ошибки нарушения порядка этапов процесса 409 Conflict
                .statusCode(409);
    }

}
