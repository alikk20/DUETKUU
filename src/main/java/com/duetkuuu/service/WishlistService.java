package com.duetkuuu.service;

import com.duetkuuu.entity.WishlistItem;
import com.duetkuuu.entity.enums.WishlistStatus;
import com.duetkuuu.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;

    public WishlistService(WishlistRepository wishlistRepository) {
        this.wishlistRepository = wishlistRepository;
    }

    @Transactional(readOnly = true)
    public List<WishlistItem> findAll() {
        return wishlistRepository.findAllByOrderByStatusAscAddedDateDesc();
    }

    @Transactional
    public WishlistItem create(String itemName, BigDecimal price, String notes) {
        validate(itemName, price);
        WishlistItem item = new WishlistItem();
        item.setItemName(itemName.trim());
        item.setPrice(price);
        item.setNotes(notes);
        item.setStatus(WishlistStatus.NOT_PURCHASED);
        return wishlistRepository.save(item);
    }

    @Transactional
    public WishlistItem update(Long id, String itemName, BigDecimal price, String notes, WishlistStatus status) {
        validate(itemName, price);
        WishlistItem item = wishlistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item wishlist tidak ditemukan."));
        item.setItemName(itemName.trim());
        item.setPrice(price);
        item.setNotes(notes);
        if (status != null) {
            item.setStatus(status);
        }
        return wishlistRepository.save(item);
    }

    @Transactional
    public void toggleStatus(Long id) {
        WishlistItem item = wishlistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item wishlist tidak ditemukan."));
        item.setStatus(item.getStatus() == WishlistStatus.NOT_PURCHASED
                ? WishlistStatus.PURCHASED
                : WishlistStatus.NOT_PURCHASED);
        wishlistRepository.save(item);
    }

    @Transactional
    public void delete(Long id) {
        wishlistRepository.deleteById(id);
    }

    private void validate(String itemName, BigDecimal price) {
        if (itemName == null || itemName.isBlank()) {
            throw new IllegalArgumentException("Nama barang wajib diisi.");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Harga barang harus lebih dari nol.");
        }
    }
}
