import dto.CreateUserDTO;
import dto.LoginUserDTO;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("Тесты авторизации пользователя")
public class LoginUserTests {
    private static final String CREATE_USER_ENDPOINT = "/api/auth/register";
    private static final String DELETE_USER_ENDPOINT = "/api/auth/user";
    private static final String LOGIN_USER_ENDPOINT = "/api/auth/login";

    private static final String PASSWORD = "testPass";
    private static final String NAME = "testName";
    private static final String WRONG_PASSWORD = "wrongPassword";
    private static final String WRONG_EMAIL = "wrong@example.com";

    private String correctEmail;
    private CreateUserDTO userData;
    private LoginUserDTO authData;
    private String token;

    @BeforeEach
    @Step("Создание пользователя")
    void setUp(){
        correctEmail = "login_test_" + System.currentTimeMillis() + "@example.com";
        userData = new CreateUserDTO(correctEmail, PASSWORD, NAME);
        authData = new LoginUserDTO(correctEmail, PASSWORD);

        Response createResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        createResponse.then().statusCode(SC_OK);

        String rawToken = createResponse.jsonPath().getString("accessToken");
        token = rawToken.replace("Bearer ", "");
    }

    @Test
    @DisplayName("Успешная авторизация существующего пользователя: статус 200")
    @Description("Проверка, что авторизация с корректными данными возвращает статус 200 OK")
    void loginAsExistingUserRespondStatusCode200(){
        Response response = Requests.postRequest(authData, LOGIN_USER_ENDPOINT);
        response.then().statusCode(SC_OK);
    }

    @Test
    @DisplayName("Успешная авторизация существующего пользователя: валидация JSON")
    @Description("Проверка структуры ответа при успешной авторизации: success=true, user, accessToken, refreshToken")
    void loginAsExistingUserRespondSpecificJson(){
        Response response = Requests.postRequest(authData, LOGIN_USER_ENDPOINT);
        validateLoginJson(response);
    }

    @ParameterizedTest(name = "Тест {index}: {0}")
    @MethodSource("invalidLoginDataProvider")
    @DisplayName("Ошибка авторизации с неверными данными: статус 401")
    @Description("Проверка, что авторизация с неверным email/паролем возвращает статус 401")
    void loginWithIncorrectDataRespondStatusCode401(String json){
        System.out.println("Тестируем логин с данными: " + json);
        Response response = Requests.postRequest(json, LOGIN_USER_ENDPOINT);
        response.then().statusCode(SC_UNAUTHORIZED);
    }

    @ParameterizedTest(name = "Тест {index}: {0}")
    @MethodSource("invalidLoginDataProvider")
    @DisplayName("Ошибка авторизации с неверными данными: валидация JSON")
    @Description("Проверка сообщения об ошибке при неверных учетных данных")
    void loginWithIncorrectDataRespondSpecificJson(String json){
        Response response = Requests.postRequest(json, LOGIN_USER_ENDPOINT);

        response.then().assertThat()
                .body("success", equalTo(false))
                .body("message", equalTo("email or password are incorrect"));
    }

    @Step("Валидация JSON ответа при успешной авторизации")
    private void validateLoginJson(Response response){
        response.then().assertThat()
                .body("success", equalTo(true))
                .body("user.email", equalTo(userData.getEmail()))
                .body("user.name", equalTo(userData.getName()))
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());
    }

    private Stream<Arguments> invalidLoginDataProvider(){
        return Stream.of(
                // Правильный email, неправильный пароль
                Arguments.of(String.format(
                        "{\"email\":\"%s\",\"password\":\"%s\"}",
                        correctEmail, WRONG_PASSWORD
                )),

                // Неправильный email, правильный пароль
                Arguments.of(String.format(
                        "{\"email\":\"%s\",\"password\":\"%s\"}",
                        WRONG_EMAIL, PASSWORD
                )),

                // Неправильный email, неправильный пароль
                Arguments.of(String.format(
                        "{\"email\":\"%s\",\"password\":\"%s\"}",
                        WRONG_EMAIL, WRONG_PASSWORD
                ))
        );
    }

    @AfterEach
    @Step("Очистка тестовых данных - удаление пользователя")
    void tearDown(){
        if (token != null && !token.isEmpty()) {
            try {
                Response response = Requests.deleteRequest(DELETE_USER_ENDPOINT, token, userData.getEmail());
                System.out.println("Удаление пользователя " + correctEmail + " - статус: " + response.statusCode());
            } catch (Exception e) {
                System.out.println("Ошибка при удалении: " + e.getMessage());
            }
        }
    }
}