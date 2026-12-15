package com.daena.backend.wishlist.dto;

import java.util.List;

public class WishlistResponse {
    private List<WishlistItemDTO> items;

    public WishlistResponse() {
    }

    public WishlistResponse(List<WishlistItemDTO> items) {
        this.items = items;
    }

    public List<WishlistItemDTO> getItems() {
        return items;
    }

    public void setItems(List<WishlistItemDTO> items) {
        this.items = items;
    }
}
