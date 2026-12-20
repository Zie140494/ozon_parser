package ru.ozonparser.service;

import java.math.BigDecimal;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.ozonparser.model.TrackedProduct;
import ru.ozonparser.model.TrackedProductRepository;
import ru.ozonparser.price.PriceClient;

@Service
public class PriceMonitor {
    private static final Logger log = LoggerFactory.getLogger(PriceMonitor.class);
    private final TrackedProductRepository repository;
    private final MongoTemplate mongo;
    private final PriceClient priceClient;
    public PriceMonitor(TrackedProductRepository repository, MongoTemplate mongo, PriceClient priceClient) {
        this.repository = repository; this.mongo = mongo; this.priceClient = priceClient;
    }

    @Scheduled(fixedDelayString = "${monitor.interval-ms:1800000}")
    public void checkProducts() {
        for (TrackedProduct product : repository.findAll()) {
            try { check(product); }
            catch (Exception ex) { log.warn("Price check failed for product {}: {}", product.id, ex.toString()); }
        }
    }

    void check(TrackedProduct product) throws Exception {
        BigDecimal current = priceClient.fetchPrice(product.url);
        if (current == null || current.signum() <= 0) throw new IllegalArgumentException("Invalid price");
        // Atomically initialize the baseline, or replace it only when the new value is lower.
        // Returning the previous document prevents duplicate alerts from overlapping checks.
        Query query = Query.query(Criteria.where("_id").is(product.id).orOperator(
            Criteria.where("minimumPrice").exists(false), Criteria.where("minimumPrice").is(null),
            Criteria.where("minimumPrice").gt(current)));
        Update update = new Update().set("minimumPrice", current).set("minimumAt", Instant.now());
        TrackedProduct previous = mongo.findAndModify(query, update, FindAndModifyOptions.options().returnNew(false), TrackedProduct.class);
        if (previous != null && previous.minimumPrice != null) {
            log.info("NOTIFICATION STUB: user={}, product={}, url={}, previous minimum={} RUB, new minimum={} RUB",
                previous.userId, previous.id, previous.url, previous.minimumPrice, current);
        }
    }
}
