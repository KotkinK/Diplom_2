import io.qameta.allure.Step;
import io.restassured.response.Response;
import spec.RestAssuredSpec;
import static org.apache.http.HttpStatus.*;

import static io.restassured.RestAssured.given;

public class Requests {

    @Step("Отправка POST запроса на endPoint")
    public static Response postRequest(Object data, String endPoint){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .body(data)
                .when()
                .post(endPoint);
    }

    @Step("Отправка POST запроса на endPoint с авторизацией")
    public static Response postRequestWithAuth(Object data, String endPoint, String token){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .auth().oauth2(token)
                .body(data)
                .when()
                .post(endPoint);
    }

    @Step("Отправка DELETE запроса на endPoint")
    public static Response deleteRequest(String endPoint, String token, String email){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .auth().oauth2(token)
                .body("{ \"email\": \"" + email + "\" }")
                .when()
                .delete(endPoint);

    }

    @Step("Отправка PATCH запроса на endPoint с авторизацией")
    public static Response patchRequest(Object data, String endPoint, String token){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .auth().oauth2(token)
                .body(data)
                .when()
                .patch(endPoint);
    }

    @Step("Отправка PATCH запроса на endPoint без авторизации")
    public static Response patchRequestWithoutAuth(Object data, String endPoint){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .body(data)
                .when()
                .patch(endPoint);
    }

    @Step("Отправка GET запроса на endPoint")
    public static Response getRequest(String endPoint){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .when()
                .get(endPoint);
    }

    @Step("Отправка GET запроса на endPoint с авторизацией")
    public static Response getRequestWithAuth(String endPoint, String token){
        return given()
                .spec(RestAssuredSpec.getRequestSpec())
                .auth().oauth2(token)
                .when()
                .get(endPoint);
    }

}
