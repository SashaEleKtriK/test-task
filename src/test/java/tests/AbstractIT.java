package tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import config.ApiClient;
import config.OuterStubs;
import config.impl.ApiClientConfig;
import config.impl.OuterStubsConfig;
import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class AbstractIT {

  protected ApiClient api = new ApiClientConfig();
  protected OuterStubs wireMock = new OuterStubsConfig();
  protected ObjectMapper mapper = new ObjectMapper();

  @BeforeAll
  public void setUp() throws IOException, InterruptedException {
    wireMock.start();
    api.startApplication();
  }

  @BeforeEach
  public void reset() {
    wireMock.reset();
  }

  @AfterAll
  public void clean() {
    api.stopApplication();
    wireMock.stop();
  }

}
