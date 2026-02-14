package dto;

import java.util.List;

public class OrderDTO {
    private List<String> ingredients;

    public OrderDTO(List<String> ingredients) {
        this.ingredients = ingredients;
    }

    public List<String> getIngredients() {
        return ingredients;
    }

    public void setIngredients(List<String> ingredients) {
        this.ingredients = ingredients;
    }
}
