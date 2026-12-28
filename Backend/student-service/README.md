# Student Service Docker

The Student Service can be run in Docker while Eureka and the API Gateway are
started locally. Set local RabbitMQ credentials in PowerShell before running
any Compose command (Compose validates variables for the whole file):

```powershell
$env:RABBITMQ_DEFAULT_USER = "educonnect"
$env:RABBITMQ_DEFAULT_PASS = "choose-a-local-password"
```

From the repository root, start the Student Service:

```powershell
docker compose up --build student-service
```

The container publishes port `8082` and registers with the local Eureka server
at `http://localhost:8761/eureka/`. Start Eureka before starting the container.
The Gateway can then route requests to the registered service, for example:

```text
http://localhost:8090/student-service/api/etudiants
```

Stop the container with `Ctrl+C`, or run `docker compose down` from the
repository root.

RabbitMQ is available as a shared broker in the Compose file. Set local
development credentials as shown above, then start the broker:

```powershell
docker compose up -d rabbitmq
```

The AMQP endpoint is `localhost:5672`; the management UI is
`http://localhost:15672`. Containers on this Compose network should connect to
host `rabbitmq` on port `5672`. The credentials are required at startup and
should be kept out of source control.

The Student Service is not yet configured as a RabbitMQ producer or consumer.
Each service owner should add its own AMQP dependency, exchange/queue bindings,
and producer or listener in their service branch. Agree on event names and
payloads before wiring services together. This keeps the broker shared without
changing any teammate's REST endpoints or service implementation.

The service currently uses its existing in-memory H2 database. Its data is
therefore temporary and is not retained when the container is recreated.
