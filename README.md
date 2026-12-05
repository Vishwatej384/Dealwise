# Dealwise

Dealwise is a demo storefront for browsing and comparing sample product deals.
The Spring Boot application serves the vanilla JavaScript storefront and the
catalog and account APIs from one origin. The Java backend uses JDBC, BCrypt
password hashes, and expiring JWTs for profile actions.

## Fresh checkout

Install Java 17+ (JDK) and Maven 3.9+, then run from the repository root.

```sh
cd backend
mvn clean verify
java -jar target/dealwise-backend-1.0.0.jar
```

Open http://127.0.0.1:8080. The app creates its local H2 database in
`backend/data/` when launched with these commands. No database server or API
key is needed. Try **Top Deals**, open a product, and add it to the cart. Then
create an account, sign in, edit your profile, and refresh to verify the save.
Sign in and place a test order with a server catalog item. Purchase History shows orders saved to your account.

## Configuration

| Variable | Default or purpose |
| --- | --- |
| `DEALWISE_BIND_ADDRESS` | `127.0.0.1` for local use |
| `DEALWISE_DB_URL`, `DEALWISE_DB_USER`, `DEALWISE_DB_PASSWORD` | Local H2 by default. Override for an existing MySQL database. |
| `DEALWISE_JWT_SECRET` | A key is generated for local runs. Supply a stable secret of at least 32 UTF-8 bytes if sessions must survive restarts. |

For hosted evaluation, put the application behind HTTPS, use a persistent
database or volume, and use an externally managed signing secret. To disable
sample inserts on a hosted database, set
`SPRING_SQL_INIT_DATA_LOCATIONS=optional:classpath:no-demo-data.sql`.
Fresh startup applies `schema.sql`; review the schema before pointing the
app at an existing database.

## Scope

Catalog prices and discounts are samples. The cart, comparisons, and wishlist are browser-local. Test orders are stored server-side with prices calculated from the catalog. Older browser-local demo orders are not imported. Checkout does not collect payment details,
process money, or create a shipment. Public e-commerce use would require
production account controls, a payment provider and fulfillment workflow.

## Container deployment

```sh
docker build -t dealwise .
docker volume create dealwise-data
docker run --rm -p 127.0.0.1:8080:8080 \
  --env DEALWISE_JWT_SECRET -v dealwise-data:/app/data dealwise
```

Export a randomly generated `DEALWISE_JWT_SECRET` before starting the container.
The production profile requires it. Public hosting needs TLS at the reverse
proxy and persistent writable storage for H2, or a separately managed database.
Use a single replica with H2.

The checkout client sends a UUID in the `Idempotency-Key` header. Repeating
that key with the same items returns the existing receipt. Reusing it with
different items returns a conflict. Run the test suite before releasing.
