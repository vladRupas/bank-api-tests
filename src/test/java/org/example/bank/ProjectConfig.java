package org.example.bank;

import org.aeonbits.owner.Config;

@Config.Sources({"classpath:application.properties"})
public interface ProjectConfig extends Config {

    @Key("is.mock.env")
    @DefaultValue("true")
    boolean isMockEnv();

    @Key("base.url")
    String baseUrl();

    @Key("bank.url")
    String bankUrl();
}
