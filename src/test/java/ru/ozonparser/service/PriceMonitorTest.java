package ru.ozonparser.service;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import ru.ozonparser.model.TrackedProduct;
import ru.ozonparser.model.TrackedProductRepository;
import ru.ozonparser.price.PriceClient;

class PriceMonitorTest {
    @Test void failureForOneProductDoesNotStopOthers() throws Exception {
        var repository = mock(TrackedProductRepository.class);
        var mongo = mock(MongoTemplate.class);
        var client = mock(PriceClient.class);
        var first = new TrackedProduct("alice", "first"); first.id = "1";
        var second = new TrackedProduct("alice", "second"); second.id = "2";
        when(repository.findAll()).thenReturn(List.of(first, second));
        when(client.fetchPrice("first")).thenThrow(new java.io.IOException("blocked"));
        when(client.fetchPrice("second")).thenReturn(new BigDecimal("10"));
        new PriceMonitor(repository, mongo, client).checkProducts();
        verify(mongo, times(1)).findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(TrackedProduct.class));
    }
    @Test void invalidPriceDoesNotUpdateMinimum() throws Exception {
        var repository = mock(TrackedProductRepository.class);
        var mongo = mock(MongoTemplate.class);
        var client = mock(PriceClient.class);
        var product = new TrackedProduct("alice", "url"); product.id = "1";
        when(repository.findAll()).thenReturn(List.of(product));
        when(client.fetchPrice("url")).thenReturn(BigDecimal.ZERO);
        new PriceMonitor(repository, mongo, client).checkProducts();
        verifyNoInteractions(mongo);
    }
}
