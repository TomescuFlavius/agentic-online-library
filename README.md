# online-library

Schelet: API-ul Spring Boot și documentația în `online-library-docs/`. Comenzi în Git Bash, pe Windows, cu `mvn` (nu `mvnw`).

1. Docker pornit. MySQL local îl pornești din `online-library-api/`, cu `docker-compose.yaml`-ul pe care îl scrii la pasul `compose-local` din `PASI.md` (MySQL pe `127.0.0.1:3308`): `docker compose up -d --wait`.
2. `cd online-library-api`, apoi `export DB_PASSWORD=library` (aceeași valoare ca în compose) și `mvn spring-boot:run`, în terminalul acesta; fără `DB_PASSWORD` exportat aplicația nu pornește. Îl oprești cu Ctrl+C.
3. Într-un terminal Git Bash separat, cât API-ul rulează: `curl localhost:8070/actuator/health` → un JSON care conține `"status":"UP"`.
4. Testele: `mvn test` în `online-library-api` (unit cu Mockito + `@WebMvcTest`; nu cer Docker).

`online-library-ops/` e compose-ul de server (de la pasul O), nu baza ta locală. Planul și ordinea pașilor: `online-library-docs/PLAN.md`.

În log, pe schelet, Flyway scrie că nu are ce aplica (0 migrations): migrările apar abia în F1.
