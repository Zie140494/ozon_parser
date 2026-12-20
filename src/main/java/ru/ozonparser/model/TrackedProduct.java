package ru.ozonparser.model;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("tracked_products")
public class TrackedProduct {
    @Id public String id;
    public String userId;
    public String url;
    @Field(targetType = FieldType.DECIMAL128) public BigDecimal minimumPrice;
    public Instant minimumAt;

    public TrackedProduct() {}
    public TrackedProduct(String userId, String url) { this.userId = userId; this.url = url; }
}
