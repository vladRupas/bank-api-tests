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

    @Test
    @DisplayName("ИШД_7.1.13 Успешное получение списка чек-листов организации из внутреннего контура (GET)")
    public void testGetEsbChecklistsList() {
        // Подготовка кратких сведений о чек-листе (черновике) на основе контракта ИШД
        org.example.bank.dto.esb.ChecklistSummary checklistSummary = new org.example.bank.dto.esb.ChecklistSummary();
        checklistSummary.setId("checklist-123");
        checklistSummary.setNumber(null);
        checklistSummary.setDate(null);
        checklistSummary.setPriorityIndustries(List.of("Промышленность"));
        checklistSummary.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        // Установка статуса черновика через сгенерированное плагином перечисление StatusEnum
        checklistSummary.setStatus(org.example.bank.dto.esb.ChecklistSummary.StatusEnum.DRAFT);

        // Формирование итогового объекта ответа реестра чек-листов
        org.example.bank.dto.esb.ChecklistsResponse expectedResponse = new org.example.bank.dto.esb.ChecklistsResponse();
        expectedResponse.setChecklists(List.of(checklistSummary));

        // Конфигурация заглушки WireMock для эндпоинта получения реестра чек-листов
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение HTTP GET запроса через RestAssured и десериализация в DTO-модель шины
        org.example.bank.dto.esb.ChecklistsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/checklists")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.ChecklistsResponse.class);

        // Верификация полей ответа на соответствие переданным в виртуальный сервер данным
        assertNotNull(actualResponse);
        assertNotNull(actualResponse.getChecklists());
        assertEquals(1, actualResponse.getChecklists().size());

        org.example.bank.dto.esb.ChecklistSummary actualChecklist = actualResponse.getChecklists().getFirst();
        assertEquals("checklist-123", actualChecklist.getId());
        org.junit.jupiter.api.Assertions.assertNull(actualChecklist.getNumber());
        org.junit.jupiter.api.Assertions.assertNull(actualChecklist.getDate());
        assertEquals(1, actualChecklist.getPriorityIndustries().size());
        assertEquals("Промышленность", actualChecklist.getPriorityIndustries().getFirst());
        assertEquals(java.math.BigDecimal.valueOf(5000000), actualChecklist.getMinimumParticipationAmount());
        assertEquals(org.example.bank.dto.esb.ChecklistSummary.StatusEnum.DRAFT, actualChecklist.getStatus());
    }

    @Test
    @DisplayName("ИШД_7.1.14 НЕГАТИВНЫЙ КЕЙС: Отсутствие прав на просмотр реестра чек-листов организации (403)")
    public void testGetEsbChecklistsForbidden() {
        // Конфигурация заглушки WireMock для симуляции ошибки доступа 403 Forbidden
        wireMockServer.stubFor(get(urlPathEqualTo("/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-restricted-403"))
                .willReturn(aResponse()
                        .withStatus(403)));

        // Отправка GET-запроса для организации с ограниченным доступом и верификация код-статуса 403
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-restricted-403")
                .when()
                .get("/subparticipation/checklists")
                .then()
                .statusCode(403);
    }

    @Test
    @DisplayName("ИШД_7.1.15 Успешное создание нового чек-листа организации во внутреннем контуре (POST)")
    public void testCreateEsbChecklist() {
        // 1. Формирование тела POST-запроса с инвестиционными параметрами банка
        org.example.bank.dto.esb.ChecklistCreateRequest requestBody = new org.example.bank.dto.esb.ChecklistCreateRequest();
        // Установка целевого статуса через сгенерированное плагином перечисление
        requestBody.setStatus(org.example.bank.dto.esb.ChecklistCreateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(List.of("Промышленность", "Инфраструктура"));
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 5 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(true);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(true);
        requestBody.setAcceptableSecurity("Залог основных активов проекта, поручительство спонсора проекта");

        // 2. Подготовка эталонного объекта ответа с идентификатором нового чек-листа
        org.example.bank.dto.esb.CreateChecklistResponse expectedResponse = new org.example.bank.dto.esb.CreateChecklistResponse();
        expectedResponse.setChecklistId("checklist-generated-abc-777");

        // 3. Конфигурация заглушки WireMock для эндпоинта создания чек-листа
        wireMockServer.stubFor(post(urlPathEqualTo("/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // 4. Выполнение HTTP POST запроса и передача JSON-тела через RestAssured
        org.example.bank.dto.esb.CreateChecklistResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-123")
                .body(requestBody)
                .when()
                .post("/subparticipation/checklists")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.CreateChecklistResponse.class);

        // 5. Проверка возвращаемого значения checklistId на соответствие контракту
        assertNotNull(actualResponse);
        assertEquals("checklist-generated-abc-777", actualResponse.getChecklistId());
    }

    @Test
    @DisplayName("ИШД_7.1.16 НЕГАТИВНЫЙ КЕЙС: Создание чек-листа при наличии активного чек-листа в работе (409)")
    public void testCreateEsbChecklistConflict() {
        // 1. Формирование тела POST-запроса с инвестиционными параметрами банка
        org.example.bank.dto.esb.ChecklistCreateRequest requestBody = new org.example.bank.dto.esb.ChecklistCreateRequest();
        requestBody.setStatus(org.example.bank.dto.esb.ChecklistCreateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(List.of("Промышленность"));
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 5 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(true);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(true);
        requestBody.setAcceptableSecurity("Залог основных активов проекта");

        // 2. Конфигурация заглушки WireMock для симуляции бизнес-конфликта 409 Conflict
        wireMockServer.stubFor(post(urlPathEqualTo("/subparticipation/checklists"))
                .withQueryParam("partner", equalTo("partner-with-active-checklist"))
                .willReturn(aResponse()
                        .withStatus(409)));

        // 3. Отправка POST-запроса через RestAssured и верификация получения статус-кода 409
        given()
                .contentType(ContentType.JSON)
                .queryParam("partner", "partner-with-active-checklist")
                .body(requestBody)
                .when()
                .post("/subparticipation/checklists")
                .then()
                .statusCode(409);
    }

    @Test
    @DisplayName("ИШД_7.1.17 Успешное получение детальных данных чек-листа из внутреннего контура (GET)")
    public void testGetEsbChecklistDetails() {
        String targetChecklistId = "checklist-123";

        // Подготовка эталонного объекта ответа со всеми анкетными данными банка
        org.example.bank.dto.esb.ChecklistDetailsResponse expectedResponse = new org.example.bank.dto.esb.ChecklistDetailsResponse();
        expectedResponse.setId(targetChecklistId);
        expectedResponse.setNumber(null);
        expectedResponse.setDate(null);
        expectedResponse.setStatus(org.example.bank.dto.esb.ChecklistDetailsResponse.StatusEnum.DRAFT);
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

        // Конфигурация заглушки WireMock с подстановкой path и query параметров
        wireMockServer.stubFor(get(urlEqualTo("/subparticipation/checklists/" + targetChecklistId + "?partner=partner-123"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(com.github.tomakehurst.wiremock.common.Json.write(expectedResponse))));

        // Выполнение HTTP GET запроса через RestAssured и десериализация в DTO-модель
        org.example.bank.dto.esb.ChecklistDetailsResponse actualResponse = given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", targetChecklistId)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(200)
                .extract()
                .as(org.example.bank.dto.esb.ChecklistDetailsResponse.class);

        // Верификация детальной структуры полей полученного чек-листа
        assertNotNull(actualResponse);
        assertEquals(targetChecklistId, actualResponse.getId());
        org.junit.jupiter.api.Assertions.assertNull(actualResponse.getNumber());
        org.junit.jupiter.api.Assertions.assertNull(actualResponse.getDate());
        assertEquals(org.example.bank.dto.esb.ChecklistDetailsResponse.StatusEnum.DRAFT, actualResponse.getStatus());
        assertEquals("АО «Уральский-Банк»", actualResponse.getBankName());
        assertEquals(java.math.BigDecimal.valueOf(5000000), actualResponse.getMinimumParticipationAmount());
        assertEquals(true, actualResponse.getLongTermParticipation());
    }

    @Test
    @DisplayName("ИШД_7.1.18 НЕГАТИВНЫЙ КЕЙС: Чек-лист во внутреннем контуре не найден (404)")
    public void testGetEsbChecklistDetailsNotFound() {
        String nonExistentChecklistId = "checklist-not-found-999";

        // Конфигурация заглушки WireMock для симуляции ошибки 404 Not Found
        wireMockServer.stubFor(get(urlEqualTo("/subparticipation/checklists/" + nonExistentChecklistId + "?partner=partner-123"))
                .willReturn(aResponse()
                        .withStatus(404)));

        // Выполнение запроса с несуществующим ID чек-листа и верификация получения статус-кода 404
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", nonExistentChecklistId)
                .queryParam("partner", "partner-123")
                .when()
                .get("/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("ИШД_7.1.19 Успешное обновление данных существующего чек-листа (PUT)")
    public void testUpdateEsbChecklist() {
        String targetChecklistId = "checklist-123";

        // Формирование тела PUT-запроса с изменёнными параметрами чек-листа
        org.example.bank.dto.esb.ChecklistUpdateRequest requestBody = new org.example.bank.dto.esb.ChecklistUpdateRequest();
        requestBody.setStatus(org.example.bank.dto.esb.ChecklistUpdateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк» (Обновлено)");
        requestBody.setPriorityIndustries(List.of("Промышленность"));
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(6000000)); // Изменили сумму
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 4 п.п."); // Изменили ставку
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(true);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(true);
        requestBody.setAcceptableSecurity("Залог основных активов проекта");

        // Конфигурация заглушки WireMock для PUT-запроса (возвращает статус 200 без тела)
        wireMockServer.stubFor(put(urlEqualTo("/subparticipation/checklists/" + targetChecklistId))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Выполнение HTTP PUT запроса через RestAssured и верификация код-статуса 200
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", targetChecklistId)
                .body(requestBody)
                .when()
                .put("/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(200);
    }

    @Test
    @DisplayName("ИШД_7.1.20 НЕГАТИВНЫЙ КЕЙС: Попытка изменения чек-листа в недопустимом статусе (409)")
    public void testUpdateEsbChecklistConflict() {
        String targetChecklistId = "checklist-locked-888";

        // Формирование тела PUT-запроса с параметрами чек-листа
        org.example.bank.dto.esb.ChecklistUpdateRequest requestBody = new org.example.bank.dto.esb.ChecklistUpdateRequest();
        requestBody.setStatus(org.example.bank.dto.esb.ChecklistUpdateRequest.StatusEnum.DRAFT);
        requestBody.setBankName("АО «Уральский-Банк»");
        requestBody.setPriorityIndustries(List.of("Промышленность"));
        requestBody.setMinimumParticipationAmount(java.math.BigDecimal.valueOf(5000000));
        requestBody.setMaxBorrowerLimit("До 15% капитала банка");
        requestBody.setMaxSubparticipationRate("КС + 5 п.п.");
        requestBody.setLongTermParticipation(true);
        requestBody.setTrancheBParticipation(true);
        requestBody.setInvestmentStageParticipation(true);
        requestBody.setProjectRiskReadiness(true);
        requestBody.setAcceptableSecurity("Залог основных активов проекта");

        // Конфигурация заглушки WireMock для симуляции бизнес-конфликта 409 Conflict
        wireMockServer.stubFor(put(urlEqualTo("/subparticipation/checklists/" + targetChecklistId))
                .willReturn(aResponse()
                        .withStatus(409)));

        // Отправка PUT-запроса через RestAssured для заблокированного чек-листа и верификация код-статуса 409
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", targetChecklistId)
                .body(requestBody)
                .when()
                .put("/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(409);
    }

    @Test
    @DisplayName("ИШД_7.1.21 Успешная передача запроса на отзыв чек-листа во внутренний контур (DELETE)")
    public void testWithdrawEsbChecklist() {
        String targetChecklistId = "checklist-123";

        // Конфигурация заглушки WireMock для DELETE-запроса отзыва (возвращает статус 200 без тела)
        wireMockServer.stubFor(delete(urlEqualTo("/subparticipation/checklists/" + targetChecklistId))
                .willReturn(aResponse()
                        .withStatus(200)));

        // Выполнение HTTP DELETE запроса через RestAssured и верификация код-статуса 200
        given()
                .contentType(ContentType.JSON)
                .pathParam("checklistId", targetChecklistId)
                .when()
                .delete("/subparticipation/checklists/{checklistId}")
                .then()
                .statusCode(200);
    }

}
