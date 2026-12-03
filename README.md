# FeedBridge 운영 화면과 납품 우선순위

`priority`는 농가별 주문과 출고 현황, 상품별 재고를 바탕으로 납품 순서와 추천 출고량을 보여준다. React 운영 화면과 Oracle 조회 API를 제공하고, 화면에서 들어오는 AI 요청을 Python 프로젝트 `priority2`에 전달한다.

## 주요 기능

| 기능 | 화면에서 확인하는 내용 |
|---|---|
| 납품 우선순위 | 품목별 추천 순서, 농가별 납품 예정일과 예상 소진일 |
| 재고 배정 | 전체 재고, 출고 가능 재고, 주문별 미출고량과 추천 출고량 |
| AI 추천 이유 | 선택한 주문 품목의 판단 근거와 확인할 항목 |
| 납품 챗봇 | 우선 납품 농가, 농가별 추천 출고량, 품목별 출고 가능 재고 |

## 사용한 라이브러리와 선택 이유

| 라이브러리·도구 | 사용 이유 | 확인할 곳 |
|---|---|---|
| Spring Web MVC · `RestClient` | React가 호출하는 API를 제공한다. `RestClient`는 AI 설명·챗봇 요청을 Python 서버에 전달한다. | [DeliveryExplanationController.java](src/main/java/min/boot/priority/deliverypriority/DeliveryExplanationController.java) |
| Spring Data JPA · Hibernate | 엔티티와 저장소를 통해 Oracle의 주문·출고·재고를 조회하고 관리한다. | [build.gradle](build.gradle), 각 패키지의 엔티티와 Repository |
| Oracle JDBC (`ojdbc11`) | Java에서 Oracle에 접속하고 SQL을 실행할 수 있게 한다. | [build.gradle](build.gradle), [application.properties](src/main/resources/application.properties) |
| React · React DOM | 품목 선택, 추천 목록, AI 설명과 챗봇 응답을 브라우저에 표시하고 갱신한다. | [main.jsx](frontend/src/main.jsx), [DeliveryChat.jsx](frontend/src/DeliveryChat.jsx) |
| Vite | React 소스를 Spring Boot가 제공하는 정적 파일로 빌드한다. | [frontend/package.json](frontend/package.json) |

Tomcat은 HTTP 서버 실행, DevTools는 개발 편의, Spring Web MVC 테스트 라이브러리와 JUnit Platform은 테스트 실행에 사용한다. Lombok은 Gradle에 등록되어 있으며, 현재 주요 Java 소스에서는 Lombok 애너테이션을 사용한 곳이 확인되지 않았다.

## 개발 환경과 실행

Java 21, Spring Boot, Gradle, React, Vite, Oracle 26ai를 사용한다. Oracle을 먼저 실행하고 `PRIORITY` 스키마와 프로젝트 테이블을 준비한다. 기본 접속 설정은 다음과 같다.

| 설정 | 기본값 또는 용도 |
|---|---|
| `SERVER_PORT` | `8082` |
| `ORACLE_JDBC_URL` | `jdbc:oracle:thin:@//localhost:1521/FREEPDB1` |
| `ORACLE_DB_USERNAME` | `PRIORITY` |
| `ORACLE_DB_PASSWORD` | 개발용 Oracle 접속 비밀번호. 실행 환경에 설정한다. |
| `app.priority-ai.base-url` | Python 서버 주소. 기본값은 `http://127.0.0.1:8000`이다. |

Oracle 설정은 [application.properties](src/main/resources/application.properties)에서 확인할 수 있다. Windows 명령 프롬프트에서 프로젝트 루트로 이동한 뒤, `ORACLE_DB_PASSWORD`가 설정된 상태로 실행한다.

```cmd
cd /d C:\SpringBoot\priority
gradlew.bat bootRun
```

