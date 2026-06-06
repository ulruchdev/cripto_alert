package com.example.cryptoalert.notification.infrastructure;

import com.example.cryptoalert.notification.api.Alert;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dépôt en mémoire des alertes actives.
 * Thread-safe via ConcurrentHashMap.
 * (Remplaçable par un dépôt Redis/PostgreSQL en production.)
 */
@Repository
public class InMemoryAlertRepository {

    private final Map<String, Alert> store = new ConcurrentHashMap<>();

    public Alert save(Alert alert) {
        store.put(alert.getAlertId(), alert);
        return alert;
    }

    public Optional<Alert> findById(String alertId) {
        return Optional.ofNullable(store.get(alertId));
    }

    public Collection<Alert> findAll() {
        return store.values();
    }

    public Collection<Alert> findActiveByAssetId(String assetId) {
        return store.values().stream()
                .filter(Alert::isActive)
                .filter(a -> a.getAssetId().equalsIgnoreCase(assetId))
                .toList();
    }

    public void deactivate(String alertId) {
        store.computeIfPresent(alertId, (k, a) -> a.withActive(false));
    }

    public void delete(String alertId) {
        store.remove(alertId);
    }

    public int countActive() {
        return (int) store.values().stream().filter(Alert::isActive).count();
    }
}
