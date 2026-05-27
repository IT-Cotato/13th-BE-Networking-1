## **아키텍처 다이어그램**

```
[ 로컬 개발자 ] ── Code Push ──> [ GitHub Repository ]
                                         │
                                   GitHub Actions (CI/CD)
                                         │ (Gradle Build & Docker Push)
                                         ▼
                                  [ Docker Hub ]
                                         │
                                    SSH Trigger
                                         │ (Docker Pull & Compose up)
                                         ▼
[ 사용자 ] ──(HTTPS:443)──> [ 3.237.182.137.nip.io ] 
                                  │
                                  ▼
                           [ EC2 인스턴스 ]
                                  │
                           [ Nginx Web Server ] (Reverse Proxy)
                                  │
                                  ▼ (http://127.0.0.1:8080)
         ┌─────────────────────────────────────────────────────────┐
         │              [ Docker Compose Network ]                 │
         │                                                         │
         │   ┌─────────────────────────┐                           │
         │   │  Spring Boot Container  │                           │
         │   └────────────┬────────────┘                           │
         │                │ (3306 Port)                            │
         │                ▼                                        │
         │   ┌─────────────────────────┐                           │
         │   │     MySQL Container     │                           │
         │   └─────────────────────────┘                           │
         └─────────────────────────────────────────────────────────┘
```

## **배포 URL**

[https://3.237.182.137.nip.io/](https://3.237.182.137.nip.io/swagger-ui/index.html)

https://3.237.182.137.nip.io/swagger-ui/index.html

## **Swagger 접속 화면**

<img width="1597" height="906" alt="Image" src="https://github.com/user-attachments/assets/20734773-bf0d-44b0-9150-eb24ae6fea6d" />

## **GitHub Actions 성공 화면**

<img width="1871" height="881" alt="Image" src="https://github.com/user-attachments/assets/4bb9490c-ebba-4c2a-9b89-b0de103d182c" />

## **Dockerfile**

```docker
FROM amazoncorretto:17-alpine
WORKDIR /app

COPY build/libs/*.jar app.jar

ENTRYPOINT ["java", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
```

## docker-compose.yml

```yaml
version: '3.8'

services:
  app:
    image: leehaewon/networking1:latest
    container_name: backend-prod
    ports:
      - "8080:8080"
    env_file:
      - .env
    depends_on:
      - db
    restart: always
    networks:
      - cotato-network

  db:
    image: mysql:8.0
    container_name: mysql-prod
    ports:
      - "3306:3306"
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_DATABASE: ${MYSQL_DATABASE}
    volumes:
      - ./mysql_data:/var/lib/mysql
    restart: always
    networks:
      - cotato-network

networks:
  cotato-network:
    driver: bridge
```

## **Nginx 설정 내용 (cotato.conf)**

```
server {
    listen 80;
    server_name 3.237.182.137.nip.io;
    
    location / {
        proxy_pass http://127.0.0.1:8080; 
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```