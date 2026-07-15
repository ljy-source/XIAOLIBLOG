# ---- 构建阶段 ----
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- 运行阶段 ----
FROM eclipse-temurin:21-jre
WORKDIR /app
# 运行端口 8080（业务），8081（actuator 探活，仅容器内网）
EXPOSE 8080 8081

# 上传文件持久卷挂载点（容器化时挂到该路径）
VOLUME ["/data/blog/uploads"]

COPY --from=build /app/target/blog-server.jar app.jar

# 创建非 root 用户：避免容器内进程以 root 身份运行，降低 RCE 后的攻击面
# 同时安装 wget 供 HEALTHCHECK 探活使用（eclipse-temurin 基础镜像不含 wget/curl）
RUN apt-get update && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r app && useradd -r -g app -d /app -s /sbin/nologin app \
    && mkdir -p /data/blog/uploads /data/blog/logs \
    && chown -R app:app /app /data/blog

# 时区与 UTF-8；JVM 内存默认 256m-512m（适配 2G 云服务器），可通过 JAVA_OPTS 环境变量覆盖
ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    JAVA_OPTS="-Xms256m -Xmx512m"

USER app

# 健康检查：探活端口 8081 的 /actuator/health
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8081/actuator/health || exit 1

ENTRYPOINT ["sh","-c","java $JAVA_OPTS -Duser.timezone=Asia/Shanghai -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod}"]
