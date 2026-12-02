#!/bin/bash

# Repository name
REPO="fatherpanda/manhwa-reader"

# 1. Get the last version from local docker images (excluding 'latest')
LAST_VERSION=$(docker images --format "{{.Tag}}" $REPO | grep -v "latest" | sort -V | tail -n 1)

if [ -z "$LAST_VERSION" ]; then
    LAST_VERSION="v0.0.0"
fi

echo "------------------------------------------"
echo "Current last version: $LAST_VERSION"
echo "------------------------------------------"

# 2. Get user input for the new version
read -p "Enter the new version to build (default: $LAST_VERSION): " NEW_VERSION

# Use last version if input is empty
if [ -z "$NEW_VERSION" ]; then
    NEW_VERSION=$LAST_VERSION
fi

echo ""
echo "Building and Pushing version: $NEW_VERSION"
echo "------------------------------------------"

# 3. Docker Build & Push (Multi-platform)
BUILD_DATE=$(date -u +'%Y-%m-%dT%H:%M:%SZ')
echo ">>> Build Date: $BUILD_DATE"

echo ">>> Ensuring buildx builder (manhwa-builder) exists"
docker buildx inspect manhwa-builder > /dev/null 2>&1
if [ $? -ne 0 ]; then
    echo ">>> Creating new buildx builder: manhwa-builder"
    docker buildx create --name manhwa-builder --driver docker-container --use
    docker buildx inspect --bootstrap
else
    docker buildx use manhwa-builder
fi

echo ">>> Building and Pushing Multi-platform images (amd64, arm64)"
echo ">>> Targets: $REPO:$NEW_VERSION and $REPO:latest"

# Create/use buildx builder if necessary (optional but recommended for multi-platform)
# docker buildx create --use --name mybuilder || true

docker buildx build \
  --platform linux/amd64,linux/arm64 \
  --build-arg BUILD_DATE=$BUILD_DATE \
  -t $REPO:$NEW_VERSION \
  -t $REPO:latest \
  --push .

if [ $? -ne 0 ]; then
    echo "Error: Docker buildx build & push failed"
    exit 1
fi

echo "------------------------------------------"
echo "Deployment of $NEW_VERSION completed successfully!"
echo "------------------------------------------"
echo ""
echo "!!! Synology NAS User Guide !!!"
echo "Synology 는 Docker Hub 의 최신 이미지를 자동으로 가져오지 않습니다."
echo "아래 절차를 통해 NAS 에 적용하세요:"
echo ""
echo "1. Container Manager > 이미지 > 'manhwa-reader:latest' 선택 > '다운로드' 실행"
echo "2. Container Manager > 컨테이너 > 해당 컨테이너 선택 > '작업' > '재설정(Reset)' 클릭"
echo "   (주의: 컨테이너가 중지되고 최신 이미지로 재생성됩니다.)"
echo ""
echo "또는 '프로젝트' 사용 시:"
echo "- 프로젝트 > 해당 프로젝트 선택 > '작업' > '빌드' 또는 '클린업 후 빌드' 클릭"
echo "------------------------------------------"
