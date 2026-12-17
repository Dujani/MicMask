FROM python:3.12-slim
ENV PYTHONUNBUFFERED=1 PIP_NO_CACHE_DIR=1
WORKDIR /srv
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY app ./app
RUN useradd --system --home /srv micmask && mkdir -p /srv/data/models /srv/data/tmp && chown -R micmask /srv
USER micmask
EXPOSE 8765
HEALTHCHECK --interval=30s --timeout=5s CMD python -c "import urllib.request;urllib.request.urlopen('http://127.0.0.1:8765/health')"
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8765"]
