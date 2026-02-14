import dto.CreateUserDTO;
import dto.OrderDTO;
import io.qameta.allure.Description;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;

import static org.apache.http.HttpStatus.*;
import static org.hamcrest.Matchers.*;

@DisplayName("Тесты получения заказов пользователя")
public class GetOrderTests {
    private static final String CREATE_USER_ENDPOINT = "/api/auth/register";
    private static final String DELETE_USER_ENDPOINT = "/api/auth/user";
    private static final String LOGIN_USER_ENDPOINT = "/api/auth/login";
    private static final String INGREDIENTS_ENDPOINT = "/api/ingredients";
    private static final String ORDERS_ENDPOINT = "/api/orders";

    private static final String PASSWORD = "testPass";
    private static final String NAME = "testName";

    private static List<String> validIngredientHashes = new ArrayList<>();
    private String email;
    private CreateUserDTO userData;
    private String token;

    @BeforeAll
    @Step("Получение списка ингредиентов")
    static void beforeAll() {
        Response ingredientsResponse = Requests.getRequest(INGREDIENTS_ENDPOINT);
        ingredientsResponse.then().statusCode(SC_OK);
        ingredientsResponse.then().body("success", equalTo(true));

        validIngredientHashes = ingredientsResponse.jsonPath().getList("data._id");
    }

    @BeforeEach
    @Step("Создание тестового пользователя")
    void setUp(){
        email = "user_orders_test_" + System.currentTimeMillis() + "@example.com";
        userData = new CreateUserDTO(email, PASSWORD, NAME);

        Response createResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        createResponse.then().statusCode(SC_OK);

        String rawToken = createResponse.jsonPath().getString("accessToken");
        token = rawToken.replace("Bearer ", "");
    }

    @Test
    @DisplayName("Успешное получение списка заказов авторизованным пользователем")
    @Description("Проверка, что авторизованный пользователь может получить список своих заказов с корректной структурой ответа")
    void authorizedUserCanGetOrdersListWithOrders() {
        createOrderForUser(validIngredientHashes.subList(0, 2));
        createOrderForUser(List.of(validIngredientHashes.get(0)));

        Response response = Requests.getRequestWithAuth(ORDERS_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("orders", notNullValue())
                .body("orders", isA(List.class))
                .body("orders.size()", greaterThanOrEqualTo(2))
                .body("total", greaterThanOrEqualTo(2))
                .body("totalToday", greaterThanOrEqualTo(2));

        response.then()
                .body("orders[0].ingredients", notNullValue())
                .body("orders[0]._id", notNullValue())
                .body("orders[0].status", notNullValue())
                .body("orders[0].number", greaterThan(0))
                .body("orders[0].createdAt", notNullValue())
                .body("orders[0].updatedAt", notNullValue());
    }

    @Test
    @DisplayName("Ошибка получения заказов без авторизации: 401")
    @Description("Проверка, что неавторизованный пользователь получает статус 401 при запросе заказов")
    void unauthorizedUserGets401WhenRequestingOrders() {
        Response response = Requests.getRequest(ORDERS_ENDPOINT);

        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Проверка наличия всех обязательных полей в ответе")
    @Description("Валидация, что ответ содержит все необходимые поля: success, orders, total, totalToday и поля заказа")
    void verifyAllFieldsPresent() {
        createOrderForUser(validIngredientHashes.subList(0, 2));

        Response response = Requests.getRequestWithAuth(ORDERS_ENDPOINT, token);

        response.then()
                .body("$", hasKey("success"))
                .body("$", hasKey("orders"))
                .body("$", hasKey("total"))
                .body("$", hasKey("totalToday"));

        response.then()
                .body("orders[0]", hasKey("ingredients"))
                .body("orders[0]", hasKey("_id"))
                .body("orders[0]", hasKey("status"))
                .body("orders[0]", hasKey("number"))
                .body("orders[0]", hasKey("createdAt"))
                .body("orders[0]", hasKey("updatedAt"));
    }

    @Step("Создание заказа для пользователя с переданными ингредиентами")
    private void createOrderForUser(List<String> ingredients) {
        createOrderForUser(this.token, ingredients);
    }

    @Step("Создание заказа для пользователя с указанным токеном и ингредиентами")
    private void createOrderForUser(String userToken, List<String> ingredients) {
        OrderDTO orderData = new OrderDTO(ingredients);
        Response orderResponse = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, userToken);
        orderResponse.then().statusCode(SC_OK);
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
