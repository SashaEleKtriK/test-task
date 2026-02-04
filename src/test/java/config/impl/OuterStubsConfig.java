package config.impl;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import config.Const;
import config.OuterStubs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OuterStubsConfig implements OuterStubs {

  private static final Logger logger = LoggerFactory.getLogger(OuterStubsConfig.class);
  private static WireMockServer wireMockServer;

  public void start() {
    if (wireMockServer == null || !wireMockServer.isRunning()) {
      wireMockServer = new WireMockServer(options().port(Const.OUTER_STUBS_PORT));
      wireMockServer.start();
      WireMock.configureFor("localhost", Const.OUTER_STUBS_PORT);
      logger.info("WireMock сервер запущен на порту {}", Const.OUTER_STUBS_PORT);
    }
  }

  public void stop() {
    if (wireMockServer != null && wireMockServer.isRunning()) {
      wireMockServer.stop();
      logger.info("WireMock сервер остановлен");
    }
  }

  public void reset() {
    if (wireMockServer != null && wireMockServer.isRunning()) {
      wireMockServer.resetAll();
      logger.info("WireMock заглушки сброшены");
    } else {
      throw new RuntimeException("WireMock не запущен, reset не может быть произведен");
    }
  }

}
