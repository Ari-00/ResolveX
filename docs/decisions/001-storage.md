# ADR 001 · Accepted
Use Spring JDBC and PostgreSQL. Conditional version updates, RETURNING, windowed candidate selection and transactional locks are explicit in SQL. This simplifies inspecting plans but ties the service to PostgreSQL. Spring Data JPA owns routing_config. Hibernate version checks apply to routing edits. Moving SQL into repositories would reduce the size of Desk.
