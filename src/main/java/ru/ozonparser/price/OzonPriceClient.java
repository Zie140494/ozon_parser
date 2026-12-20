package ru.ozonparser.price;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/** Reads machine-readable product offers, never arbitrary numbers from the page. */
@Component
public class OzonPriceClient implements PriceClient {
    private final ObjectMapper mapper;
    public OzonPriceClient(ObjectMapper mapper) { this.mapper = mapper; }

    @Override
    public BigDecimal fetchPrice(String url) throws IOException {
        Document document = Jsoup.connect(url)
            .userAgent("Mozilla/5.0 (compatible; PriceMonitor/1.0)")
            .timeout(15000).maxBodySize(2_000_000).followRedirects(false).get();
        return parsePrice(document);
    }

    BigDecimal parsePrice(Document document) throws IOException {
        for (Element script : document.select("script[type=application/ld+json]")) {
            try {
                BigDecimal price = findProductPrice(mapper.readTree(script.data()));
                if (price != null) return price;
            } catch (RuntimeException | IOException ignored) {
                // A page can contain unrelated or malformed JSON-LD blocks.
            }
        }
        Element price = document.selectFirst("meta[property=product:price:amount]");
        Element currency = document.selectFirst("meta[property=product:price:currency]");
        if (price != null && currency != null && "RUB".equalsIgnoreCase(currency.attr("content"))) {
            BigDecimal value = positive(price.attr("content"));
            if (value != null) return value;
        }
        throw new IOException("No RUB product offer found in page (possibly blocked or page format changed)");
    }

    private BigDecimal findProductPrice(JsonNode node) {
        if (node == null) return null;
        if (node.isArray()) {
            for (JsonNode child : node) { BigDecimal result = findProductPrice(child); if (result != null) return result; }
        } else if (node.isObject()) {
            JsonNode type = node.path("@type");
            boolean product = "Product".equals(type.asText());
            if (type.isArray()) for (JsonNode t : type) product |= "Product".equals(t.asText());
            if (product) return offerPrice(node.path("offers"));
            // JSON-LD commonly wraps entities in @graph.
            return findProductPrice(node.get("@graph"));
        }
        return null;
    }

    private BigDecimal offerPrice(JsonNode offers) {
        if (offers.isArray()) {
            for (JsonNode offer : offers) { BigDecimal result = offerPrice(offer); if (result != null) return result; }
            return null;
        }
        if (offers.isObject() && "RUB".equalsIgnoreCase(offers.path("priceCurrency").asText())) {
            return positive(offers.path("price").asText());
        }
        return null;
    }

    private BigDecimal positive(String text) {
        try { BigDecimal value = new BigDecimal(text); return value.signum() > 0 ? value : null; }
        catch (NumberFormatException ex) { return null; }
    }
}
