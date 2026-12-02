package dev.loja.order;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

@Component
class CatalogClient {
    private final RestClient client;

    CatalogClient(@LoadBalanced RestClient.Builder builder) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = builder.requestFactory(factory).baseUrl("http://catalog-service").build();
    }

    Product find(long id) {
        try {
            return client.get().uri("/produtos/{id}", id).retrieve().body(Product.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto inexistente", exception);
        } catch (RestClientException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catálogo indisponível", exception);
        }
    }

    record Product(long id, String nome, BigDecimal preco) {}
}

@Configuration(proxyBeanMethods = false)
class CatalogClientConfiguration {
    @Bean
    @LoadBalanced
    RestClient.Builder discoveryRestClientBuilder() {
        return RestClient.builder();
    }
}
