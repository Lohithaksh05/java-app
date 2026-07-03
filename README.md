# Product API — Simple Java CRUD Backend

A minimal Spring Boot REST API exposing CRUD endpoints for a `Product` resource,
backed by an in-memory H2 database. Built as a **test target** for a
vulnerability-scanning / auto-fix agent that finds issues, fixes them, and raises PRs.

## Tech stack

- Java 21+ (tested on JDK 26)
- Spring Boot 3.4.1 (Web, Data JPA, Validation)
- H2 in-memory database
- Maven (via the included Maven Wrapper — no local Maven install needed)

## Run

```bash
# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`.
Seed data (3 products) is inserted automatically on startup.

## Run tests

```bash
./mvnw test        # or mvnw.cmd test on Windows
```

## API endpoints

Base path: `/api/products`

| Method | Path                       | Description            | Body            |
|--------|----------------------------|------------------------|-----------------|
| GET    | `/api/products`            | List all products      | —               |
| GET    | `/api/products/{id}`       | Get one product by id  | —               |
| GET    | `/api/products/search?name=` | Search products by name | —             |
| POST   | `/api/products`            | Create a product       | Product JSON    |
| PUT    | `/api/products/{id}`       | Update a product       | Product JSON    |
| DELETE | `/api/products/{id}`       | Delete a product       | —               |

### Product JSON

```json
{
  "name": "Keyboard",
  "description": "Mechanical keyboard",
  "price": 79.99,
  "quantity": 25
}
```

`name` must not be blank; `price` and `quantity` must be zero or positive
(returns HTTP 400 with field errors otherwise).

### Example requests

```bash
# List
curl http://localhost:8080/api/products

# Create
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Webcam","description":"1080p","price":59.99,"quantity":15}'

# Get by id
curl http://localhost:8080/api/products/1

# Update
curl -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Keyboard","description":"RGB","price":89.99,"quantity":20}'

# Delete
curl -X DELETE http://localhost:8080/api/products/1
```

## H2 console

Available at `http://localhost:8080/h2-console`
(JDBC URL `jdbc:h2:mem:productdb`, user `sa`, empty password).

## Intentional issues (test targets for the fix agent)

This project deliberately contains at least one known flaw so an automated agent
has something concrete to detect, fix, and open a PR for:

- **SQL injection** in `ProductSearchService.searchByName(...)` — user input is
  concatenated directly into a native SQL query. A correct fix uses a
  parameterized query (e.g. a bound `:name` parameter or a Spring Data derived
  query). See `src/main/java/com/example/productapi/service/ProductSearchService.java`.

Feel free to add more.
