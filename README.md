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

## ⚠️ Intentional vulnerabilities (SAST test targets)

> **This is a deliberately vulnerable sandbox app** — do not deploy it. Every
> item below is planted so a SAST scan (Semgrep, SonarQube, CodeQL,
> SpotBugs/FindSecBugs, Snyk Code, gitleaks) produces findings, and so a fix
> agent has concrete issues to remediate and open PRs for.

### SQL injection (CWE-89)
- `service/ProductSearchService.java` → `searchByName(...)` — user input
  concatenated into a native SQL query. Exposed at `GET /api/products/search?name=`.
  Fix: parameterized/bound query or a Spring Data derived query.

### Hardcoded secrets (CWE-798 / CWE-259 / CWE-321)
- `security/Secrets.java` — hardcoded password, API key, AES key, JWT secret.
- `src/main/resources/application.properties` — `app.api-key`,
  `app.aws-secret-access-key`, `app.jwt-secret`, `app.admin-password`.

### Endpoint vulnerabilities in `controller/VulnerableController.java` (`/api/vuln/*`)

| # | Vulnerability | CWE | Endpoint |
|---|---------------|-----|----------|
| 1 | OS command injection | CWE-78 | `GET /api/vuln/exec?cmd=` |
| 2 | Path traversal | CWE-22 | `GET /api/vuln/read?file=` |
| 3 | Weak hash (MD5) | CWE-327 | `GET /api/vuln/hash?input=` |
| 4 | Weak cipher (AES/ECB + hardcoded key) | CWE-327 / CWE-321 | `GET /api/vuln/encrypt?data=` |
| 5 | Insecure randomness | CWE-330 | `GET /api/vuln/token` |
| 6 | XXE injection | CWE-611 | `POST /api/vuln/xml` (XML body) |
| 7 | SSRF | CWE-918 | `GET /api/vuln/fetch?url=` |
| 8 | Insecure deserialization | CWE-502 | `POST /api/vuln/deserialize` (octet-stream) |
| 9 | Open redirect | CWE-601 | `GET /api/vuln/redirect?url=` |
| 10 | Reflected XSS | CWE-79 | `GET /api/vuln/greet?name=` |
| 11 | Trust-all TLS / improper cert validation | CWE-295 | `GET /api/vuln/fetch-insecure?url=` |
| 12 | Sensitive data logging + hardcoded credential check | CWE-532 | `POST /api/vuln/login?username=&password=` |

### Running a SAST scan (example: Semgrep)

```bash
pip install semgrep
semgrep --config "p/java" --config "p/secrets" .
```

Other scanners: SonarQube (`sonar-scanner`), Snyk (`snyk code test`),
CodeQL, or SpotBugs with the FindSecBugs plugin.
