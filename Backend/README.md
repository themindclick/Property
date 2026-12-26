# PropSell AI backend

Spring Boot 3 (Java 17 or newer) backend for the PropSell AI CRM frontend.

* Layered: `web` to `service` to `domain.port` interfaces to replaceable `adapter` classes.
* Database: PostgreSQL (Flyway migrations) or H2 for zero setup, or write your own adapter.
* WhatsApp Cloud API webhook and sender, website chatbot endpoint, rules agent and Claude agent.

**Start with [GUIDE.md](GUIDE.md).** Quick start: `mvn verify` then `mvn spring-boot:run`.
Read the "what was tested" section of the guide first.
