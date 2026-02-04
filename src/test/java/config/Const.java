package config;

public final class Const {

  public final static int OUTER_STUBS_PORT = 8888;

  public final static int TEST_API_PORT = 8080;

  public final static String JAR_PATH = "internal-0.0.1-SNAPSHOT.jar";

  public final static String SECRET = "qazWSXedc";

  public final static int TIME_TO_API_START = 30;

  public final static int REQUEST_TIMEOUT = 10;

  public final static class MessageValue {

    public final static String RESULT_OK = "OK";
    public final static String RESULT_ERROR = "ERROR";

    public final static String INVALID_TOKEN = "token: должно соответствовать \"^[0-9A-F]{32}$\"";
    public final static String INTERNAL_SERVER_ERROR = "Internal Server Error";
    public final static String MISSING_OR_INVALID_API_KEY = "Missing or invalid API Key";
    public final static String BAD_REQUEST = "Bad Request";
    public final static String NOT_FOUND = "Not Found Error";
    public final static String INVALID_ACTION = "action: invalid action 'INVALID'. Allowed: LOGIN, LOGOUT, ACTION";
    public final static String INVALID_BODY = "token: не должно равняться null; action: invalid action 'null'. Allowed: LOGIN, LOGOUT, ACTION";

  }

  public final static class HeadersValue {

    public final static String CONTENT_TYPE = "application/x-www-form-urlencoded";
    public final static String ACCEPT = "application/json";
    public final static String X_API_KEY = "qazWSXedc";
  }
}
