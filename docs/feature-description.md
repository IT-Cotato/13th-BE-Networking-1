# 배포 과제 정리

## 전체 구조

```mermaid
flowchart TD
    user[사용자] --> domain[13.125.131.116.nip.io]
    domain --> nginx[EC2 Nginx]
    nginx --> app[Spring Boot 컨테이너]
    app --> mysql[MySQL 컨테이너]
    actions[GitHub Actions] --> ec2[EC2 서버]
    ec2 --> app
```

이번 과제에서는 Spring Boot 애플리케이션과 MySQL을 각각 Docker 컨테이너로 실행하도록 구성했다. 외부 요청은 Nginx가 먼저 받고, Nginx가 내부의 Spring Boot 컨테이너로 요청을 전달한다.

## 배포 주소

- 애플리케이션: `https://13.125.131.116.nip.io`
- Swagger: `https://13.125.131.116.nip.io/swagger-ui/index.html`

## Dockerfile

```dockerfile
FROM eclipse-temurin:17-jdk AS builder

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x ./gradlew && ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar -x test --no-daemon

FROM eclipse-temurin:17-jre

WORKDIR /app

ENV SPRING_PROFILES_ACTIVE=prod

COPY --from=builder /workspace/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

Dockerfile은 Spring Boot 애플리케이션 이미지를 만들기 위한 파일이다. 첫 번째 단계에서는 JDK가 포함된 이미지에서 Gradle로 jar 파일을 빌드하고, 두 번째 단계에서는 실행에 필요한 JRE 이미지에 빌드된 jar만 복사해서 실행한다. 이렇게 나누면 최종 이미지에 빌드 도구를 남기지 않아도 된다.

## Docker Compose

`docker-compose.yml`에서는 애플리케이션 컨테이너와 MySQL 컨테이너를 함께 실행하도록 구성했다.

- `app`: Spring Boot 애플리케이션을 Dockerfile 기반으로 빌드하고 실행한다.
- `mysql`: MySQL 8.4 컨테이너를 실행한다.
- `mysql-data`: MySQL 데이터를 저장하는 Docker volume이다. 컨테이너를 재시작해도 DB 데이터가 유지된다.
- DB 이름, 계정, 비밀번호 같은 값은 `.env` 또는 GitHub Secrets를 통해 주입한다.

MySQL 포트는 기본적으로 로컬과 서버 모두 `3306`을 사용하도록 설정했다.

## 환경변수 관리

DB 접속 정보는 `application-prod.yml`에 직접 작성하지 않고 환경변수로 받도록 했다.

```yaml
spring:
  datasource:
    url: jdbc:mysql://${DB_HOST}:${DB_PORT}/${DB_NAME}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Seoul&characterEncoding=UTF-8
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
```

실제 비밀번호가 들어가는 `.env` 파일은 Git에 올리지 않는다. 대신 `.env.example`에는 어떤 환경변수가 필요한지만 예시로 남겼다.

## Nginx 설정

```nginx
server {
    server_name 13.125.131.116.nip.io;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    listen 443 ssl; # managed by Certbot
    ssl_certificate /etc/letsencrypt/live/13.125.131.116.nip.io/fullchain.pem; # managed by Certbot
    ssl_certificate_key /etc/letsencrypt/live/13.125.131.116.nip.io/privkey.pem; # managed by Certbot
    include /etc/letsencrypt/options-ssl-nginx.conf; # managed by Certbot
    ssl_dhparam /etc/letsencrypt/ssl-dhparams.pem; # managed by Certbot
}

server {
    if ($host = 13.125.131.116.nip.io) {
        return 301 https://$host$request_uri;
    } # managed by Certbot

    listen 80;
    server_name 13.125.131.116.nip.io;
    return 404; # managed by Certbot
}
```

Spring Boot 컨테이너는 EC2 내부에서 `8080` 포트로 실행되고, 외부 요청은 Nginx가 받아서 내부 애플리케이션으로 전달한다. HTTPS 요청은 `443` 포트에서 받고, HTTP `80` 포트로 들어온 요청은 HTTPS로 리다이렉트한다.

HTTPS 인증서는 Certbot으로 발급했다.

```bash
sudo certbot --nginx -d 13.125.131.116.nip.io
```

Nginx 뒤에서 실행되는 Spring Boot가 원래 요청의 프로토콜을 알 수 있도록 prod 설정에 다음 값도 추가했다. 이 설정이 없으면 Swagger의 generated server url이 `http://...`로 표시될 수 있다.

```yaml
server:
  forward-headers-strategy: framework
```

## GitHub Actions

`develop` 브랜치에 push되면 GitHub Actions가 EC2에 배포하도록 워크플로우를 작성했다. 배포는 EC2에 등록한 self-hosted runner에서 실행한다.

처음에는 GitHub-hosted runner에서 EC2로 SSH 접속해 파일을 복사하는 방식도 고려했지만, 이 방식은 GitHub Actions runner가 EC2의 SSH 포트에 접근해야 한다. 보안 그룹을 넓게 열어야 할 수 있어서, EC2가 GitHub와 outbound로 연결해 작업을 받아오는 self-hosted runner 방식으로 구성했다.

