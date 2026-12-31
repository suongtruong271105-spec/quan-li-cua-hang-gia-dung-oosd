package com.householdstore.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.householdstore.domain.SavedCartItem;

public interface SavedCartItemRepository
        extends JpaRepository<SavedCartItem, Long> {

    List<SavedCartItem> findByOwnerUsernameOrderByIdAsc(
            String ownerUsername);

    Optional<SavedCartItem> findByOwnerUsernameAndProductIdentifier(
            String ownerUsername,
            String productIdentifier);
}