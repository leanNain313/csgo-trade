FROM ubuntu:22.04
# 不装 Python / Chromium：chroot 由基础镜像提供；运行时进入宿主机环境执行 uvicorn。
WORKDIR /srv
COPY app.py kline_service.py verify_gate.py entrypoint.sh ./
RUN chmod +x entrypoint.sh
CMD ["/bin/bash", "/srv/entrypoint.sh"]
