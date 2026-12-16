# Описание дизайна программного обеспечения (Software Design Description, SDD)

## Для корпоративного веб-приложения «BuySmart» (Система закупок и контроля бюджета отделов)

**Версия:** 1.2  
**Статус:** Согласовано  
**Автор:** Странчевская Е. И. (студентка гр. 450504)  
**Организация:** БГУИР, Факультет компьютерных систем и сетей, Кафедра ЭВМ  
**Дата изменения:** 14.12.2026  

---

## Оглавление

<!-- TOC -->
* [1. Введение](#1-введение)
* [2. Обзор архитектурного дизайна](#2-обзор-архитектурного-дизайна)
* [3. Системные требования и ранжирование приоритетов](#3-системные-требования-и-ранжирование-приоритетов)
* [4. Проектные архитектурные представления (Design Views)](#4-проектные-архитектурные-представления-design-views)
  * [4.1–4.6 Контекст, слои, ERD, взаимодействие, математика бюджета и Docker](#4146-контекст-слои-erd-взаимодействие-математика-бюджета-и-docker)
  * [4.7 Динамические поведенческие модели UML 2.5](#47-динамические-поведенческие-модели-uml-25)
  * [4.8 Статическое моделирование архитектуры на языке UML 2.5](#48-статическое-моделирование-архитектуры-на-языке-uml-25)
    * [4.8.1 Диаграмма классов (Class Diagram)](#481-диаграмма-классов-class-diagram)
    * [4.8.2 Диаграмма компонентов (Component Diagram)](#482-диаграмма-компонентов-component-diagram)
    * [4.8.3 Диаграмма развёртывания (Deployment Diagram)](#483-диаграмма-развёртывания-deployment-diagram)
* [5. Сводка архитектурных решений (ADR)](#5-сводка-архитектурных-решений-adr)
* [6. Матрица трассируемости требований](#6-матрица-трассируемости-требований)
<!-- TOC -->

---

## История изменений

| Версия | Дата | Причина изменений | Автор |
| :--- | :--- | :--- | :--- |
| 0.1 | 12.11.2026 | Первичный каркас SDD на основе SRS v0.1 | Странчевская Е. И. |
| 1.0 | 19.11.2026 | Системные требования 10–50, представления C4/ERD/Docker, ADR-0001..0004 | Странчевская Е. И. |
| 1.1 | 30.11.2026 | Раздел 4.7 «Динамические поведенческие модели UML 2.5» и ADR-0005 | Странчевская Е. И. |
| 1.2 | 14.12.2026 | Раздел 4.8 «Статическое моделирование архитектуры UML 2.5», ADR-0006 и реализация ядра Java 21 | Странчевская Е. И. |

---

## 1. Введение
Документ SDD v1.2 (IEEE 1016-2009) завершает архитектурное и объектно-ориентированное проектирование корпоративного веб-приложения **«BuySmart»** (Java 21 / Spring Boot 3, Spring Security, PostgreSQL 15+, OpenPDF + Apache POI, Docker Compose), дополняя динамические модели ЛР5 статическими диаграммами классов, компонентов и развёртывания и ссылками на реализованное доменное ядро.

## 2. Обзор архитектурного дизайна
Система построена как модульный слоистый монолит (`Presentation → Application → Domain Core → Infrastructure`) с изолированным сервисом `BudgetControlService`, конечным автоматом `ApprovalStateMachine`, точными расчётами `DECIMAL(14,2)` / `BigDecimal` и атомарными транзакциями PostgreSQL.

## 3. Системные требования и ранжирование приоритетов
Полный перечень `SYS-REQ-001`–`SYS-REQ-007` и `SYS-NFR-001`–`SYS-NFR-004` (шкала `10 Essential`–`50 Low`) сохраняется без изменений с версии 1.0 и трассируется к новым статическим моделям и Java-модулям.

## 4. Проектные архитектурные представления (Design Views)

### 4.1–4.6 Контекст, слои, ERD, взаимодействие, математика бюджета и Docker
- Контекстная схема C4: `images/fig_4_1_c4_context.png`
- Слоистая структура монолита: `images/fig_4_2_layered_architecture.png`
- Логическая ER-схема PostgreSQL 15 (8 таблиц, 3НФ): `images/fig_4_3_erd_schema.png`
- Транзакционное согласование: `images/fig_4_4_sequence_approval.png`
- Математическая модель: $S_{\text{заяв}} = \sum q_i \cdot p_i$, $B_{\text{дост}} = B_{\text{лим}} - \sum S_{\text{одобр}} - \sum S_{\text{резерв}}$, $K_{\text{осв}} = \frac{\sum S_{\text{одобр}} + \sum S_{\text{резерв}}}{B_{\text{лим}}} \cdot 100\,\%$.
- Топология Docker Compose: `images/fig_4_5_docker_deployment.png`

### 4.7 Динамические поведенческие модели UML 2.5
- Модель вариантов использования: `images/fig_5_1_usecase.png`
- Диаграмма активности (5 дорожек): `images/fig_5_2_activity.png`
- Диаграмма состояний `PurchaseRequest`: `images/fig_5_3_state.png`
- Диаграмма последовательности транзакции отправки заявки: `images/fig_5_4_sequence.png`

---

### 4.8 Статическое моделирование архитектуры на языке UML 2.5

#### 4.8.1 Диаграмма классов (Class Diagram)
Детализирует статическую структуру подсистемы закупок и контроля бюджета на Java 21 (абстрактный `BaseEntity`, агрегат `PurchaseRequest`, сущности `DepartmentBudget` и `ApprovalRecord`, объект-значение `Money`, перечисления `RequestStatus` и `UserRole`, доменные сервисы `BudgetControlService` и `ApprovalStateMachine`, контроллер, прикладной сервис и JDBC-репозитории).

![Диаграмма классов BuySmart](images/fig_6_1_class.png)

#### 4.8.2 Диаграмма компонентов (Component Diagram)
Фиксирует модульную структуру клиентского веб-интерфейса, серверной подсистемы `BuySmart Backend (Java 21 / Spring Boot 3)` и СУБД `PostgreSQL 15` с портами и предоставляемыми/требуемыми интерфейсами (`IRestProcurementApi`, `IProcurementAppService`, `IBudgetControl`, `IStateMachine`, `IPurchaseRepo`, `IBudgetRepo`, `IReportExporter`, `JDBC TCP :5432`).

![Диаграмма компонентов BuySmart](images/fig_6_2_component.png)

#### 4.8.3 Диаграмма развёртывания (Deployment Diagram)
Описывает физические узлы, среды исполнения и артефакты: рабочая станция пользователя (веб-браузер, `buysmart-web-ui.bundle`), сервер приложений Ubuntu Linux 22.04 LTS с Docker Engine 26.x (`Nginx Reverse Proxy`, `BuySmart Spring Boot API` на OpenJDK 21 JRE с `buysmart-api.jar`/`buysmart-domain.jar`/Flyway, `PostgreSQL 15.6` с `buysmart_db`) и том хранения `/var/lib/docker/volumes/buysmart_pgdata`.

![Диаграмма развёртывания BuySmart](images/fig_6_3_deployment.png)

---

## 5. Сводка архитектурных решений (ADR)

| Номер ADR | Заголовок решения | Статус |
| :--- | :--- | :---: |
| ADR-0001 | Модульный монолит и слоистая архитектура на Java 21 / Spring Boot 3 | Accepted |
| ADR-0002 | Двухфазное резервирование бюджета, DECIMAL(14,2) и `SELECT FOR UPDATE` | Accepted |
| ADR-0003 | Конечный автомат маршрута согласования `ApprovalStateMachine` | Accepted |
| ADR-0004 | Серверный движок отчётов OpenPDF + Apache POI | Accepted |
| ADR-0005 | Динамическое моделирование поведения на языке UML 2.5 | Accepted |
| [ADR-0006](adr/adr-0006-static-structure-modeling.md) | Статическое моделирование структуры системы на языке UML 2.5 | Accepted |

---

## 6. Матрица трассируемости требований

| Системное требование | Статические диаграммы UML 2.5 | Реализованные классы Java 21 и тесты |
| :--- | :--- | :--- |
| `SYS-REQ-001` (RBAC) | `fig_6_1_class` (`UserRole`), `fig_6_2_component` (`SpringSecurityFilter`) | `UserRole.java`, проверки ролей в `ApprovalStateMachine` |
| `SYS-REQ-002` (Заявки) | `fig_6_1_class` (`PurchaseRequest`, `BaseEntity`) | `BaseEntity.java`, `PurchaseRequest.java`, `BuySmartDomainTestSuite` |
| `SYS-REQ-003`, `SYS-NFR-001` | `fig_6_1_class` (`Money`, `DepartmentBudget`, `BudgetControlService`) | `Money.java`, `DepartmentBudget.java`, `BudgetControlService.java` (тесты 1–3) |
| `SYS-REQ-004` (Согласование) | `fig_6_1_class` (`ApprovalStateMachine`, `ApprovalRecord`, `RequestStatus`) | `ApprovalStateMachine.java`, `ApprovalRecord.java`, `RequestStatus.java` (тесты 3–6) |
| `SYS-REQ-006` (Отчёты) | `fig_6_2_component` (`IReportExporter`, `OpenPdfPoiExporter`) | Контракт и слой инфраструктуры (ADR-0004) |
| `SYS-NFR-004` (Docker) | `fig_6_3_deployment` (Nginx, OpenJDK 21, PostgreSQL 15, Volume) | `pom.xml`, конфигурация Docker Compose |
