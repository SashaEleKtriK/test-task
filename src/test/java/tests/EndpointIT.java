package tests;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import config.Const;
import io.qameta.allure.Step;
import java.io.IOException;
import java.net.http.HttpResponse;
import org.apache.hc.core5.http.HttpStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Тесты /endpoint")
public class EndpointIT extends AbstractIT {

  private final static String URL = "/endpoint";
  private final static String VALID_TOKEN = "0123456789ABCDEF0123456789ABCDEF";
  private final static String LOGIN = "LOGIN";
  private final static String ACTION = "ACTION";
  private final static String LOGOUT = "LOGOUT";

  public static class BodyDto {

    private String result;
    private String message;

    public BodyDto() {
    }

    public String getResult() {
      return result;
    }

    public void setResult(String result) {
      this.result = result;
    }

    public String getMessage() {
      return message;
    }

    public void setMessage(String message) {
      this.message = message;
    }
  }

  @Step("Logout после каждого теста")
  @AfterEach
  public void logout() throws IOException, InterruptedException {
    String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGOUT;
    api.sendRequest(URL, Const.HeadersValue.X_API_KEY, Const.HeadersValue.CONTENT_TYPE,
        Const.HeadersValue.ACCEPT, bodyForLogin);
  }

  @Step("Предварительный login")
  public void login() throws IOException, InterruptedException {
    String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
    setupAuthSuccess(VALID_TOKEN);
    api.sendRequest(URL, Const.HeadersValue.X_API_KEY, Const.HeadersValue.CONTENT_TYPE,
        Const.HeadersValue.ACCEPT, bodyForLogin);
  }

  @Nested
  @DisplayName("Общие тесты валидации")
  class ValidationTests {

