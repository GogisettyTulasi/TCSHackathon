package com.promowise.entity;

public enum CustomerSegment {
    LOYAL("Loyal Customers"),
    HIGH_VALUE("High-Value Customers"),
    DISCOUNT_SENSITIVE("Discount-Sensitive Customers"),
    NEW("New Customers"),
    INACTIVE("Inactive Customers"),
    POTENTIAL_LOYAL("Potential Loyal Customers");

    private final String displayName;

    CustomerSegment(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
