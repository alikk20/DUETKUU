package com.duetkuuu.repository;

import com.duetkuuu.entity.WishlistItem;
import com.duetkuuu.entity.enums.WishlistStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
    List<WishlistItem> findAllByOrderByStatusAscAddedDateDesc();
    Optional<WishlistItem> findTopByStatusOrderByAddedDateDesc(WishlistStatus status);
}
