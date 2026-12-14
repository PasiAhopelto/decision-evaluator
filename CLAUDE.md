# decision-evaluator

Spring Boot 4 (Java 21, Maven) web app with an in-memory H2 database and an htmx UI
(server-rendered Thymeleaf templates). See `README.md` for running the app,
`doc/data-model.txt` for the data model and `doc/data-import.txt` for the CSV import.

## Commands

- Run tests: `./mvnw test` (run before every push; all tests must pass)
- Run the app: `./mvnw spring-boot:run`, then open http://localhost:8080

## Code conventions

`ConventionsTests` enforces the logging, JDBC and read-only entity rules below, so breaking
them fails the build.

- Logging: use Lombok's `@Slf4j`. Do not declare loggers by hand (`LoggerFactory.getLogger`),
  and do not use `System.out`/`System.err` or `printStackTrace`.
- Database access outside JPA: use Spring's JDBC support (`JdbcTemplate`), not raw JDBC
  (`Connection`, `PreparedStatement`, `ResultSet`).
- Prefer established libraries over hand-written implementations, e.g. Apache Commons CSV
  for CSV parsing. Use the version managed by Spring Boot where one exists.
- UI: Thymeleaf pages plus htmx. Endpoints called by htmx return HTML fragments
  (`templates/fragments/`), not JSON.
- Queries: `query.VotingQueryService` implements the definitions in `doc/data-queries.txt`
  (party votes, scores) and is what the UI uses; there is no JSON REST API. Read data through
  the read-only Spring Data repositories in `domain` (they extend `Repository`, not
  `JpaRepository`). Invalid requests are logged and shown as an HTML error fragment.
- Languages: the UI is Finnish by default, with English and Swedish (`config.LocaleConfig`,
  `?lang=fi|en|sv`, remembered in the `lang` cookie). Never hard-code UI text: put it in
  `messages.properties` (Finnish), `messages_en.properties` and `messages_sv.properties`, with
  the same keys in all three (`MessagesTests` checks). Messages always use MessageFormat, so
  write apostrophes as `''`. Errors shown to users carry a message code
  (`InvalidRequestException`); logs stay in English.
- UI phases are specified in `doc/ui-specification-phase-*.txt`. Keep markup plain and
  semantic with class names on the elements, so styling can be added without changing it.

## Database

- H2 runs in memory and must only be reachable from the backend: no H2 web console, no
  H2 TCP server.
- Flyway owns the schema (`src/main/resources/db/migration`). Never edit a migration that
  has been merged; add a new `V<n>__<description>.sql` instead. Hibernate runs with
  `ddl-auto=validate`, so entities must match the schema.
- Migration SQL must be portable between H2 and PostgreSQL.

## Data

- All data is imported at startup from CSV files in `src/main/resources/data/` and is
  read-only at runtime. The import is a Flyway `afterMigrate` callback
  (`dataimport.CsvDataImportCallback`); a malformed file must stop startup with the file
  and line in the error.
- Ids come from the CSV files and are stable; the database does not generate ids.
- JPA entities are read-only: `@Immutable`, no setters, no public constructors, no
  cascades, unmodifiable collections. `equals` compares `getId()` so it works with
  Hibernate proxies.
- The data model has no representatives: each party's YES / NO / ABSTAIN / ABSENT counts per
  resolution (`party_vote`, `party_votes.csv`) are all that is stored (`doc/data-model.txt`).
- Sample data in the repository is fictional.

## Pull requests

- Keep each PR to one topic (e.g. data model only, or one CSV file and its import);
  put follow-up work in a separate PR.
