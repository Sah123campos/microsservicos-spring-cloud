package dev.loja.order;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/pedidos")
class OrderController {
    private final ConcurrentMap<UUID, Order> orders = new ConcurrentHashMap<>();
    private final CatalogClient catalog;

    OrderController(CatalogClient catalog) {
        this.catalog = catalog;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Order create(@RequestBody NewOrder request) {
        if (request.produtoId() <= 0 || request.quantidade() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe produtoId e quantidade positivos");
        }
        CatalogClient.Product product = catalog.find(request.produtoId());
        BigDecimal total = product.preco().multiply(BigDecimal.valueOf(request.quantidade()));
        Order order = new Order(UUID.randomUUID(), product.id(), product.nome(), request.quantidade(), total);
        orders.put(order.id(), order);
        return order;
    }

    @GetMapping("/{id}")
    Order find(@PathVariable UUID id) {
        Order order = orders.get(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido inexistente");
        }
        return order;
    }

    record NewOrder(long produtoId, int quantidade) {}

    record Order(UUID id, long produtoId, String produto, int quantidade, BigDecimal total) {}
}
