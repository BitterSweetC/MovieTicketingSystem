package movies.entity.vo;

import movies.entity.Money;

public final class MenuItemVO {
    private final String name;
    private final Money price;

    public MenuItemVO(String name,
        Money price) {
        this.name = name;
        this.price = price;
    }

    public String name() {
        return name;
    }

    public Money price() {
        return price;
    }
}