필요한 GitHub Secrets는 다음과 같다.

- `DB_NAME`
- `DB_USERNAME`
- `DB_PASSWORD`
- `MYSQL_ROOT_PASSWORD`

배포 흐름은 다음과 같다.

```text
develop 브랜치 push
  -> GitHub Actions 실행
  -> EC2 self-hosted runner가 작업 수신
  -> runner workspace의 파일을 /home/ubuntu/networking2로 동기화
  -> GitHub Secrets 값으로 .env 생성
  -> docker compose up -d --build 실행
```

## 실행 확인

### Swagger

![HTTPS Swagger](./screenshots/swagger-https.png)

위 이미지는 Swagger 화면 확인용이다. Playwright 캡처는 브라우저 주소창이 포함되지 않아서, HTTPS 접속 여부는 아래 `curl` 결과로 함께 확인했다.

확인에 사용한 명령어는 다음과 같다.

```bash
docker compose ps
curl -I http://13.125.131.116.nip.io/swagger-ui.html
curl -L https://13.125.131.116.nip.io/swagger-ui.html
```

HTTP로 접근하면 HTTPS 주소로 리다이렉트된다.

```text
HTTP/1.1 301 Moved Permanently
Location: https://13.125.131.116.nip.io/swagger-ui.html
```

HTTPS Swagger 요청은 최종적으로 `200 OK`를 응답한다.

```text
HTTP/1.1 302
Location: /swagger-ui/index.html

HTTP/1.1 200
Content-Type: text/html
```

`/v3/api-docs`의 servers 값도 HTTPS로 생성되는 것을 확인했다.

```text
[{"url"=>"https://13.125.131.116.nip.io", "description"=>"Generated server url"}]
```

확인한 내용은 다음과 같다.

- Docker 이미지가 정상적으로 빌드된다.
- Spring Boot와 MySQL이 EC2에서 컨테이너로 실행된다.
- MySQL은 Docker volume을 사용해서 데이터를 유지한다.
- DB 접속 정보와 비밀번호는 환경변수로 주입된다.
- Swagger가 HTTPS 주소로 접속된다.
- HTTP 요청은 HTTPS로 리다이렉트된다.
- EC2 보안 그룹에서 외부 `8080` 포트 접근은 막아두었다.
- EC2 재부팅 후에도 컨테이너가 자동으로 다시 실행된다.

## 트러블슈팅

### Docker 빌드 중 Java 경로 문제

처음 Docker 빌드가 실패한 이유는 `gradle.properties`에 로컬 Mac의 Java 경로가 들어가 있었기 때문이다.

`gradle.properties`는 Gradle 빌드 설정을 적어두는 파일이다. 여기에 `org.gradle.java.home` 같은 값을 설정하면 Gradle은 해당 경로의 Java를 사용해서 빌드하려고 한다.

문제는 기존 설정에 들어 있던 Java 경로가 Mac 전용 경로였다는 점이다.

```text
/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
```

로컬 Mac에서는 이 경로가 존재할 수 있지만, Docker 빌드 컨테이너 안에는 Homebrew도 없고 위 경로도 없다. 그래서 컨테이너 안에서 Gradle이 Java를 찾지 못해 빌드가 실패했다.

해결은 Docker 빌드가 로컬 Mac의 Java 경로에 의존하지 않도록 하는 방식으로 진행했다. Dockerfile에서 JDK가 포함된 이미지를 사용하고, 불필요한 `gradle.properties`는 제거했다. 이렇게 하면 로컬 환경과 상관없이 Docker 컨테이너 안의 Java로 빌드된다.

### MySQL 3306 포트 충돌

로컬 Docker 테스트 중 MySQL이 `3306` 포트에 바인딩하지 못하는 문제가 있었다. 이미 다른 프로세스가 `3306` 포트를 사용하고 있었기 때문이다.

충돌하던 프로세스를 정리한 뒤, compose 설정은 MySQL이 host `3306`에서 container `3306`으로 연결되도록 유지했다.

```yaml
ports:
  - "${DB_HOST_PORT:-3306}:3306"
```

### EC2 메모리 부족

EC2에서 Docker 이미지를 빌드하는 동안 SSH 접속과 컨테이너 실행이 불안정해지는 문제가 있었다. 인스턴스 메모리가 작고 swap이 없어서 빌드 과정에서 여유 메모리가 부족했던 것이 원인이었다.

해결을 위해 EC2에 2GB swap을 추가했고, MySQL 메모리 사용량도 줄였다.

```yaml
command:
  - --performance-schema=OFF
  - --innodb-buffer-pool-size=64M
  - --max-connections=50
```

### Spring Boot와 MySQL 시작 순서

처음에는 Spring Boot 애플리케이션이 MySQL 준비가 끝나기 전에 먼저 실행되면서 DB 연결에 실패할 수 있었다.

이를 해결하기 위해 MySQL healthcheck를 추가하고, 애플리케이션 컨테이너는 MySQL이 healthy 상태가 된 뒤 실행되도록 설정했다.
