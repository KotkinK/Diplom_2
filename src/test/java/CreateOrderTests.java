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

@DisplayName("Тесты создания заказа")
public class CreateOrderTests {
    private static final String CREATE_USER_ENDPOINT = "/api/auth/register";
    private static final String DELETE_USER_ENDPOINT = "/api/auth/user";
    private static final String INGREDIENTS_ENDPOINT = "/api/ingredients";
    private static final String ORDERS_ENDPOINT = "/api/orders";

    private static final String PASSWORD = "testPass";
    private static final String NAME = "testName";
    private static final String INVALID_HASH = "12345";

    private static List<String> validIngredientHashes = new ArrayList<>();
    private String email;
    private CreateUserDTO userData;
    private String token;

    @BeforeAll
    @Step("Получение списка валидных ингредиентов")
    static void beforeAll() {
        Response ingredientsResponse = Requests.getRequest(INGREDIENTS_ENDPOINT);
        ingredientsResponse.then().statusCode(SC_OK);

        validIngredientHashes = ingredientsResponse.jsonPath().getList("data._id");
    }

    @BeforeEach
    @Step("Подготовка тестовых данных - создание пользователя")
    void setUp(){
        email = "order_test_" + System.currentTimeMillis() + "@example.com";
        userData = new CreateUserDTO(email, PASSWORD, NAME);

        Response createResponse = Requests.postRequest(userData, CREATE_USER_ENDPOINT);
        createResponse.then().statusCode(SC_OK);

        String rawToken = createResponse.jsonPath().getString("accessToken");
        token = rawToken.replace("Bearer ", "");
    }

    @Test
    @DisplayName("Успешное создание заказа с одним ингредиентом")
    @Description("Проверка, что авторизованный пользователь может создать заказ с одним ингредиентом. Ожидается статус 200 и корректная структура ответа.")
    void authorizedUserCreateOrderWithOneIngredientRespond200() {
        List<String> ingredients = validIngredientHashes.subList(0, Math.min(1, validIngredientHashes.size()));
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("name", notNullValue())
                .body("order.number", notNullValue());
    }

    @Test
    @DisplayName("Успешное создание заказа с несколькими ингредиентами")
    @Description("Проверка, что авторизованный пользователь может создать заказ с несколькими ингредиентами. Ожидается статус 200 и корректная структура ответа.")
    void authorizedUserCreateOrderWithMultipleIngredientsRespond200() {
        List<String> ingredients = validIngredientHashes.subList(0, Math.min(3, validIngredientHashes.size()));
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("name", notNullValue())
                .body("order.number", notNullValue());
    }

    @Test
    @DisplayName("Ошибка создания заказа без авторизации")
    @Description("Проверка, что неавторизованный пользователь не может создать заказ. Ожидается статус 401 и сообщение об ошибке.")
    void unauthorizedUserCreateOrderRespond401() {
        List<String> ingredients = validIngredientHashes.subList(0, Math.min(2, validIngredientHashes.size()));
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequest(orderData, ORDERS_ENDPOINT);

        response.then()
                .statusCode(SC_UNAUTHORIZED)
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
    }

    @Test
    @DisplayName("Ошибка создания заказа с пустым списком ингредиентов")
    @Description("Проверка, что нельзя создать заказ без ингредиентов. Ожидается статус 400 и сообщение об ошибке.")
    void cannotCreateOrderWithEmptyIngredientsList() {
        OrderDTO orderData = new OrderDTO(new ArrayList<>());

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .statusCode(SC_BAD_REQUEST)
                .body("success", equalTo(false))
                .body("message", equalTo("Ingredient ids must be provided"));
    }

    @Test
    @DisplayName("Ошибка создания заказа с null ингредиентами")
    @Description("Проверка, что нельзя создать заказ с null вместо списка ингредиентов. Ожидается статус 400 и сообщение об ошибке.")
    void cannotCreateOrderWithNullIngredients() {
        OrderDTO orderData = new OrderDTO(null);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .statusCode(SC_BAD_REQUEST)
                .body("success", equalTo(false))
                .body("message", equalTo("Ingredient ids must be provided"));
    }

    @Test
    @DisplayName("Ошибка создания заказа с неверным хешем ингредиента")
    @Description("Проверка, что нельзя создать заказ с невалидным хешем ингредиента. Ожидается статус 500 Internal Server Error.")
    void cannotCreateOrderWithInvalidIngredientHash() {
        List<String> ingredients = List.of(INVALID_HASH);
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then().statusCode(SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("Ошибка создания заказа со смесью валидных и невалидных хешей")
    @Description("Проверка, что нельзя создать заказ, если хотя бы один ингредиент имеет неверный хеш. Ожидается статус 500 Internal Server Error.")
    void cannotCreateOrderWithMixedValidAndInvalidHashes() {
        List<String> ingredients = new ArrayList<>();
        ingredients.add(validIngredientHashes.get(0));
        ingredients.add(INVALID_HASH);

        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then().statusCode(SC_INTERNAL_SERVER_ERROR);
    }


    @Test
    @DisplayName("Проверка структуры ответа при успешном создании заказа")
    @Description("Валидация всех полей ответа при успешном создании заказа: success, name, order.number")
    void createOrderRespondSpecificJson() {
        List<String> ingredients = validIngredientHashes.subList(0, Math.min(2, validIngredientHashes.size()));
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .body("success", equalTo(true))
                .body("name", isA(String.class))
                .body("name", not(emptyOrNullString()))
                .body("order", notNullValue())
                .body("order.number", isA(Integer.class))
                .body("order.number", greaterThan(0));
    }

    @Test
    @DisplayName("Проверка тела ответа при создании заказа без ингредиентов")
    @Description("Валидация сообщения об ошибке при попытке создать заказ без ингредиентов")
    void createNoIngredientsOrderRespondSpecificJson() {
        OrderDTO orderData = new OrderDTO(new ArrayList<>());

        Response response = Requests.postRequestWithAuth(orderData, ORDERS_ENDPOINT, token);

        response.then()
                .body("success", equalTo(false))
                .body("message", equalTo("Ingredient ids must be provided"));
    }

    @Test
    @DisplayName("Проверка тела ответа при создании заказа без авторизации")
    @Description("Валидация сообщения об ошибке при попытке создать заказ без авторизации")
    void unauthorizedCreateOrderRespondSpecificJson() {
        List<String> ingredients = validIngredientHashes.subList(0, Math.min(2, validIngredientHashes.size()));
        OrderDTO orderData = new OrderDTO(ingredients);

        Response response = Requests.postRequest(orderData, ORDERS_ENDPOINT);

        response.then()
                .body("success", equalTo(false))
                .body("message", equalTo("You should be authorised"));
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
