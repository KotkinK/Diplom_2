import dto.CreateUserDTO;
import dto.LoginUserDTO;
import dto.UpdateUserDTO;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

@DisplayName("Тесты обновления данных пользователя")
public class UpdateUserTests {
    private static final String CREATE_USER_ENDPOINT = "/api/auth/register";
    private static final String DELETE_USER_ENDPOINT = "/api/auth/user";
    private static final String UPDATE_USER_ENDPOINT = "/api/auth/user";

    private static final String PASSWORD = "testPass";
    private static final String NAME = "testName";

    private String newEmail;
    private static final String NEW_NAME = "NewName";
    private static final String NEW_PASSWORD = "newPassword";

    private String email;
    private CreateUserDTO userData;
    private String token;

    @BeforeEach
    @Step("Создание тестового пользователя")
    void setUp(){
        email = "update_test_" + System.currentTimeMillis() + "@example.com";
        userData = new CreateUserDTO(email, PASSWORD, NAME);

        Response createResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        createResponse.then().statusCode(SC_OK);

        String rawToken = createResponse.jsonPath().getString("accessToken");
        token = rawToken.replace("Bearer ", "");

        newEmail = "new_" + System.currentTimeMillis() + "@example.com";

        System.out.println("Создан пользователь с email: " + email);
        System.out.println("Для обновлений будем использовать email: " + newEmail);
    }

    @Test
    @DisplayName("Авторизованный пользователь может изменить email")
    @Description("Проверка, что авторизованный пользователь может изменить свой email. Ожидается статус 200 и обновленный email в ответе.")
    void authorizedUserCanChangeEmail() {
        UpdateUserDTO updateData = new UpdateUserDTO(newEmail, null, null);

        Response response = Requests.patchRequest(updateData, UPDATE_USER_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("user.email", equalTo(newEmail))
                .body("user.name", equalTo(NAME));
    }

    @Test
    @DisplayName("Авторизованный пользователь может изменить имя")
    @Description("Проверка, что авторизованный пользователь может изменить свое имя. Ожидается статус 200 и обновленное имя в ответе.")
    void authorizedUserCanChangeName() {
        UpdateUserDTO updateData = new UpdateUserDTO(null, NEW_NAME, null);

        Response response = Requests.patchRequest(updateData, UPDATE_USER_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("user.email", equalTo(email))
                .body("user.name", equalTo(NEW_NAME));
    }

    @Test
    @DisplayName("Авторизованный пользователь может изменить пароль")
    @Description("Проверка, что авторизованный пользователь может изменить пароль. Дополнительно проверяется возможность логина с новым паролем.")
    void authorizedUserCanChangePassword() {
        UpdateUserDTO updateData = new UpdateUserDTO(null, null, NEW_PASSWORD);

        Response response = Requests.patchRequest(updateData, UPDATE_USER_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("user.email", equalTo(email))
                .body("user.name", equalTo(NAME));

        LoginUserDTO loginWithNewPassword = new LoginUserDTO(email, NEW_PASSWORD);
        Response loginResponse = Requests.postRequest(loginWithNewPassword, "/api/auth/login");
        loginResponse.then().statusCode(SC_OK);
    }

    @Test
    @DisplayName("Авторизованный пользователь может изменить несколько полей одновременно")
    @Description("Проверка, что можно изменить email, имя и пароль в одном запросе. Проверяется логин с новыми данными.")
    void authorizedUserCanChangeMultipleFields() {
        UpdateUserDTO updateData = new UpdateUserDTO(newEmail, NEW_NAME, NEW_PASSWORD);

        Response response = Requests.patchRequest(updateData, UPDATE_USER_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("user.email", equalTo(newEmail))
                .body("user.name", equalTo(NEW_NAME));

        LoginUserDTO loginWithNewData = new LoginUserDTO(newEmail, NEW_PASSWORD);
        Response loginResponse = Requests.postRequest(loginWithNewData, "/api/auth/login");
        loginResponse.then().statusCode(SC_OK);
    }

    @Test
    @DisplayName("Ошибка при изменении email без авторизации")
    @Description("Проверка, что неавторизованный пользователь получает 401 при попытке изменить email")
    void unauthorizedUserGet401WhenChangingEmail() {
        UpdateUserDTO updateData = new UpdateUserDTO(newEmail, null, null);

        Response response = Requests.patchRequestWithoutAuth(updateData, UPDATE_USER_ENDPOINT);

        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Ошибка при изменении имени без авторизации")
    @Description("Проверка, что неавторизованный пользователь получает 401 при попытке изменить имя")
    void unauthorizedUserGet401WhenChangingName() {
        UpdateUserDTO updateData = new UpdateUserDTO(null, NEW_NAME, null);

        Response response = Requests.patchRequestWithoutAuth(updateData, UPDATE_USER_ENDPOINT);

        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Ошибка при изменении пароля без авторизации")
    @Description("Проверка, что неавторизованный пользователь получает 401 при попытке изменить пароль")
    void unauthorizedUserGet401WhenChangingPassword() {
        UpdateUserDTO updateData = new UpdateUserDTO(null, null, NEW_PASSWORD);

        Response response = Requests.patchRequestWithoutAuth(updateData, UPDATE_USER_ENDPOINT);

        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Ошибка при изменении email на уже существующий")
    @Description("Проверка, что нельзя изменить email на адрес, уже зарегистрированный другим пользователем. Ожидается статус 403.")
    void cannotChangeEmailToExistingOne() {
        String existingEmail = "existing_" + System.currentTimeMillis() + "@example.com";
        CreateUserDTO secondUser = new CreateUserDTO(existingEmail, "pass123", "SecondUser");
        Response createSecondResponse = Requests.postRequest(secondUser, CREATE_USER_ENDPOINT);
        createSecondResponse.then().statusCode(SC_OK);
        String secondUserToken = createSecondResponse.jsonPath().getString("accessToken").replace("Bearer ", "");

        UpdateUserDTO updateData = new UpdateUserDTO(existingEmail, null, null);
        Response response = Requests.patchRequest(updateData, UPDATE_USER_ENDPOINT, token);

        response.then()
                .statusCode(SC_FORBIDDEN)
                .body("success", equalTo(false))
                .body("message", equalTo("User with such email already exists"));

        Requests.deleteRequest(DELETE_USER_ENDPOINT, secondUserToken, existingEmail);
    }


    @AfterEach
    @Step("Очистка тестовых данных - удаление пользователя")
    void tearDown(){
        if (token != null && !token.isEmpty()) {
            try {
                Response response = Requests.deleteRequest(DELETE_USER_ENDPOINT, token, userData.getEmail());
                System.out.println("Удаление пользователя " + email + " - статус: " + response.statusCode());
            } catch (Exception e) {
                System.out.println("Ошибка при удалении: " + e.getMessage());
            }
        }
    }
}