[납품 우선순위 화면](http://127.0.0.1:8082/priority/index.html#recommend)을 연다. AI 설명과 챗봇을 쓰려면 `priority2`와 로컬 Ollama도 실행한다. 기본 추천 목록은 Spring Boot와 Oracle만 실행해도 볼 수 있다.

React 소스를 바꿨다면 프로젝트 루트에서 아래 명령을 실행해 정적 파일을 다시 빌드한다. 처음 빌드할 때 `npm ci`가 잠금 파일을 기준으로 프런트엔드 패키지를 설치한다.

```cmd
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run build
```

서버를 다시 실행한 뒤 화면을 새로고침한다.

## 데이터 흐름

```text
기본 화면
React → Spring Boot 조회 API → Oracle
React ← DeliveryPriorityDto의 JSON 응답
React에서 가용 재고, 미출고량, 추천 순위와 배정량을 계산

추천 이유와 챗봇
React → Spring Boot → priority2
priority2 → Spring Boot 조회 API에서 데이터를 읽고 추천 계산
priority2 → Ollama에 판단 근거를 전달해 한국어 설명 생성
React ← 계산 근거와 AI 설명
```

`GET /api/delivery-priority`는 상품·농가·사료 보유량·소비 기록·주문·출고·LOT·재고 이동·주문 품목·출고 품목의 10개 목록을 반환한다. 주문과 출고의 품목 상세는 확정 상태의 헤더를 대상으로 읽는다. Spring Boot는 화면의 기준일을 Python에 전달한다.

| 화면에서 사용하는 API | 역할 |
|---|---|
| `GET /api/delivery-priority` | 추천 계산에 필요한 목록 조회 |
| `GET /api/delivery-priority/{productId}/items/{orderItemId}/explanation` | 기준일과 두 ID를 넘겨 해당 추천 행의 설명 조회 |
| `POST /api/delivery-priority/chat` | 기준일과 사용자 질문을 Python에 전달 |

## 주요 코드

| 파일 | 역할 |
|---|---|
| [main.jsx](frontend/src/main.jsx) | 화면 전환, 추천 목록 표시, AI 추천 이유 버튼 |
| [data.js](frontend/src/data.js) | 추천 데이터 조회, 재고·미출고량 집계, 추천 정렬과 배정 |
| [DeliveryChat.jsx](frontend/src/DeliveryChat.jsx) | 질문과 응답 표시, 품목을 되물었을 때 농가 ID 보관 |
| [DeliveryPriorityController.java](src/main/java/min/boot/priority/deliverypriority/DeliveryPriorityController.java) | 조회 API 진입점 |
| [DeliveryPriorityService.java](src/main/java/min/boot/priority/deliverypriority/DeliveryPriorityService.java) | 기존 조회 서비스의 결과와 확정 주문·출고 상세를 모음 |
| [DeliveryPriorityDto.java](src/main/java/min/boot/priority/deliverypriority/DeliveryPriorityDto.java) | 추천에 필요한 목록을 하나의 JSON 응답으로 전달 |
| [DeliveryExplanationController.java](src/main/java/min/boot/priority/deliverypriority/DeliveryExplanationController.java) | 설명·챗봇 요청을 Python에 전달 |

## 화면 사용 예시

볏짚 가용 재고가 700kg이고 A농가에 600kg을 먼저 배정하면 100kg이 남는다. B농가의 **미출고량이 400kg**이어도 **추천 출고량은 100kg**이다. 추천 계산 결과는 화면에 표시하며, 실제 주문 확정과 재고 차감은 별도의 업무에서 진행한다.

농가 행을 펼쳐 **AI 추천 이유 보기**를 누르면 판단 근거와 확인할 항목이 표시된다. **납품 챗봇**에는 “볏짚을 어느 농가에 먼저 납품해야 해?”처럼 품목명을 포함해 질문한다.

## 연결 상태 확인

- **기본 화면이 열리지 않을 때** — Spring Boot 실행 로그, 실제 포트, Oracle 접속 설정을 확인한다.
- **기본 추천은 보이는데 AI 기능을 호출할 수 없을 때** — [Python 상태 확인](http://127.0.0.1:8000/health)과 Ollama 실행 상태를 확인한다.
- **추천 데이터가 바뀌었다는 안내가 나올 때** — 화면 데이터를 새로고침한 뒤 설명을 다시 요청한다.
