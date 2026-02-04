package config;

import java.io.IOException;
import java.net.http.HttpResponse;

public interface ApiClient {

  void startApplication() throws IOException, InterruptedException;

  void stopApplication();

  HttpResponse<String> sendRequest(String url, String apiKey, String contentType,
      String accept, String body) throws IOException, InterruptedException;

}
