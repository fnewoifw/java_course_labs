package space.cosmocats.marketplace.shared.domain;

/**
 * Every business rule the domain enforces, in one place.
 * The code ends up in the {@code rule} member of the 422 problem detail, so clients can react to a specific rule.
 */
public enum BusinessRule {
    AMOUNT_NOT_NEGATIVE("amount-not-negative"),
    AMOUNT_FITS_CURRENCY("amount-fits-currency"),
    SAME_CURRENCY("same-currency"),
    CURRENCY_CONVERTIBLE("currency-convertible"),
    PRODUCT_NAME_REQUIRED("product-name-required"),
    PRODUCT_NAME_COSMIC("product-name-cosmic"),
    PRODUCT_DESCRIPTION_REQUIRED("product-description-required"),
    PRODUCT_PRICE_POSITIVE("product-price-positive"),
    PRODUCT_SELLER_EMAIL_REQUIRED("product-seller-email-required"),
    PRODUCT_CATEGORY_EXISTS("product-category-exists"),
    STOCK_NOT_NEGATIVE("stock-not-negative"),
    STOCK_SUFFICIENT("stock-sufficient"),
    CATEGORY_NAME_REQUIRED("category-name-required"),
    CATEGORY_DESCRIPTION_REQUIRED("category-description-required"),
    CATEGORY_NOT_OWN_PARENT("category-not-own-parent"),
    CATEGORY_PARENT_EXISTS("category-parent-exists"),
    CATEGORY_HIERARCHY_ACYCLIC("category-hierarchy-acyclic"),
    LINE_QUANTITY_POSITIVE("line-quantity-positive"),
    CART_CONTAINS_PRODUCT("cart-contains-product"),
    ORDER_HAS_LINES("order-has-lines"),
    ORDER_PRODUCT_EXISTS("order-product-exists"),
    ORDER_TRANSITION_ALLOWED("order-transition-allowed"),
    ORDER_DELETABLE("order-deletable");

    private final String code;

    BusinessRule(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Throws when {@code condition} is false. Keeps the guard clauses in the domain one line each. */
    public void require(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleViolationException(this, message);
        }
    }
}
