import dto.CreateUserDTO;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;
import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@DisplayName("Тесты регистрации пользователя")
public class CreateUserTests {
    private static final String CREATE_USER_ENDPOINT = "/api/auth/register";
    private static final String DELETE_USER_ENDPOINT = "/api/auth/user";

    private String email;
    private String password;
    private String name;
    private CreateUserDTO userData;
    private String token;

    @BeforeEach
    @Step("Подготовка тестовых данных")
    void setUp(){
        email = "test_" + System.currentTimeMillis() + "@example.com";
        password = "testPass";
        name = "testName";
        userData = new CreateUserDTO(email, password, name);
        token = null;
    }

    @Test
    @DisplayName("Успешная регистрация нового пользователя: статус 200")
    @Description("Проверка, что регистрация с уникальными данными возвращает статус 200 OK")
    void createUniqUserRespondStatusCode200(){
        Response response = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        response.then().statusCode(SC_OK);
        getToken(response);
    }

    @Test
    @DisplayName("Успешная регистрация нового пользователя: валидация JSON")
    @Description("Проверка структуры ответа при успешной регистрации: success=true, user, accessToken, refreshToken")
    void createUniqUserRespondSpecificJson(){
        Response response = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        validateJson(response);
        getToken(response);
    }

    @Test
    @DisplayName("Ошибка при регистрации существующего пользователя: статус 403")
    @Description("Проверка, что повторная регистрация с тем же email возвращает статус 403 Forbidden")
    void createAlreadyExistingUserRespondStatusCode403(){
        Response response = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        response.then().statusCode(SC_OK);
        getToken(response);

        Response duplicateResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        duplicateResponse.then().statusCode(SC_FORBIDDEN);
    }

    @Test
    @DisplayName("Ошибка при регистрации существующего пользователя: валидация JSON")
    @Description("Проверка сообщения об ошибке при попытке создать уже существующего пользователя")
    void createAlreadyExistingUserRespondSpecificJson(){
        Response response = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        response.then().statusCode(SC_OK);
        getToken(response);

        Response duplicateResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);

        duplicateResponse.then().assertThat()
                .body("success", equalTo(false))
                .body("message", equalTo("User already exists"));
    }

    @ParameterizedTest(name = "Тест {index}: {0}")
    @MethodSource("invalidUserDataProvider")
    @DisplayName("Ошибка при регистрации с неполными данными: статус 403")
    @Description("Проверка, что регистрация без обязательных полей (email, password, name) возвращает статус 403")
    void createUserWithoutRequirementFieldsRespondStatusCode403(String json){
        Response response = Requests.postRequest(json, CREATE_USER_ENDPOINT);
        response.then().statusCode(SC_FORBIDDEN);
    }

    @ParameterizedTest(name = "Тест {index}: {0}")
    @MethodSource("invalidUserDataProvider")
    @DisplayName("Ошибка при регистрации с неполными данными: валидация JSON")
    @Description("Проверка сообщения об ошибке при регистрации без обязательных полей")
    void createUserWithoutRequirementFieldsRespondSpecificJson(String json){
        Response response = Requests.postRequest(json, CREATE_USER_ENDPOINT);
        response.then().assertThat()
                .body("success", equalTo(false))
                .body("message", equalTo("Email, password and name are required fields"));
    }

    @Step("Извлечение токена из ответа")
    private void getToken(Response response){
        String rawToken = response.jsonPath().getString("accessToken");
        if (rawToken != null) {
            token = rawToken.replace("Bearer ", "");
            System.out.println("Токен сохранен");
        } else {
            System.out.println("Токен не получен");
        }
    }

    @Step("Валидация JSON ответа при успешной регистрации")
    private void validateJson(Response response){
        response.then().assertThat()
                .body("success", equalTo(true))
                .body("user.email", equalTo(userData.getEmail()))
                .body("user.name", equalTo(userData.getName()))
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());
    }

    private static Stream<Arguments> invalidUserDataProvider(){
        return Stream.of(
                Arguments.of("{\"password\":\"testPass\",\"name\":\"testName\"}"),
                Arguments.of("{\"email\":\"test@example.com\",\"name\":\"testName\"}"),
                Arguments.of("{\"email\":\"test@example.com\",\"password\":\"testPass\"}")
        );
    }

    @AfterEach
    @Step("Очистка тестовых данных")
    void tearDown(){
        if (token != null && !token.isEmpty()) {
            try {
                Response response = Requests.deleteRequest(DELETE_USER_ENDPOINT, token, userData.getEmail());
                System.out.println("Удаление пользователя - статус: " + response.statusCode());
            } catch (Exception e) {
                System.out.println("Ошибка при удалении: " + e.getMessage());
            }
        } else {
            System.out.println("Токен отсутствует, пользователь не удаляется");
        }
    }
}