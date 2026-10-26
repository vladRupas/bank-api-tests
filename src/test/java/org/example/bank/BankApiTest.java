package org.example.bank;

import io.restassured.http.ContentType;
import org.example.bank.dto.main.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class BankApiTest extends BaseTest { // Добавили наследование
    // Блоки @BeforeAll, @BeforeEach, @AfterAll и объявление переменных wireMockServer/config УДАЛЕНЫ

    @Test
    @DisplayName("ЧТЗ_7.2.3.1 Успешное получение контекста платформы и стартового сценария (GET)")
    public void testGetAccessContextWithMock() {
        // Arrange: подготовка тестовых данных ответа контракта
        AccessContextResponse mockResponseData = new AccessContextResponse();
        mockResponseData.setScenario(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED);
        mockResponseData.setPrerequisites(List.of(
                new Prerequisite()
                        .code(Prerequisite.CodeEnum.CONFIDENTIALITY)
                        .status(Prerequisite.StatusEnum.COMPLETED),
                new Prerequisite()
                        .code(Prerequisite.CodeEnum.FPF)
                        .status(Prerequisite.StatusEnum.REQUEST_SENT),
                new Prerequisite()
                        .code(Prerequisite.CodeEnum.KYC)
                        .status(Prerequisite.StatusEnum.NOT_COMPLETED)));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/access-context"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(mockResponseData))));

        // Act: выполнение HTTP GET запроса через RestAssured
        AccessContextResponse response = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/access-context")
                .then()
                .statusCode(200)
                .extract()
                .as(AccessContextResponse.class);

        // Assert: верификация структуры ответа контекста
        assertNotNull(response);
        assertEquals(AccessContextResponse.ScenarioEnum.PREREQUISITES_REQUIRED, response.getScenario());
        assertNotNull(response.getPrerequisites());
        assertEquals(3, response.getPrerequisites().size());
        assertEquals(Prerequisite.CodeEnum.CONFIDENTIALITY, response.getPrerequisites().get(0).getCode());
        assertEquals(Prerequisite.StatusEnum.COMPLETED, response.getPrerequisites().get(0).getStatus());
        assertEquals(Prerequisite.CodeEnum.FPF, response.getPrerequisites().get(1).getCode());
        assertEquals(Prerequisite.StatusEnum.REQUEST_SENT, response.getPrerequisites().get(1).getStatus());
        assertEquals(Prerequisite.CodeEnum.KYC, response.getPrerequisites().get(2).getCode());
        assertEquals(Prerequisite.StatusEnum.NOT_COMPLETED, response.getPrerequisites().get(2).getStatus());
    }

    @Test
    @DisplayName("ЧТЗ_7.2.3.1 НЕГАТИВНЫЙ КЕЙС: Запрос контекста без обязательного параметра partner (400)")
    public void testGetAccessContextWithoutPartnerReturnsBadRequest() {
        // Arrange: настройка заглушки для запроса без обязательного идентификатора организации
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/access-context"))
                .willReturn(aResponse().withStatus(400)));

        // Act: выполнение GET-запроса без обязательного query-параметра partner
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/access-context")
                .then()
                // Assert: проверка ответа о несоответствии запроса контракту
                .statusCode(400);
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
    @DisplayName("ЧТЗ_7.2.3.3 Успешное получение пустого реестра с доступностью создания заявления (GET)")
    public void testGetEmptyConnectionApplicationsRegistryCanCreateApplication() {
        // Arrange: подготовка ответа для организации без ранее созданных заявлений
        ConnectionApplicationsResponse expectedResponse = new ConnectionApplicationsResponse();
        expectedResponse.setCanCreateApplication(true);
        expectedResponse.setApplications(Collections.emptyList());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение реестра заявлений организации с обязательным параметром partner
        ConnectionApplicationsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/connection-applications")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationsResponse.class);

        // Assert: проверка пустого реестра и возможности создать заявление
        assertNotNull(actualResponse);
        assertEquals(true, actualResponse.getCanCreateApplication());
        assertNotNull(actualResponse.getApplications());
        assertEquals(0, actualResponse.getApplications().size());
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.2.3.5 НЕГАТИВНЫЙ КЕЙС: Запрос выполнения предусловий без обязательного тела запроса (400)")
    public void testCreatePrerequisiteRequestWithoutBody() {
        // Arrange: настройка заглушки для POST-запроса без обязательного JSON-тела
        wireMockServer.stubFor(post(urlEqualTo("/api/subparticipation/prerequisite-requests"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка запроса на выполнение предусловий без данных организации и списка кодов
        given()
                .contentType(ContentType.JSON)
                .when()
                .post("/api/subparticipation/prerequisite-requests")
                .then()
                // Assert: проверка ответа о несоответствии запроса контракту
                .statusCode(400);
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
    @DisplayName("ЧТЗ_7.3.2.1.1 НЕГАТИВНЫЙ КЕЙС: Запрос данных формы без обязательного параметра partner (400)")
    public void testGetConnectionApplicationFormDataWithoutPartner() {
        // Arrange: настройка заглушки для запроса без обязательного идентификатора организации
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/connection-applications/form-data"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: выполнение GET-запроса без обязательного query-параметра partner
        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/api/subparticipation/connection-applications/form-data")
                .then()
                // Assert: проверка ответа о некорректных параметрах запроса
                .statusCode(400);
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.3.3.1.1 НЕГАТИВНЫЙ КЕЙС: Создание заявления без обязательного параметра partner (400)")
    public void testCreateConnectionApplicationWithoutPartner() {
        // Arrange: подготовка корректного тела запроса, чтобы проверить именно отсутствие partner
        String validRequestBody = """
                {
                  "userIds": ["user-id-111"],
                  "confirmations": {
                    "rulesAccepted": true,
                    "bankRequirementsMet": true,
                    "hasFpfAgreement": true,
                    "hasConfidentialityAgreement": true,
                    "identificationCompleted": true,
                    "personalDataRequirementsMet": true
                  }
                }
                """;

        wireMockServer.stubFor(post(urlEqualTo("/api/subparticipation/connection-applications"))
                .withRequestBody(equalToJson(validRequestBody))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка корректного тела без обязательного query-параметра partner
        given()
                .contentType(ContentType.JSON)
                .body(validRequestBody)
                .when()
                .post("/api/subparticipation/connection-applications")
                .then()
                // Assert: проверка ответа о некорректных параметрах запроса
                .statusCode(400);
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
    @DisplayName("ЧТЗ_7.3.4.1.1 Успешное получение черновика со сформированными системными документами (GET)")
    public void testGetDraftConnectionApplicationWithSystemDocuments() {
        // Arrange: подготовка черновика с подтверждениями и сформированными системными файлами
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

        ApplicationDocument xmlDocument = new ApplicationDocument();
        xmlDocument.setId("document-xml");
        xmlDocument.setName("application.xml");
        xmlDocument.setType("Заявление");
        xmlDocument.setFormat("XML");
        xmlDocument.setStatus("SIGNED");

        ApplicationDocument pdfDocument = new ApplicationDocument();
        pdfDocument.setId("document-pdf");
        pdfDocument.setName("application.pdf");
        pdfDocument.setType("Заявление");
        pdfDocument.setFormat("PDF");
        pdfDocument.setStatus("SIGNED");

        ConnectionApplicationDetailsResponse expectedResponse = new ConnectionApplicationDetailsResponse();
        expectedResponse.setApplicationId("application-draft-with-files-123");
        expectedResponse.setNumber("1234");
        expectedResponse.setDate("02.09.2026");
        expectedResponse.setStatus(ConnectionApplicationDetailsResponse.StatusEnum.DRAFT);
        expectedResponse.setApplicationData(applicationData);
        expectedResponse.setDocuments(List.of(xmlDocument, pdfDocument));

        wireMockServer.stubFor(get(urlPathEqualTo(
                "/api/subparticipation/connection-applications/partner-123/application-draft-with-files-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение карточки черновика, для которого системные документы уже сформированы
        ConnectionApplicationDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-draft-with-files-123")
                .when()
                .get("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationDetailsResponse.class);

        // Assert: проверка статуса черновика, данных формы и состава системных документов
        assertNotNull(actualResponse);
        assertEquals("application-draft-with-files-123", actualResponse.getApplicationId());
        assertEquals(ConnectionApplicationDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());
        assertNotNull(actualResponse.getApplicationData());
        assertEquals("user-123", actualResponse.getApplicationData().getUserIds().getFirst());
        assertNotNull(actualResponse.getApplicationData().getConfirmations());
        assertEquals(true, actualResponse.getApplicationData().getConfirmations().getRulesAccepted());
        assertNotNull(actualResponse.getDocuments());
        assertEquals(2, actualResponse.getDocuments().size());
        assertEquals("application.xml", actualResponse.getDocuments().getFirst().getName());
        assertEquals("XML", actualResponse.getDocuments().getFirst().getFormat());
        assertEquals("application.pdf", actualResponse.getDocuments().get(1).getName());
        assertEquals("PDF", actualResponse.getDocuments().get(1).getFormat());
    }

    @Test
    @DisplayName("ЧТЗ_7.3.4.1.1 Успешное получение ранее направленного заявления и документов (GET)")
    public void testGetSubmittedConnectionApplicationDetails() {
        // Arrange: подготовка ответа для ранее направленного заявления и сформированного пакета документов
        ConnectionApplicationData applicationData = new ConnectionApplicationData();
        applicationData.setUserIds(List.of("user-456"));

        ApplicationDocument xmlDocument = new ApplicationDocument();
        xmlDocument.setId("document-xml");
        xmlDocument.setName("application.xml");
        xmlDocument.setType("Заявление");
        xmlDocument.setFormat("XML");
        xmlDocument.setStatus("SIGNED");

        ApplicationDocument pdfDocument = new ApplicationDocument();
        pdfDocument.setId("document-pdf");
        pdfDocument.setName("application.pdf");
        pdfDocument.setType("Заявление");
        pdfDocument.setFormat("PDF");
        pdfDocument.setStatus("SIGNED");

        ConnectionApplicationDetailsResponse expectedResponse = new ConnectionApplicationDetailsResponse();
        expectedResponse.setApplicationId("application-submitted-123");
        expectedResponse.setNumber("1234");
        expectedResponse.setDate("02.09.2026");
        expectedResponse.setStatus(ConnectionApplicationDetailsResponse.StatusEnum.SUBMITTED);
        expectedResponse.setApplicationData(applicationData);
        expectedResponse.setDocuments(List.of(xmlDocument, pdfDocument));

        wireMockServer.stubFor(get(urlPathEqualTo(
                "/api/subparticipation/connection-applications/partner-123/application-submitted-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение карточки ранее направленного заявления по идентификаторам организации и заявления
        ConnectionApplicationDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-submitted-123")
                .when()
                .get("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ConnectionApplicationDetailsResponse.class);

        // Assert: проверка статуса заявления, выбранного пользователя и метаданных подписанных документов
        assertNotNull(actualResponse);
        assertEquals("application-submitted-123", actualResponse.getApplicationId());
        assertEquals(ConnectionApplicationDetailsResponse.StatusEnum.SUBMITTED, actualResponse.getStatus());
        assertNotNull(actualResponse.getApplicationData());
        assertEquals("user-456", actualResponse.getApplicationData().getUserIds().getFirst());
        assertNull(actualResponse.getApplicationData().getConfirmations());
        assertNotNull(actualResponse.getDocuments());
        assertEquals(2, actualResponse.getDocuments().size());
        assertEquals("application.xml", actualResponse.getDocuments().getFirst().getName());
        assertEquals("SIGNED", actualResponse.getDocuments().getFirst().getStatus());
        assertEquals("application.pdf", actualResponse.getDocuments().get(1).getName());
        assertEquals("SIGNED", actualResponse.getDocuments().get(1).getStatus());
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.3.3.1.3 НЕГАТИВНЫЙ КЕЙС: Сохранение черновика без обязательного тела запроса (400)")
    public void testUpdateConnectionApplicationDraftWithoutRequestBody() {
        // Arrange: настройка заглушки для PUT-запроса без обязательного JSON-тела
        wireMockServer.stubFor(put(urlPathEqualTo(
                "/api/subparticipation/connection-applications/partner-123/application-123"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка PUT-запроса с идентификаторами заявления, но без тела запроса
        given()
                .contentType(ContentType.JSON)
                .pathParam("partnerId", "partner-123")
                .pathParam("applicationId", "application-123")
                .when()
                .put("/api/subparticipation/connection-applications/{partnerId}/{applicationId}")
                .then()
                // Assert: проверка ответа о несоответствии запроса контракту
                .statusCode(400);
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
    @DisplayName("ЧТЗ_7.3.3.1.5 НЕГАТИВНЫЙ КЕЙС: Направление заявления без обязательного параметра partnerId (400)")
    public void testSubmitConnectionApplicationWithoutPartnerId() {
        // Arrange: настройка заглушки для запроса без обязательного идентификатора организации
        wireMockServer.stubFor(post(urlEqualTo(
                "/api/subparticipation/connection-applications/application-123/submit"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка запроса на направление заявления без обязательного query-параметра partnerId
        given()
                .contentType(ContentType.JSON)
                .pathParam("applicationId", "application-123")
                .when()
                .post("/api/subparticipation/connection-applications/{applicationId}/submit")
                .then()
                // Assert: проверка ответа о некорректном запросе
                .statusCode(400);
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.4.2.5 Успешное создание и направление чек-листа (POST, статус SUBMITTED)")
    public void testCreateChecklistSubmittedSuccess() {
        // Arrange: подготовка полностью заполненного чек-листа для немедленного направления
        ChecklistCreateRequest requestBody = new ChecklistCreateRequest();
        requestBody.setStatus(ChecklistCreateRequest.StatusEnum.SUBMITTED);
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
        expectedResponse.setChecklistId("checklist-submitted-123");

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: создание и направление чек-листа со статусом SUBMITTED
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

        // Assert: проверка идентификатора созданного и направленного чек-листа
        assertNotNull(actualResponse);
        assertEquals("checklist-submitted-123", actualResponse.getChecklistId());
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.5 НЕГАТИВНЫЙ КЕЙС: Попытка создания чек-листа при наличии активного процесса (409)")
    public void testCreateChecklistConflict() {
        // Arrange: подготовка запроса для организации, у которой уже запущен параллельный чек-лист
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

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-active-409"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
        assertNull(actualResponse.getNumber());
        assertNull(actualResponse.getDate());
        assertEquals(ChecklistDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());
        assertEquals("АО «Уральский-Банк»", actualResponse.getBankName());
        assertNotNull(actualResponse.getPriorityIndustries());
        assertEquals(0, actualResponse.getPriorityIndustries().size());
        assertEquals(java.math.BigDecimal.valueOf(5000000), actualResponse.getMinimumParticipationAmount());
        assertEquals("До 15% капитала банка", actualResponse.getMaxBorrowerLimit());
        assertEquals("КС + 5 п.п.", actualResponse.getMaxSubparticipationRate());
        assertEquals(true, actualResponse.getLongTermParticipation());
        assertEquals(true, actualResponse.getTrancheBParticipation());
        assertEquals(true, actualResponse.getInvestmentStageParticipation());
        assertEquals(true, actualResponse.getProjectRiskReadiness());
        assertEquals("Залог основных активов проекта", actualResponse.getAcceptableSecurity());
    }

    @Test
    @DisplayName("ЧТЗ_7.4.2.3 Успешное получение отправленного чек-листа в статусе SUBMITTED (GET)")
    public void testGetSubmittedChecklistDetailsSuccess() {
        // Arrange: подготовка данных отправленного чек-листа, открываемого в режиме просмотра
        ChecklistDetailsResponse expectedResponse = new ChecklistDetailsResponse();
        expectedResponse.setId("checklist-submitted-123");
        expectedResponse.setNumber("CL-2026-001");
        expectedResponse.setDate("20.10.2026");
        expectedResponse.setStatus(ChecklistDetailsResponse.StatusEnum.SUBMITTED);
        expectedResponse.setBankName("АО «Уральский-Банк»");
        expectedResponse.setPriorityIndustries(List.of("Промышленность"));
        expectedResponse.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        expectedResponse.setMaxBorrowerLimit("До 15% капитала банка");
        expectedResponse.setMaxSubparticipationRate("КС + 5 п.п.");
        expectedResponse.setLongTermParticipation(true);
        expectedResponse.setTrancheBParticipation(true);
        expectedResponse.setInvestmentStageParticipation(true);
        expectedResponse.setProjectRiskReadiness(true);
        expectedResponse.setAcceptableSecurity("Залог основных активов проекта");

        wireMockServer.stubFor(get(urlPathEqualTo(
                "/api/subparticipation/checklists/checklist-submitted-123"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение карточки ранее направленного чек-листа
        ChecklistDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", "checklist-submitted-123")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(200)
                .extract()
                .as(ChecklistDetailsResponse.class);

        // Assert: проверка статуса отправленного чек-листа и сохранённых данных формы
        assertNotNull(actualResponse);
        assertEquals("checklist-submitted-123", actualResponse.getId());
        assertEquals("CL-2026-001", actualResponse.getNumber());
        assertEquals("20.10.2026", actualResponse.getDate());
        assertEquals(ChecklistDetailsResponse.StatusEnum.SUBMITTED, actualResponse.getStatus());
        assertEquals("АО «Уральский-Банк»", actualResponse.getBankName());
        assertEquals("Промышленность", actualResponse.getPriorityIndustries().getFirst());
        assertEquals(java.math.BigDecimal.valueOf(5000000), actualResponse.getMinimumParticipationAmount());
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.4.2.7 Успешное направление чек-листа со статусом SUBMITTED (PUT)")
    public void testSubmitChecklistDraftSuccess() {
        // Arrange: подготовка заполненного черновика для направления на рассмотрение
        ChecklistUpdateRequest requestBody = new ChecklistUpdateRequest();
        requestBody.setStatus(ChecklistUpdateRequest.StatusEnum.SUBMITTED);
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Act: направление ранее сохранённого черновика на рассмотрение
        given()
                .contentType(ContentType.JSON)
                .queryParam("partnerId", "partner-123")
                .body(requestBody)
                .when()
                .put("/api/subparticipation/checklists/{checklistId}", "checklist-123")
                .then()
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
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(6000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 4 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(false);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(false);
        requestBody.setAcceptableSecurity("Поручительство спонсора проекта");

        wireMockServer.stubFor(put(urlPathEqualTo("/api/subparticipation/checklists/checklist-locked-409"))
                .withQueryParam("partnerId", equalTo("partner-123"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
    @DisplayName("ЧТЗ_7.4.2.1 Успешное получение пустого реестра чек-листов (GET)")
    public void testGetEmptyChecklistsRegistrySuccess() {
        // Arrange: подготовка ответа для организации, у которой ещё нет чек-листов
        ChecklistsResponse expectedResponse = new ChecklistsResponse();
        expectedResponse.setChecklists(Collections.emptyList());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение реестра чек-листов с обязательным параметром организации
        ChecklistsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/checklists")
                .then()
                .statusCode(200)
                .extract()
                .as(ChecklistsResponse.class);

        // Assert: проверка, что пустой реестр возвращается как пустой массив
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getChecklists());
        assertEquals(0, actualResponse.getChecklists().size());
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

        ProjectSummary unavailableItem = new ProjectSummary();
        unavailableItem.setId("102");
        unavailableItem.setName("Синдицированное финансирование девелоперского проекта");
        unavailableItem.setStatus(ProjectSummary.StatusEnum.UNAVAILABLE);
        unavailableItem.setDescription("Проект предусматривает организацию синдицированного финансирования");

        ProjectsResponse expectedResponse = new ProjectsResponse();
        expectedResponse.setProjects(List.of(summaryItem, unavailableItem));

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
        assertEquals(2, actualResponse.getProjects().size());

        ProjectSummary actualItem = actualResponse.getProjects().getFirst();
        assertEquals("101", actualItem.getId());
        assertEquals(ProjectSummary.StatusEnum.AVAILABLE, actualItem.getStatus());
        assertEquals("Строительство индустриального парка", actualItem.getName());

        ProjectSummary actualUnavailableItem = actualResponse.getProjects().get(1);
        assertEquals("102", actualUnavailableItem.getId());
        assertEquals(ProjectSummary.StatusEnum.UNAVAILABLE, actualUnavailableItem.getStatus());
        assertEquals("Синдицированное финансирование девелоперского проекта", actualUnavailableItem.getName());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.1 Успешное получение пустого списка проектов (GET)")
    public void testGetEmptyProjectsRegistrySuccess() {
        // Arrange: подготовка ответа для организации, которой пока не доступны проекты
        ProjectsResponse expectedResponse = new ProjectsResponse();
        expectedResponse.setProjects(Collections.emptyList());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение списка проектов для выбранной организации
        ProjectsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectsResponse.class);

        // Assert: проверка, что отсутствие проектов возвращается пустым массивом
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getProjects());
        assertEquals(0, actualResponse.getProjects().size());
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
        expectedResponse.setImageUrl("https://example.com/project.jpg");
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
        assertEquals("Строительство индустриального парка", actualResponse.getName());
        assertEquals("AVAILABLE", actualResponse.getStatus());
        assertEquals("Проект предусматривает строительство современного индустриального парка класса А",
                actualResponse.getDescription());
        assertEquals(java.math.BigDecimal.valueOf(1000000000), actualResponse.getTotalCost());
        assertEquals("RUB", actualResponse.getCurrency());
        assertEquals(60, actualResponse.getFundingPeriod());
        assertEquals(java.math.BigDecimal.valueOf(750000000), actualResponse.getLoanAmount());
        assertEquals("Инвестиционный проект", actualResponse.getProjectType());
        assertEquals("Промышленность", actualResponse.getIndustry());
        assertEquals("Московская область", actualResponse.getLocation());
        assertEquals("АО «Инвестор»", actualResponse.getBeneficiary());
        assertEquals(java.time.LocalDate.parse("2026-01-01"), actualResponse.getStartDate());
        assertEquals(java.time.LocalDate.parse("2030-12-31"), actualResponse.getEndDate());
        assertEquals(List.of("ВЭБ.РФ", "АО Банк"), actualResponse.getParticipants());
        assertEquals(java.math.BigDecimal.valueOf(6.75), actualResponse.getInterestRate());
        assertEquals("Развитие инфраструктуры", actualResponse.getEconomyDirection());
        assertEquals("ООО «Проект»", actualResponse.getBorrower());
        assertEquals("Строительство", actualResponse.getProjectPhase());
        assertEquals(java.time.LocalDate.parse("2028-12-31"), actualResponse.getPlannedCommissioningDate());
        assertNull(actualResponse.getActualCommissioningDate());
        assertEquals("https://example.com/project.jpg", actualResponse.getImageUrl());
        assertNotNull(actualResponse.getTranches());
        assertEquals(1, actualResponse.getTranches().size());
        ProjectTrancheSummary actualTranche = actualResponse.getTranches().getFirst();
        assertEquals("tranche-1", actualTranche.getId());
        assertEquals("Транш A", actualTranche.getName());
        assertEquals(java.math.BigDecimal.valueOf(150000000), actualTranche.getAmount());
        assertEquals(java.math.BigDecimal.valueOf(6.75), actualTranche.getInterestRate());
        assertEquals(36, actualTranche.getLoanTerm());
        assertEquals(java.math.BigDecimal.valueOf(100000000), actualTranche.getCurrentDebt());
        assertEquals("AVAILABLE", actualTranche.getStatus());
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
        assertEquals(TrancheDetailsResponse.StatusEnum.AVAILABLE, actualResponse.getStatus());
        assertEquals(expectedResponse.getInterestRate(), actualResponse.getInterestRate());
        assertEquals(0, expectedResponse.getCreditLimit().compareTo(actualResponse.getCreditLimit()));
        assertEquals("RUB", actualResponse.getCurrency());
        assertEquals("31.03.2028", actualResponse.getLoanEndDate());
        assertEquals(0, expectedResponse.getMinimumParticipationAmount().compareTo(actualResponse.getMinimumParticipationAmount()));
        assertEquals(0, expectedResponse.getAvailableParticipationAmount().compareTo(actualResponse.getAvailableParticipationAmount()));
        assertEquals("101", actualResponse.getProjectId());
        assertNotNull(actualResponse.getCollateral());
        assertEquals(expectedResponse.getCollateral(), actualResponse.getCollateral());
        assertEquals(expectedResponse.getGracePeriod(), actualResponse.getGracePeriod());
        assertEquals("Ежемесячно, равными долями, начиная с 7-го месяца", actualResponse.getPrincipalRepayment());
        assertEquals("Ежемесячно, не позднее 25-го числа", actualResponse.getInterestPayment());
        assertEquals("31.03.2028", actualResponse.getFirstPaymentDate());
        assertEquals("31.03.2028", actualResponse.getFinalRepaymentDate());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.5 НЕГАТИВНЫЙ КЕЙС: Запрос данных транша, недоступного пользователю (403)")
    public void testGetProjectTrancheDetailsForbidden() {
        // Arrange: эмуляция недоступности выбранного транша для указанной организации
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101/tranches/1"))
                .withQueryParam("partner", equalTo("partner-restricted-403"))
                .willReturn(aResponse()
                        .withStatus(403)));

        // Act: получение данных транша для организации, которой он недоступен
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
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

    @Test
    @DisplayName("ЧТЗ_7.5.2.8 Успешное получение структуры и файлов досье проекта (GET)")
    public void testGetProjectDossierSuccess() {
        // Arrange: подготовка иерархии досье и связанных с ней файлов согласно примеру OpenAPI
        DossierStructureItem creditAgreements = new DossierStructureItem()
                .id(2)
                .code("CREDIT_AGREEMENTS")
                .title("Кредитные договоры")
                .alias("creditAgreements")
                .type("DOCUMENT_SET")
                .partner(12345)
                .children(List.of());
        DossierStructureItem creditDocuments = new DossierStructureItem()
                .id(1)
                .code("CREDIT_DOCUMENTS")
                .title("Кредитно-обеспечительная документация")
                .alias("creditDocuments")
                .type("SECTION")
                .partner(12345)
                .children(List.of(creditAgreements));

        DossierDocumentFile newDocument = new DossierDocumentFile()
                .id("file-101")
                .name("Кредитный договор.pdf")
                .code("CREDIT_AGREEMENT")
                .typeId("PDF")
                .viewed(false)
                .other(new DossierDocumentFileOther().structureItems(List.of(1, 2)));
        DossierDocumentFile viewedDocument = new DossierDocumentFile()
                .id("file-102")
                .name("График платежей.xlsx")
                .code("PAYMENT_SCHEDULE")
                .typeId("XLSX")
                .viewed(true)
                .other(new DossierDocumentFileOther().structureItems(List.of(2)));
        ProjectDossierResponse expectedResponse = new ProjectDossierResponse()
                .structure(List.of(creditDocuments))
                .files(List.of(newDocument, viewedDocument));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101/dossier"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение структуры и перечня файлов досье выбранного проекта
        ProjectDossierResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/{projectId}/dossier")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectDossierResponse.class);

        // Assert: проверка дерева структуры, связей файлов с разделами и признаков просмотра
        assertNotNull(actualResponse);
        assertEquals(1, actualResponse.getStructure().size());
        DossierStructureItem actualRoot = actualResponse.getStructure().get(0);
        assertEquals(Integer.valueOf(1), actualRoot.getId());
        assertEquals("Кредитно-обеспечительная документация", actualRoot.getTitle());
        assertEquals(1, actualRoot.getChildren().size());
        assertEquals(Integer.valueOf(2), actualRoot.getChildren().get(0).getId());
        assertEquals("Кредитные договоры", actualRoot.getChildren().get(0).getTitle());
        assertEquals(2, actualResponse.getFiles().size());
        assertEquals("file-101", actualResponse.getFiles().get(0).getId());
        assertEquals(Boolean.FALSE, actualResponse.getFiles().get(0).getViewed());
        assertEquals(List.of(1, 2), actualResponse.getFiles().get(0).getOther().getStructureItems());
        assertEquals("file-102", actualResponse.getFiles().get(1).getId());
        assertEquals(Boolean.TRUE, actualResponse.getFiles().get(1).getViewed());
        assertEquals(List.of(2), actualResponse.getFiles().get(1).getOther().getStructureItems());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.8 Успешное получение пустого досье проекта (GET)")
    public void testGetProjectDossierEmptySuccess() {
        // Arrange: досье отсутствует, поэтому API возвращает пустые массивы структуры и файлов
        ProjectDossierResponse expectedResponse = new ProjectDossierResponse()
                .structure(List.of())
                .files(List.of());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/101/dossier"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение пустого досье проекта
        ProjectDossierResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/{projectId}/dossier")
                .then()
                .statusCode(200)
                .extract()
                .as(ProjectDossierResponse.class);

        // Assert: проверка наличия пустых массивов, определённых контрактом
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getStructure());
        assertNotNull(actualResponse.getFiles());
        assertEquals(0, actualResponse.getStructure().size());
        assertEquals(0, actualResponse.getFiles().size());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.9 Успешная фиксация просмотра документа досье (POST)")
    public void testMarkDossierDocumentViewedSuccess() {
        // Arrange: фиксация успешного скачивания документа для указанной организации
        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/dossier/file-101"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(204)));

        // Act: отправка запроса о просмотре документа досье
        given()
                .pathParam("documentId", "file-101")
                .queryParam("partner", "partner-123")
                .when()
                .post("/api/subparticipation/dossier/{documentId}")
                .then()
                // Assert: успешная фиксация возвращает 204 без тела ответа
                .statusCode(204);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.9 НЕГАТИВНЫЙ КЕЙС: Фиксация просмотра без организации (400)")
    public void testMarkDossierDocumentViewedWithoutPartnerReturnsBadRequest() {
        // Arrange: настройка ответа для запроса без обязательного идентификатора организации
        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/dossier/file-101"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка запроса фиксации просмотра без обязательного параметра partner
        given()
                .pathParam("documentId", "file-101")
                .when()
                .post("/api/subparticipation/dossier/{documentId}")
                .then()
                // Assert: отсутствие обязательного параметра partner приводит к ответу 400
                .statusCode(400);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.10 Успешное направление запроса дополнительной информации по досье (POST)")
    public void testRequestDossierMoreInfoSuccess() {
        // Arrange: формирование запроса с обязательными идентификаторами организации, проекта и комментарием
        DossierMoreInfoRequest requestBody = new DossierMoreInfoRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setProjectId("101");
        requestBody.setComment("Просим предоставить актуальный график погашения и документы по обеспечению.");

        wireMockServer.stubFor(post(urlEqualTo("/api/subparticipation/dossier/request-more-info"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(201)));

        // Act: направление запроса дополнительной информации по выбранному проекту
        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/subparticipation/dossier/request-more-info")
                .then()
                // Assert: зарегистрированный запрос завершается ответом 201 Created без тела
                .statusCode(201);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.10 НЕГАТИВНЫЙ КЕЙС: Запрос дополнительной информации с пустым комментарием (400)")
    public void testRequestDossierMoreInfoWithBlankCommentReturnsBadRequest() {
        // Arrange: подготовка запроса с комментарием, состоящим только из пробелов
        DossierMoreInfoRequest requestBody = new DossierMoreInfoRequest();
        requestBody.setPartnerId("partner-123");
        requestBody.setProjectId("101");
        requestBody.setComment("   ");

        wireMockServer.stubFor(post(urlEqualTo("/api/subparticipation/dossier/request-more-info"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: направление запроса с невалидным пустым комментарием
        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/api/subparticipation/dossier/request-more-info")
                .then()
                // Assert: комментарий без значимых символов не соответствует контракту
                .statusCode(400);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.11 Успешное получение данных для формы заявления на индикативные условия (GET)")
    public void testGetIndicativeRequestContextSuccess() {
        // Arrange: формирование актуальных данных проекта и доступных для выбора траншей
        IndicativeRequestContextTranche firstTranche = new IndicativeRequestContextTranche()
                .trancheId("tranche-1")
                .trancheName("Транш А")
                .currentDebt(java.math.BigDecimal.valueOf(300_000_000_000L))
                .indicativeRate("16,5% годовых")
                .financingTerm(36)
                .minimumParticipationAmount(java.math.BigDecimal.valueOf(250_000))
                .availableParticipationAmount(java.math.BigDecimal.valueOf(30_000_000));
        IndicativeRequestContextTranche secondTranche = new IndicativeRequestContextTranche()
                .trancheId("tranche-2")
                .trancheName("Транш Б")
                .currentDebt(java.math.BigDecimal.valueOf(200_000_000_000L))
                .indicativeRate("15,8% годовых")
                .financingTerm(24)
                .minimumParticipationAmount(java.math.BigDecimal.valueOf(250_000))
                .availableParticipationAmount(java.math.BigDecimal.valueOf(20_000_000));
        IndicativeRequestContextResponse expectedResponse = new IndicativeRequestContextResponse()
                .projectName("Строительство индустриального парка")
                .tranches(List.of(firstTranche, secondTranche));

        wireMockServer.stubFor(get(urlPathEqualTo(
                "/api/subparticipation/projects/101/indicative-request-context"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение данных проекта и списка траншей для заполнения заявления
        IndicativeRequestContextResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("projectId", "101")
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/projects/{projectId}/indicative-request-context")
                .then()
                .statusCode(200)
                .extract()
                .as(IndicativeRequestContextResponse.class);

        // Assert: проверка данных проекта и параметров каждого доступного транша
        assertNotNull(actualResponse);
        assertEquals(expectedResponse.getProjectName(), actualResponse.getProjectName());
        assertEquals(2, actualResponse.getTranches().size());
        assertEquals("tranche-1", actualResponse.getTranches().get(0).getTrancheId());
        assertEquals("Транш А", actualResponse.getTranches().get(0).getTrancheName());
        assertEquals(0, expectedResponse.getTranches().get(0).getCurrentDebt()
                .compareTo(actualResponse.getTranches().get(0).getCurrentDebt()));
        assertEquals("16,5% годовых", actualResponse.getTranches().get(0).getIndicativeRate());
        assertEquals(Integer.valueOf(36), actualResponse.getTranches().get(0).getFinancingTerm());
        assertEquals(0, expectedResponse.getTranches().get(0).getMinimumParticipationAmount()
                .compareTo(actualResponse.getTranches().get(0).getMinimumParticipationAmount()));
        assertEquals(0, expectedResponse.getTranches().get(0).getAvailableParticipationAmount()
                .compareTo(actualResponse.getTranches().get(0).getAvailableParticipationAmount()));
        assertEquals("tranche-2", actualResponse.getTranches().get(1).getTrancheId());
        assertEquals("Транш Б", actualResponse.getTranches().get(1).getTrancheName());
        assertEquals(0, expectedResponse.getTranches().get(1).getCurrentDebt()
                .compareTo(actualResponse.getTranches().get(1).getCurrentDebt()));
        assertEquals("15,8% годовых", actualResponse.getTranches().get(1).getIndicativeRate());
        assertEquals(Integer.valueOf(24), actualResponse.getTranches().get(1).getFinancingTerm());
        assertEquals(0, expectedResponse.getTranches().get(1).getMinimumParticipationAmount()
                .compareTo(actualResponse.getTranches().get(1).getMinimumParticipationAmount()));
        assertEquals(0, expectedResponse.getTranches().get(1).getAvailableParticipationAmount()
                .compareTo(actualResponse.getTranches().get(1).getAvailableParticipationAmount()));
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.11 НЕГАТИВНЫЙ КЕЙС: Получение формы без доступа к досье проекта (409)")
    public void testGetIndicativeRequestContextWithoutDossierAccessReturnsConflict() {
        // Arrange: имитация отсутствия доступа к досье, при котором заявление недоступно
        wireMockServer.stubFor(get(urlPathEqualTo(
                "/api/subparticipation/projects/101/indicative-request-context"))
                .withQueryParam("partner", equalTo("partner-without-dossier"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: запрос данных формы для проекта, доступ к досье которого не предоставлен
        given()
                .pathParam("projectId", "101")
                .queryParam("partner", "partner-without-dossier")
                .when()
                .get("/api/subparticipation/projects/{projectId}/indicative-request-context")
                .then()
                // Assert: отсутствие доступа к досье блокирует переход к подаче заявления
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.12 Успешное направление заявления на предоставление индикативных условий (POST)")
    public void testCreateIndicativeRequestSuccess() {
        // Arrange: подготовка заявления по двум доступным траншам с допустимыми суммами участия
        IndicativeRequestCreateRequest requestBody = new IndicativeRequestCreateRequest()
                .projectId("101")
                .tranches(List.of(
                        new IndicativeRequestCreateTranche()
                                .trancheId("tranche-1")
                                .participationAmount(java.math.BigDecimal.valueOf(10_000_000)),
                        new IndicativeRequestCreateTranche()
                                .trancheId("tranche-2")
                                .participationAmount(java.math.BigDecimal.valueOf(15_000_000))));
        CreateIndicativeRequestResponse expectedResponse = new CreateIndicativeRequestResponse()
                .participationId("participation-123");

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/indicative-requests"))
                .withQueryParam("partner", equalTo("partner-123"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: отправка заявления по выбранным траншам от имени организации
        CreateIndicativeRequestResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/indicative-requests")
                .then()
                // Assert: заявление создано, идентификатор записи в реестре получен
                .statusCode(200)
                .extract()
                .as(CreateIndicativeRequestResponse.class);

        assertNotNull(actualResponse);
        assertEquals("participation-123", actualResponse.getParticipationId());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.12 НЕГАТИВНЫЙ КЕЙС: Сумма участия ниже минимальной (400)")
    public void testCreateIndicativeRequestWithAmountBelowMinimumReturnsBadRequest() {
        // Arrange: подготовка заявления с суммой участия ниже минимума, указанного для транша
        IndicativeRequestCreateRequest requestBody = new IndicativeRequestCreateRequest()
                .projectId("101")
                .tranches(List.of(new IndicativeRequestCreateTranche()
                        .trancheId("tranche-1")
                        .participationAmount(java.math.BigDecimal.valueOf(100_000))));

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/indicative-requests"))
                .withQueryParam("partner", equalTo("partner-123"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: отправка заявления с суммой ниже минимально допустимой
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/indicative-requests")
                .then()
                // Assert: нарушение ограничения по сумме возвращает 400 Bad Request
                .statusCode(400);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.12 НЕГАТИВНЫЙ КЕЙС: Направление заявления без доступа к досье (409)")
    public void testCreateIndicativeRequestWithoutDossierAccessReturnsConflict() {
        // Arrange: формирование корректного заявления при отсутствии доступа к досье проекта
        IndicativeRequestCreateRequest requestBody = new IndicativeRequestCreateRequest()
                .projectId("101")
                .tranches(List.of(new IndicativeRequestCreateTranche()
                        .trancheId("tranche-1")
                        .participationAmount(java.math.BigDecimal.valueOf(10_000_000))));

        wireMockServer.stubFor(post(urlPathEqualTo("/api/subparticipation/indicative-requests"))
                .withQueryParam("partner", equalTo("partner-without-dossier"))
                .withRequestBody(equalToJson(
                        com.github.tomakehurst.wiremock.common.Json.write(requestBody)))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Act: отправка корректного заявления организацией без предоставленного доступа к досье
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-without-dossier")
                .body(requestBody)
                .when()
                .post("/api/subparticipation/indicative-requests")
                .then()
                // Assert: отсутствие доступа к досье блокирует создание заявления
                .statusCode(409);
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.13 Успешное получение реестра сделок субучастия (GET)")
    public void testGetParticipationsSuccess() {
        // Arrange: подготовка записей реестра на разных этапах процесса, по одному траншу в каждой сделке
        ParticipationSummary indicativeRequest = new ParticipationSummary()
                .participationId("participation-123")
                .number("ЗИУ-000123")
                .date("21.09.2026")
                .projectName("Строительство индустриального парка")
                .tranches(List.of(new ParticipationTranche()
                        .trancheId("tranche-1")
                        .trancheType("Транш А")
                        .participationAmount(java.math.BigDecimal.valueOf(10_000_000))))
                .stage(ParticipationSummary.StageEnum.INDICATIVE_REQUEST)
                .status(ParticipationSummary.StatusEnum.INDICATIVE_REQUEST_SUBMITTED);
        ParticipationSummary indicativeTerms = new ParticipationSummary()
                .participationId("participation-124")
                .number("ЗИУ-000124")
                .date("22.09.2026")
                .projectName("Строительство индустриального парка")
                .tranches(List.of(new ParticipationTranche()
                        .trancheId("tranche-2")
                        .trancheType("Транш Б")
                        .participationAmount(java.math.BigDecimal.valueOf(15_000_000))))
                .stage(ParticipationSummary.StageEnum.INDICATIVE_TERMS)
                .status(ParticipationSummary.StatusEnum.INDICATIVE_TERMS_PROVIDED);
        ParticipationsResponse expectedResponse = new ParticipationsResponse()
                .participations(List.of(indicativeRequest, indicativeTerms));

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/deals"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение полного реестра сделок выбранной организации
        ParticipationsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/deals")
                .then()
                .statusCode(200)
                .extract()
                .as(ParticipationsResponse.class);

        // Assert: проверка записей реестра, этапов, статусов и данных траншей
        assertNotNull(actualResponse);
        assertEquals(2, actualResponse.getParticipations().size());
        assertEquals("participation-123", actualResponse.getParticipations().get(0).getParticipationId());
        assertEquals(ParticipationSummary.StageEnum.INDICATIVE_REQUEST,
                actualResponse.getParticipations().get(0).getStage());
        assertEquals(ParticipationSummary.StatusEnum.INDICATIVE_REQUEST_SUBMITTED,
                actualResponse.getParticipations().get(0).getStatus());
        assertEquals(1, actualResponse.getParticipations().get(0).getTranches().size());
        assertEquals("tranche-1", actualResponse.getParticipations().get(0).getTranches().get(0).getTrancheId());
        assertEquals(0, java.math.BigDecimal.valueOf(10_000_000)
                .compareTo(actualResponse.getParticipations().get(0).getTranches().get(0).getParticipationAmount()));
        assertEquals("participation-124", actualResponse.getParticipations().get(1).getParticipationId());
        assertEquals(ParticipationSummary.StageEnum.INDICATIVE_TERMS,
                actualResponse.getParticipations().get(1).getStage());
        assertEquals(ParticipationSummary.StatusEnum.INDICATIVE_TERMS_PROVIDED,
                actualResponse.getParticipations().get(1).getStatus());
        assertEquals(1, actualResponse.getParticipations().get(1).getTranches().size());
        assertEquals("tranche-2", actualResponse.getParticipations().get(1).getTranches().get(0).getTrancheId());
        assertEquals(0, java.math.BigDecimal.valueOf(15_000_000)
                .compareTo(actualResponse.getParticipations().get(1).getTranches().get(0).getParticipationAmount()));
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.13 Успешное получение пустого реестра сделок субучастия (GET)")
    public void testGetParticipationsEmptySuccess() {
        // Arrange: организация ещё не имеет зарегистрированных сделок субучастия
        ParticipationsResponse expectedResponse = new ParticipationsResponse()
                .participations(List.of());

        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/deals"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Act: получение реестра без записей
        ParticipationsResponse actualResponse = given()
                .queryParam("partner", "partner-123")
                .when()
                .get("/api/subparticipation/deals")
                .then()
                .statusCode(200)
                .extract()
                .as(ParticipationsResponse.class);

        // Assert: API возвращает пустой массив записей
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getParticipations());
        assertEquals(0, actualResponse.getParticipations().size());
    }

    @Test
    @DisplayName("ЧТЗ_7.5.2.13 НЕГАТИВНЫЙ КЕЙС: Получение реестра без организации (400)")
    public void testGetParticipationsWithoutPartnerReturnsBadRequest() {
        // Arrange: настройка ответа для запроса без обязательного идентификатора организации
        wireMockServer.stubFor(get(urlPathEqualTo("/api/subparticipation/deals"))
                .willReturn(aResponse()
                        .withStatus(400)));

        // Act: запрос реестра без обязательного параметра partner
        given()
                .when()
                .get("/api/subparticipation/deals")
                .then()
                // Assert: отсутствие partner приводит к ответу 400 Bad Request
                .statusCode(400);
    }

}
