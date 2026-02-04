package config.impl;

import config.ApiClient;
import config.Const;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApiClientConfig implements ApiClient {

  private static final Logger logger = LoggerFactory.getLogger(ApiClientConfig.class);
  private static final String BASE_URL = "http://localhost:" + Const.TEST_API_PORT;

  private static final HttpClient httpClient = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(Const.REQUEST_TIMEOUT))
      .version(HttpClient.Version.HTTP_1_1)
      .build();

  private static Process applicationProcess;

  public void startApplication() throws IOException, InterruptedException {
    if (isApplicationRunning()) {
      logger.info("Приложение уже запущено на порту {}", Const.TEST_API_PORT);
      return;
    }

    logger.info("Запуск приложения из JAR: {}", Const.JAR_PATH);

    File jarFile = new File(Const.JAR_PATH);
    if (!jarFile.exists()) {
      throw new FileNotFoundException("JAR файл не найден: " + jarFile.getAbsolutePath());
    }

    ProcessBuilder pb = new ProcessBuilder(
        "java",
        "-jar",
        "-Dsecret=" + Const.SECRET,
        "-Dmock=" + "http://localhost:" + Const.OUTER_STUBS_PORT,
        Const.JAR_PATH
    );

    pb.redirectErrorStream(true);
    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
    applicationProcess = pb.start();

    waitForApplicationStart();
    logger.info("Приложение успешно запущено и готово к тестам");
  }

  public void stopApplication() {
    if (applicationProcess != null && applicationProcess.isAlive()) {
      logger.info("Остановка приложения");
      applicationProcess.destroy();
      try {
        if (!applicationProcess.waitFor(10, TimeUnit.SECONDS)) {
          applicationProcess.destroyForcibly();
          logger.warn("Приложение было принудительно остановлено");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        logger.warn("Прервано ожидание остановки приложения", e);
      }
      logger.info("Приложение остановлено");
    }
  }


  @Step("Отправка запроса к /({url})")
  public HttpResponse<String> sendRequest(String url, String apiKey, String contentType,
      String accept, String body) throws IOException, InterruptedException {
    logger.info(
        "Отправка запроса: url={}, headers=[X-Api-Key={}, Content-Type={}, Accept={}], body={}",
        url, apiKey, contentType, accept, body);

    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(BASE_URL + url))
        .header("X-Api-Key", apiKey)
        .header("Content-Type", contentType)
        .header("Accept", accept)
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .timeout(Duration.ofSeconds(Const.REQUEST_TIMEOUT))
        .build();

    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

    logger.debug("Получен ответ: status={}, body={}",
        response.statusCode(), response.body());

    Allure.addAttachment("HTTP Request", "text/plain",
        "URL: " + request.uri() + "\n" +
            "Method: " + request.method() + "\n" +
            "Headers: " + request.headers().map() + "\n" +
            "Body: " + body);

    Allure.addAttachment("HTTP Response", "text/plain",
        "Status: " + response.statusCode() + "\n" +
            "Body: " + response.body());

    return response;
  }

  private static boolean isApplicationRunning() {
    try {
      URL healthUrl = new URL(BASE_URL);
      HttpURLConnection connection = (HttpURLConnection) healthUrl.openConnection();
      connection.setConnectTimeout(2000);
      connection.connect();
      return true;
    } catch (IOException e) {
      return false;
    }
  }

  private static void waitForApplicationStart() throws InterruptedException {

    long startTime = System.currentTimeMillis();
    long timeout = Duration.ofSeconds(Const.TIME_TO_API_START).toMillis();

    while (System.currentTimeMillis() - startTime < timeout) {
      if (isApplicationRunning()) {
        logger.info("Приложение запущено за {} мс",
            System.currentTimeMillis() - startTime);
        return;
      }
      Thread.sleep(1000);
    }
    throw new RuntimeException(
        "Приложение не запустилось за " + Const.TIME_TO_API_START + "секунд");
  }

}
