package ru.ozonparser.price;

import java.io.IOException;
import java.math.BigDecimal;

public interface PriceClient {
    BigDecimal fetchPrice(String url) throws IOException;
}