    @Test
    @DisplayName("Неверный token (400 Bad Request)")
    public void invalidToken() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + "INVALID_TOKEN" + "&action=" + LOGIN;
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_BAD_REQUEST, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.INVALID_TOKEN, body.message);
    }

    @Test
    @DisplayName("Неверный action (400 Bad Request)")
    public void invalidAction() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + "INVALID";
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_BAD_REQUEST, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.INVALID_ACTION, body.message);
    }

    @Test
    @DisplayName("Неверное тело запроса (400 Bad Request)")
    public void invalidBody() throws IOException, InterruptedException {
      String bodyForLogin = "INVALID";
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_BAD_REQUEST, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.INVALID_BODY, body.message);
    }

    @Test
    @DisplayName("Неверный ContentType (400 Bad Request)")
    public void invalidContentType() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.ACCEPT, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_BAD_REQUEST, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.BAD_REQUEST, body.message);
    }

    @Test
    @DisplayName("Неверный API ключ (401 Unauthorized)")
    public void invalidApiKey() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
      HttpResponse<String> resp = api.sendRequest(URL, "Invalid", Const.HeadersValue.CONTENT_TYPE,
          Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_UNAUTHORIZED, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.MISSING_OR_INVALID_API_KEY, body.message);
    }
  }

  @Nested
  @DisplayName("Тесты действия LOGIN")
  class LoginTests {

    @Test
    @DisplayName("Успешный запрос (200 OK)")
    public void successRequest() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
      setupAuthSuccess(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_OK, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_OK, body.result);
      assertNull(body.message);
      verify(1, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("Внешний API не нашел токен (404 Not Found Error)")
    public void notFoundByOuterAPI() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
      setupAuthNotFoundError(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_NOT_FOUND, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.NOT_FOUND, body.message);
      verify(1, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("Внешний API недоступен (500 Internal Server Error)")
    public void serverErrorByOuterAPI() throws IOException, InterruptedException {
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + LOGIN;
      setupAuthInternalServerError(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_SERVER_ERROR, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.INTERNAL_SERVER_ERROR, body.message);
      verify(1, postRequestedFor(urlEqualTo("/auth")));
    }

  }

  @Nested
  @DisplayName("Тесты действия LOGOUT")
  class LogoutTests {

    @Test
    @DisplayName("Успешный logout (200 OK)")
    public void logoutSuccess() throws IOException, InterruptedException {
      login();
      verify(1, postRequestedFor(urlEqualTo("/auth")));
      String bodyForLogout = "token=" + VALID_TOKEN + "&action=" + LOGOUT;
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogout);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_OK, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_OK, body.result);
      assertNull(body.message);
    }

    @Test
    @DisplayName("Неуспешный logout - пользователь не прошел login (403 Forbidden)")
    public void logoutFailed() throws IOException, InterruptedException {
      String bodyForLogout = "token=" + VALID_TOKEN + "&action=" + LOGOUT;
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogout);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_FORBIDDEN, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals("Token '" + VALID_TOKEN + "' not found", body.message);
    }
  }

  @Nested
  @DisplayName("Тесты действия ACTION")
  class ActionTests {

    @Test
    @DisplayName("Успешный запрос (200 OK)")
    public void successRequest() throws IOException, InterruptedException {
      login();
      verify(1, postRequestedFor(urlEqualTo("/auth")));
      String bodyForAction = "token=" + VALID_TOKEN + "&action=" + ACTION;
      setupActionSuccess(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForAction);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_OK, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_OK, body.result);
      assertNull(body.message);
      verify(1, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("Токен не прошел Login (403 Not Found Error)")
    public void notLoginToken() throws IOException, InterruptedException {
      String bodyForAction = "token=" + VALID_TOKEN + "&action=" + ACTION;
      setupAuthNotFoundError(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForAction);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_FORBIDDEN, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals("Token '" + VALID_TOKEN + "' not found", body.message);
      verify(0, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("Внешний API недоступен (500 Internal Server Error)")
    public void serverErrorByOuterAPI() throws IOException, InterruptedException {
      login();
      String bodyForLogin = "token=" + VALID_TOKEN + "&action=" + ACTION;
      setupActionInternalServerError(VALID_TOKEN);
      HttpResponse<String> resp = api.sendRequest(URL, Const.HeadersValue.X_API_KEY,
          Const.HeadersValue.CONTENT_TYPE, Const.HeadersValue.ACCEPT, bodyForLogin);
      BodyDto body = mapper.readValue(resp.body(), BodyDto.class);
      assertEquals(HttpStatus.SC_SERVER_ERROR, resp.statusCode());
      assertEquals(Const.MessageValue.RESULT_ERROR, body.result);
      assertEquals(Const.MessageValue.INTERNAL_SERVER_ERROR, body.message);
      verify(1, postRequestedFor(urlEqualTo("/doAction")));
    }

  }

  private static void setupAuthSuccess(String token) {
    stubFor(post(urlEqualTo("/auth"))
        .withHeader("Content-Type", containing(Const.HeadersValue.CONTENT_TYPE))
        .withHeader("Accept", equalTo(Const.HeadersValue.ACCEPT))
        .withRequestBody(containing("token=" + token))
        .willReturn(aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"status\":\"Success\"}")));
  }

  private static void setupAuthNotFoundError(String token) {
    stubFor(post(urlEqualTo("/auth"))
        .withHeader("Content-Type", containing(Const.HeadersValue.CONTENT_TYPE))
        .withHeader("Accept", equalTo(Const.HeadersValue.ACCEPT))
        .withRequestBody(containing("token=" + token))
        .willReturn(aResponse()
            .withStatus(404)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"status\":\"Not Found Error\"}")));
  }

  private static void setupAuthInternalServerError(String token) {
    stubFor(post(urlEqualTo("/auth"))
        .withHeader("Content-Type", containing(Const.HeadersValue.CONTENT_TYPE))
        .withHeader("Accept", equalTo(Const.HeadersValue.ACCEPT))
        .withRequestBody(containing("token=" + token))
        .willReturn(aResponse()
            .withStatus(500)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"status\":\"Internal Server Error\"}")));
  }

  private static void setupActionSuccess(String token) {
    stubFor(post(urlEqualTo("/doAction"))
        .withHeader("Content-Type", containing(Const.HeadersValue.CONTENT_TYPE))
        .withHeader("Accept", equalTo(Const.HeadersValue.ACCEPT))
        .withRequestBody(containing("token=" + token))
        .willReturn(aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"status\":\"Success\"}")));
  }

  private static void setupActionInternalServerError(String token) {
    stubFor(post(urlEqualTo("/doAction"))
        .withHeader("Content-Type", containing(Const.HeadersValue.CONTENT_TYPE))
        .withHeader("Accept", equalTo(Const.HeadersValue.ACCEPT))
        .withRequestBody(containing("token=" + token))
        .willReturn(aResponse()
            .withStatus(500)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"status\":\"Internal Server Error\"}")));
  }

}
