# ADR-0006: Моделирование статической структуры системы «BuySmart» средствами языка UML 2.5 (Class, Component, Deployment)

## Статус
**Принято (Accepted)**

## Дата
14.12.2026

## Контекст и проблематика
В рамках лабораторных работ № 4 и № 5 для корпоративного веб-приложения «BuySmart» были разработаны концептуальная архитектура (C4), схема базы данных PostgreSQL 15, протоколы ADR-0001 – ADR-0005 и комплекс динамических поведенческих диаграмм UML 2.5 (Use Case, Activity, State Machine, Sequence).

Для непосредственной реализации устойчивого и тестируемого кода на Java 21 / Spring Boot 3 требуется строгая формализация статической структуры системы:
1. **Объектно-ориентированная декомпозиция ядра закупок и бюджетов:** спецификация классов, абстрактного суперкласса, объектов-значений, перечислений, уровней видимости (`+`, `-`, `#`), производных атрибутов и всех шести типов отношений UML 2.5.
2. **Компонентная декомпозиция и инверсия зависимостей (DIP):** выделение клиентской подсистемы, слоёв серверного приложения Spring Boot и хранилища данных с явными предоставляемыми (provided) и требуемыми (required) интерфейсами.
3. **Физическая топология развёртывания:** описание клиентских рабочих станций, Docker Host, контейнерных сред выполнения, скомпилированных артефактов (`.jar`, миграции Flyway, статика Web UI), портов и защищённых протоколов связи.

## Рассмотренные альтернативы

1. **Альтернатива 1: Плоский монолит с анемичной моделью и логикой в контроллерах (Transaction Script).**
   - *Недостатки:* невозможность выполнения требования `REQ-REUSE-001` (изоляция `BudgetControlService` от UI) и трудность достижения покрытия тестами JUnit ≥ 70 % (`REQ-MAINT-002`).
2. **Альтернатива 2: Распределённая микросервисная архитектура.**
   - *Недостатки:* прямое противоречие ограничению `REQ-DIST-001` (требуется единый монолитный сервис) и избыточная сложность распределённых транзакций при контроле бюджетов.
3. **Альтернатива 3 (Выбранная): Модульный слоистый монолит на Java 21 / Spring Boot 3 с инверсией зависимостей и контейнеризацией Docker Compose.**
   - *Преимущества:* 100 % соответствие `SRS v0.1`, полная изоляция доменного ядра, атомарные ACID-транзакции PostgreSQL и воспроизводимое развёртывание.

## Принятое решение

Утверждена система из трёх согласованных статических диаграмм UML 2.5:

1. **Диаграмма классов (`fig_6_1_class.png`):**
   - Базовый абстрактный класс `BaseEntity` с отношением **обобщения** (`<|--`) для сущностей `PurchaseRequest`, `DepartmentBudget` и `ApprovalRecord`;
   - Корень агрегата `PurchaseRequest` владеет лентой записей согласования `ApprovalRecord` через строгую **композицию** (`1 *-- 0..*`) и хранит цену `Money` (`BigDecimal`, `BYN`) с производным атрибутом `/totalAmount`;
   - Сущность `DepartmentBudget` инкапсулирует годовой лимит, резерв и списания (`Money`) с производным атрибутом `/availableBalance`;
   - Инверсия зависимостей реализована через **реализацию** (`<|..`) интерфейсов `IBudgetControlService`, `IApprovalStateMachine`, `IPurchaseRequestRepository`, `IDepartmentBudgetRepository`;
   - Сервис `ApprovalStateMachine` **агрегирует** (`o--`) контракт `IBudgetControlService`, а контроллер и прикладной сервис используют команды и DTO через **зависимость** (`..>`).

2. **Диаграмма компонентов (`fig_6_2_component.png`):**
   - Клиентская подсистема Web UI (`RequestRegistryTable`, `RequestFormModal`, `BudgetLimitWidget`, `ApiHttpClient`) потребляет интерфейс `IRestProcurementApi (HTTPS / JSON :443)`;
   - Серверная подсистема `<<subsystem>> BuySmart Backend (Java 21 / Spring Boot 3)` разделена на `Presentation Layer` (порт `HTTPS :443`, `SpringSecurityFilter`, `PurchaseRequestController`), `Application Core` (`ApprovalWorkflowService`, `ValidationPipeline`), `Domain Core` (`PurchaseRequestAggregate`, `BudgetControlService`, `ApprovalStateMachine`) и `Infrastructure Layer` (`PostgresJdbcAdapter`, `OpenPdfPoiExporter`);
   - Взаимодействие с СУБД `PostgreSQL 15 (buysmart_db)` осуществляется через интерфейс `JDBC TCP :5432`.

3. **Диаграмма развёртывания (`fig_6_3_deployment.png`):**
   - Трёхуровневая топология: `Клиентское устройство <<device>>` (веб-браузер, `buysmart-web-ui.bundle`) → `Сервер приложений Docker Host <<device>> Ubuntu Linux 22.04 LTS` с тремя контейнерами в `Docker Engine 26.x`: `Nginx Reverse Proxy`, `BuySmart Spring Boot API` (`OpenJDK 21 JRE`, `buysmart-api.jar`, `buysmart-domain.jar`, `db/migration/*.sql`, `application-prod.yml`) и `PostgreSQL 15.6` (`buysmart_db`), подключённый к тому `/var/lib/docker/volumes/buysmart_pgdata`.

## Последствия

### Положительные:
1. Полная изоляция и 100 % автономная тестируемость доменного ядра (`Money`, `DepartmentBudget`, `PurchaseRequest`, `BudgetControlService`, `ApprovalStateMachine`) без запуска БД и веб-сервера;
2. Прямая готовность `BudgetControlService` к повторному использованию в других внутренних сервисах компании (`REQ-REUSE-001`);
3. Защищённость сети: PostgreSQL и порт 8080 скрыты во внутренней мостовой сети `buysmart-net`, внешний доступ открыт только через Nginx по `HTTPS / TLS 1.3`.

### Отрицательные и компромиссы:
1. Увеличение числа интерфейсов и классов-обёрток (`Money`, DTO) по сравнению с упрощённым CRUD-подходом.
