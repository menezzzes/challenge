# EBANX Account API

A small in-memory API for account balances, with deposit, withdraw and transfer events.
Built for the EBANX take-home assignment.

## Requirements

- Java 21

Maven does not need to be installed: the project uses the Maven Wrapper (`./mvnw`).

## Running

```bash
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080`.

## Testing

```bash
./mvnw test
```

- `AccountServiceTest`: unit tests for the business rules, using `new AccountService()` without Spring.
- `AccountControllerTest`: integration tests with MockMvc and the real service. It reproduces the official test flow and the main error cases.

## Endpoints

### Reset state

```bash
curl -X POST localhost:8080/reset
# 200 OK
```

### Get balance

```bash
curl "localhost:8080/balance?account_id=100"
# 200 20      (existing account)
# 404 0       (non-existing account)
```

### Deposit

Creates the account if it does not exist.

```bash
curl -X POST localhost:8080/event -H "Content-Type: application/json" \
  -d '{"type":"deposit","destination":"100","amount":10}'
# 201 {"destination":{"id":"100","balance":10}}
```

### Withdraw

```bash
curl -X POST localhost:8080/event -H "Content-Type: application/json" \
  -d '{"type":"withdraw","origin":"100","amount":5}'
# 201 {"origin":{"id":"100","balance":15}}
# 404 0       (non-existing origin)
```

### Transfer

Creates the destination account if it does not exist.

```bash
curl -X POST localhost:8080/event -H "Content-Type: application/json" \
  -d '{"type":"transfer","origin":"100","amount":15,"destination":"300"}'
# 201 {"origin":{"id":"100","balance":0},"destination":{"id":"300","balance":15}}
# 404 0       (non-existing origin)
```

## Technical decisions

- **In-memory `Map`**: balances are stored in a `HashMap<String, BigDecimal>` inside `AccountService`. Durability is not a requirement, so there is no database.
- **`BigDecimal` for money**: avoids the rounding errors of `double`/`float`. Values are compared with `compareTo`.
- **Business logic separated from HTTP**: `AccountService` holds the state and the rules and knows nothing about HTTP. `AccountController` only reads requests, calls the service and maps results and errors to status codes.
- **One lock (`synchronized`)**: every public service method is `synchronized`, so only one operation runs at a time. A plain `HashMap` is safe under this lock. This favors correctness over throughput, which is fine for this scope.
- **Atomic transfer**: a transfer validates everything (amount, accounts, funds) before changing any balance. The debit and the credit happen inside the same synchronized method, so no other request can see one without the other. `ConcurrentHashMap` alone would not give this: it protects each single map operation, not a sequence of reads and writes on two accounts.
- **Read-only balance query**: `GET /balance` never creates an account.

## Decisions not defined by the official spec

These cases return `400 Bad Request` and do not change any state:

- Insufficient funds (withdraw or transfer).
- Invalid input: missing account id, missing, zero or negative amount, missing or unknown event type.
- Transfer to the same account.

Other details:

- The `400` body is a short plain-text message (for example `Insufficient funds`).
- Input is validated before account existence. For example, a withdraw with a negative amount from a non-existing account returns `400`, not `404`.
- A failed transfer never creates the destination account.
- Malformed JSON and `GET /balance` without `account_id` return Spring's default `400` response.

## Limitations

- State is kept in memory only and is lost when the application restarts.
- The single lock serializes all operations, which limits throughput under heavy load.

## Exposing with ngrok

To run the official test suite at https://ipkiss.ebanx.ninja/, the API must be reachable from the internet:

```bash
./mvnw spring-boot:run
ngrok http 8080
```

Then submit the HTTPS URL shown by ngrok to the tester.
