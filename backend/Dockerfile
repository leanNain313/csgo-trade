FROM ubuntu:22.04
# 镜像内不安装 JDK。运行时挂载宿主机已有 JDK：/my_project/jdk/jdk-17.0.8
ENV TZ=Asia/Shanghai
RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates tzdata \
    && ln -snf /usr/share/zoneinfo/$TZ /etc/localtime \
    && echo $TZ > /etc/timezone \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
EXPOSE 8080
ENTRYPOINT ["/my_project/jdk/jdk-17.0.8/bin/java", "-jar", "/app/item-trading-2026.10.12.jar"]
