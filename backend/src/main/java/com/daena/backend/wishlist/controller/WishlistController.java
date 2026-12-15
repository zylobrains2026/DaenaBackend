package com.daena.backend.wishlist.controller;

import com.daena.backend.security.SecurityUtils;
import com.daena.backend.wishlist.dto.AddToWishlistRequest;
import com.daena.backend.wishlist.dto.UpdateQuantityRequest;
import com.daena.backend.wishlist.dto.WishlistItemDTO;
import com.daena.backend.wishlist.dto.WishlistResponse;
import com.daena.backend.wishlist.service.WishlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/wishlist")
@CrossOrigin(origins = "http://localhost:3000")
public class WishlistController {

    private final WishlistService wishlistService;
    private final SecurityUtils securityUtils;

    public WishlistController(WishlistService wishlistService, SecurityUtils securityUtils) {
        this.wishlistService = wishlistService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<WishlistResponse> getUserWishlist(Authentication authentication) {
        try {
            UUID userId = securityUtils.resolveUserId(authentication);
            WishlistResponse response = wishlistService.getUserWishlist(userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/add")
    public ResponseEntity<WishlistItemDTO> addToWishlist(
            @RequestBody AddToWishlistRequest request,
            Authentication authentication) {
        try {
            UUID userId = securityUtils.resolveUserId(authentication);
            WishlistItemDTO item = wishlistService.addToWishlist(userId, request);
            return ResponseEntity.ok(item);
        } catch (RuntimeException e) {
            if (e.getMessage().equals("ALREADY_IN_WISHLIST")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<WishlistItemDTO> updateQuantity(
            @PathVariable UUID itemId,
            @RequestBody UpdateQuantityRequest request,
            Authentication authentication) {
        try {
            UUID userId = securityUtils.resolveUserId(authentication);
            WishlistItemDTO item = wishlistService.updateQuantity(userId, itemId, request.getQuantity());
            return ResponseEntity.ok(item);
        } catch (RuntimeException e) {
            if (e.getMessage().equals("Unauthorized")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> removeItem(
            @PathVariable UUID itemId,
            Authentication authentication) {
        try {
            UUID userId = securityUtils.resolveUserId(authentication);
            wishlistService.removeItem(userId, itemId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping
    public ResponseEntity<Void> clearWishlist(Authentication authentication) {
        try {
            UUID userId = securityUtils.resolveUserId(authentication);
            wishlistService.clearWishlist(userId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
