package dev.loja.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/produtos")
class ProductController {
    private final List<Product> products = List.of(
            new Product(1, "Caderno", new BigDecimal("19.90")),
            new Product(2, "Estojo", new BigDecimal("34.50")));

    @GetMapping
    List<Product> list() {
        return products;
    }

    @GetMapping("/{id}")
    Product find(@PathVariable long id) {
        return products.stream()
                .filter(product -> product.id() == id)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto inexistente"));
    }

    record Product(long id, String nome, BigDecimal preco) {}
}
