# ---------------------------------------------------
# STAGE 1: Dependency & Build Cache
# ---------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

# 1. Cache dependencies: Copy pom.xml và tải dependencies trước
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 2. Copy source và đóng gói ứng dụng (bỏ qua test vì CI đã test)
COPY src ./src
RUN mvn clean package -DskipTests -B

# ---------------------------------------------------
# STAGE 2: Lightweight & Secure Runtime Image
# ---------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runner
WORKDIR /app

# Cài đặt tzdata để đồng bộ múi giờ Việt Nam
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Ho_Chi_Minh /etc/localtime && \
    echo "Asia/Ho_Chi_Minh" > /etc/timezone

# Tạo user không đặc quyền (Non-root user)
RUN addgroup -g 10001 -S appgroup && \
    adduser -u 10001 -S appuser -G appgroup

# Copy file jar từ builder sang runner
COPY --from=builder --chown=appuser:appgroup /build/target/*.jar app.jar

# Chuyển sang appuser
USER appuser:appgroup

EXPOSE 8080

# Cấu hình JVM tối ưu cho Container & cgroups
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:InitialRAMPercentage=50.0", \
    "-Duser.timezone=Asia/Ho_Chi_Minh", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
