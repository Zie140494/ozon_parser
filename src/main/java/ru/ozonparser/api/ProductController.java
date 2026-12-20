package ru.ozonparser.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.ozonparser.model.TrackedProduct;
import ru.ozonparser.model.TrackedProductRepository;

@RestController
@RequestMapping("/api/users/{userId}/products")
public class ProductController {
    private final TrackedProductRepository repository;
    public ProductController(TrackedProductRepository repository) { this.repository = repository; }

    public record ProductRequest(@NotBlank String url) {}

    @GetMapping
    public List<TrackedProduct> list(@PathVariable String userId) { return repository.findByUserId(userId); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrackedProduct add(@PathVariable String userId, @Valid @RequestBody ProductRequest request) {
        validateUrl(request.url());
        return repository.save(new TrackedProduct(userId, request.url()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String userId, @PathVariable String id) {
        TrackedProduct product = repository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(product);
    }

    private static void validateUrl(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null ||
                    !(host.equalsIgnoreCase("ozon.ru") || host.equalsIgnoreCase("www.ozon.ru")) ||
                    uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443) ||
                    uri.getPath() == null || !uri.getPath().startsWith("/product/")) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected an HTTPS ozon.ru product URL");
        }
    }
}
