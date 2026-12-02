# Microsserviços com Spring Cloud

Uma loja fictícia em Java 21, Spring Boot 3.5 e Spring Cloud 2025.0. O exemplo mostra como registrar serviços no Eureka, encaminhar chamadas pelo Spring Cloud Gateway e localizar o catálogo pelo Spring Cloud LoadBalancer.

| Módulo | Porta | Responsabilidade |
| --- | --- | --- |
| `discovery-server` | 8761 | Registro de serviços com Eureka |
| `api-gateway` | 8090 | Entrada da API e roteamento por nome de serviço |
| `catalog-service` | 8091 | Lista produtos e consulta preços |
| `order-service` | 8092 | Cria pedidos e calcula o total com o preço retornado pelo catálogo |

```mermaid
flowchart LR
    Cliente --> Gateway
    Gateway --> Catalogo[Catálogo]
    Gateway --> Pedidos
    Pedidos --> Catalogo
    Gateway -. descoberta .-> Eureka
    Catalogo -. registro .-> Eureka
    Pedidos -. registro .-> Eureka
```

O catálogo tem dois produtos predefinidos. Os pedidos ficam em memória e são apagados quando o serviço reinicia.

## Executar localmente

Com Java 21 e Maven 3.9 ou superior, compile na raiz do repositório.

```bash
mvn verify
```

Inicie cada serviço em um terminal separado a partir da raiz. Espere o Eureka iniciar antes de subir os demais.

```bash
java -jar discovery-server/target/discovery-server-1.0.0.jar
java -jar catalog-service/target/catalog-service-1.0.0.jar
java -jar order-service/target/order-service-1.0.0.jar
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

Abra <http://localhost:8761> para acompanhar o registro. Aguarde alguns segundos para o gateway atualizar sua lista de serviços.

## Experimentar a API

```bash
curl http://localhost:8090/produtos
curl http://localhost:8090/produtos/1
curl -i http://localhost:8090/pedidos \
  -H 'Content-Type: application/json' \
  -d '{"produtoId":1,"quantidade":2}'
```

O pedido retorna HTTP 201 e total de R$ 39,80. Use o campo `id` da resposta para consultá-lo.

```bash
curl http://localhost:8090/pedidos/ID_DO_PEDIDO
```

Uma quantidade inválida retorna HTTP 400. Um produto ou pedido inexistente retorna HTTP 404. Se o serviço de pedidos não conseguir consultar o catálogo, retorna HTTP 503.

## Teste de integração

Com Bash, curl e jq instalados, execute os comandos abaixo com as quatro portas livres. O teste inicia os serviços, verifica o fluxo pelo gateway e encerra os processos que iniciou. O GitHub Actions executa a mesma verificação.

```bash
mvn verify
bash scripts/smoke.sh
```
