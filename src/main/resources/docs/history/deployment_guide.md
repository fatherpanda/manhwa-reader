# NAS 컨테이너 배포 가이드

현재 NAS에서 컨테이너로 운영 중인 환경에서 가장 효율적이고 안정적인 배포 방법은 **Docker 멀티 스테이지 빌드(Multi-stage Build)**를 사용하여 빌드 과정을 자동화하거나, 로컬에서 이미지를 빌드하여 **레지스트리(Docker Hub 등)**를 통해 배포하는 것입니다.

## 추천 배포 방식 (멀티 스테이지 빌드)

NAS의 성능이 충분하다면(Intel/AMD CPU 기반), 소스 코드만 업로드하고 NAS에서 바로 이미지를 생성하는 방식이 가장 간단합니다.

### 1. 개선된 [Dockerfile](file:///Users/fnthero/work/manhwa2/Dockerfile) (멀티 스테이지)

기존의 단순한 Dockerfile을 아래와 같이 수정하여 프론트엔드 빌드부터 백엔드 패키징까지 한 번에 처리하도록 제안합니다.

```dockerfile
# 1단계: 프론트엔드 빌드 (Node.js)
FROM node:20-slim AS frontend-build
WORKDIR /app/manhwa
COPY manhwa/package*.json ./
RUN npm install
COPY manhwa/ ./
RUN npm run build

# 2단계: 백엔드 빌드 (Maven)
FROM maven:3.9.6-eclipse-temurin-17 AS backend-build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# 프론트엔드 빌드 결과물을 정적 리소스 폴더로 복사
COPY --from=frontend-build /app/src/main/resources/static ./src/main/resources/static
RUN mvn clean package -DskipTests

# 3단계: 최종 실행 이미지 (JRE)
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=backend-build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 2. [compose.yaml](file:///Users/fnthero/work/manhwa2/compose.yaml) 최적화

NAS의 경로에 맞춰 볼륨 마운트를 설정합니다.

```yaml
services:
  app:
    build: .
    container_name: manhwa-app
    restart: always
    ports:
      - "1212:8080"
    volumes:
      - ./temp:/app/temp
      - ./conf:/app/conf
      - ./data:/app/data  # 만화 파일이 저장된 실제 경로 마운트 필요
```

---

## 성능 중심 배포 방식 (추천: 로컬 빌드 후 푸시)

NAS CPU가 사양이 낮아 빌드가 오래 걸린다면, 로컬(Mac)에서 이미지를 완성하여 업로드하는 방식이 가장 빠릅니다.

> [!IMPORTANT]
> **DS220+ 배포 시 주의사항**
> Mac(M1/M2/M3) 사양에서 빌드할 경우 아키텍처가 달라 NAS에서 실행되지 않을 수 있습니다. 반드시 `--platform linux/amd64` 옵션을 붙여주세요.

1. **로그인**: `docker login` (최초 1회 필요)
2. **로컬 빌드 (플랫폼 지정)**: `docker build --platform linux/amd64 -t [Docker_ID]/manhwa:latest .`
3. **레지스트리 푸시**: `docker push [Docker_ID]/manhwa:latest`
4. **NAS에서 갱신 (중요)**: 
    - **자동 표시 안 됨**: Synology Container Manager는 `latest` 태그의 내부 내용(Digest) 변화를 실시간으로 감시하지 않습니다. 
    - **수동 업데이트**: '이미지' 탭에서 해당 이미지를 선택하고 **'작업' -> '가져오기' -> 'Docker Hub에서 가져오기'**를 눌러 최신본을 다시 받거나,
    - **프로젝트 업데이트**: '프로젝트' 탭에서 프로젝트를 선택하고 **'작업' -> '업데이트'**를 클릭하면 최신 이미지를 확인하고 컨테이너를 재생성합니다.

## 배포 프로세스 요약

1. 소스 코드 수정 완료.
2. `git commit & push`.
3. NAS에서 `docker-compose pull` 또는 `docker-compose up --build -d` 실행.

> [!TIP]
> **Synology NAS 사용자라면?**
> 'Container Manager' 패키지를 사용하여 `compose.yaml` 파일을 프로젝트(Project) 탭에 등록하면 GUI 환경에서도 쉽게 관리할 수 있습니다.
