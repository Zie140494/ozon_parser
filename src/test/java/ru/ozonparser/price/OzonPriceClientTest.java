package ru.ozonparser.price;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

class OzonPriceClientTest {
    private final OzonPriceClient client = new OzonPriceClient(new ObjectMapper());
    @Test void parsesProductOfferInGraph() throws Exception {
        var html = Jsoup.parse("<script type='application/ld+json'>{\"@graph\":[{\"@type\":\"Product\",\"offers\":{\"price\":\"1234.50\",\"priceCurrency\":\"RUB\"}}]}</script>");
        assertEquals(new BigDecimal("1234.50"), client.parsePrice(html));
    }
    @Test void rejectsUnrelatedPriceAndOtherCurrencies() {
        var html = Jsoup.parse("<script type='application/ld+json'>{\"@type\":\"Product\",\"offers\":{\"price\":12,\"priceCurrency\":\"USD\"}}</script><span>999</span>");
        assertThrows(IOException.class, () -> client.parsePrice(html));
    }
    @Test void parsesMetaPrice() throws Exception {
        var html = Jsoup.parse("<meta property='product:price:amount' content='99.50'><meta property='product:price:currency' content='RUB'>");
        assertEquals(new BigDecimal("99.50"), client.parsePrice(html));
    }
}
