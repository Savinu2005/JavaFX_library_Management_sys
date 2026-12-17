# BookNest - Layered Architecture + Hibernate

Standalone JavaFX library management application. This stage separates business operations into BO interfaces and implementations, and persistence into generic CRUD and specialized DAO interfaces backed by Hibernate ORM. Factories compose the layers; DTOs and the original MySQL schema remain intact.

Open the [LibraryManagementSystem](LibraryManagementSystem) Maven project in IntelliJ IDEA. See [setup, architecture and test steps](LibraryManagementSystem/README.md).

The repository root contains the Git history; the Maven pom.xml is in LibraryManagementSystem.
