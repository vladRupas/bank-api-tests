package org.example.bank;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.aeonbits.owner.ConfigFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseTest {

    protected static WireMockServer wireMockServer;
    protected static ProjectConfig config;

    @BeforeAll
    public static void globalSetup() {
        // Инициализация конфигурации проекта через библиотеку Owner
        config = ConfigFactory.create(ProjectConfig.class);

        if (config.isMockEnv()) {
            // Конфигурация и запуск единого локального сервера WireMock 3.x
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
            // Обеспечение изолированности тестовых сценариев путем сброса настроенных заглушек
            wireMockServer.resetAll();
            // Динамическая подстановка порта виртуального сервера в RestAssured
            RestAssured.baseURI = "http://localhost:" + wireMockServer.port();
        } else {
            RestAssured.baseURI = config.bankUrl();
        }
    }

    @AfterAll
    public static void teardown() {
        // Остановка сервера WireMock после выполнения всех тестов в тестовом классе
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }
}
