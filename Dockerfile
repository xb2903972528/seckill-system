# 构建阶段用 Maven 镜像，运行阶段用小体积 JRE
FROM eclipse-temurin:17-jre

WORKDIR /app

# 构建产物由 mvn clean package 生成
COPY target/seckill-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

# 时区设为东八区，否则日志时间会差 8 小时
ENV TZ=Asia/Shanghai

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
