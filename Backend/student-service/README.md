# Student Service Docker

The Student Service can be run in Docker while Eureka and the API Gateway are
started locally. From the repository root:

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

This compose file currently contains only the Student Service, so it does not
replace or change any teammate's service configuration. When their Dockerfiles
are ready, integrate those services into this shared compose file and use the
Compose service names for inter-container communication.

The service currently uses its existing in-memory H2 database. Its data is
therefore temporary and is not retained when the container is recreated.
