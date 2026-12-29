# Student Service Docker

The Student Service and its supporting services can be started from the
repository root. For local development, set RabbitMQ credentials before
starting Compose so all services use the same broker account:

```powershell
$env:RABBITMQ_DEFAULT_USER = "educonnect"
$env:RABBITMQ_DEFAULT_PASS = "choose-a-local-password"
docker compose up --build student-service
```

The Compose file uses `educonnect` as a development-only default if these
variables are not set. Do not use the default credentials outside local
development.

The container publishes port `8082` and registers with the Eureka server on the
Compose network. The Gateway can then route requests to the registered service,
for example:

```text
http://localhost:8090/student-service/api/etudiants
```

Stop the container with `Ctrl+C`, or run `docker compose down` from the
repository root.

RabbitMQ is available as a shared broker in the Compose file. Start the broker
with the configured credentials:

```powershell
docker compose up -d rabbitmq
```

The AMQP endpoint is `localhost:5672`; the management UI is
`http://localhost:15672`. Containers on this Compose network should connect to
host `rabbitmq` on port `5672`. The broker data is persisted in the
`rabbitmq-data` volume.

The Student Service is not yet configured as a RabbitMQ producer or consumer.
Each service owner should add its own AMQP dependency, exchange/queue bindings,
and producer or listener in their service branch. Agree on event names and
payloads before wiring services together. This keeps the broker shared without
changing any teammate's REST endpoints or service implementation.

The service currently uses its existing in-memory H2 database. Its data is
therefore temporary and is not retained when the container is recreated.
