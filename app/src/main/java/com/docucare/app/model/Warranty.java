package com.docucare.app.model;

import java.util.ArrayList;
import java.util.List;

/** Product warranty: no ID number, but a product and a shop. */
public class Warranty extends Document {

    private String productName;
    private String shopName;

    @Override
    public String getCategory() {
        return CATEGORY_WARRANTY;
    }

    @Override
    public String getSubtitle() {
        String shop = (shopName == null || shopName.isEmpty()) ? "" : "  •  " + shopName;
        return "Warranty  •  " + productName + shop;
    }

    /** "Renewing" a warranty = claiming it or buying an extension. */
    @Override
    public List<RequiredItem> getRequiredItems() {
        List<RequiredItem> items = new ArrayList<>();
        items.add(new RequiredItem("Purchase receipt / invoice"));
        items.add(new RequiredItem("Warranty card"));
        items.add(new RequiredItem("Product serial number"));
        items.add(new RequiredItem("Contact " + (shopName == null || shopName.isEmpty() ? "the shop" : shopName)));
        return items;
    }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
}
