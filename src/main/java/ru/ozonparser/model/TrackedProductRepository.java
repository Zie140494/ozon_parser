package ru.ozonparser.model;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TrackedProductRepository extends MongoRepository<TrackedProduct, String> {
    List<TrackedProduct> findByUserId(String userId);
    Optional<TrackedProduct> findByIdAndUserId(String id, String userId);
}
