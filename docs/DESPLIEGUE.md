# Despliegue de Yalliq en un servidor

## Resumen

Desplegar es instalar Yalliq en un servidor conectado a internet, para que docentes y estudiantes lo usen sin depender de nuestras computadoras. Hoy el proyecto se ejecuta en local para la demo. Los pasos generales son:

1. Conseguir un servidor (un VPS con Linux).
2. Instalar los requisitos: Java, Python, Node y Nginx.
3. Configurar las variables de entorno (conexión a la base, claves y carpetas).
4. Levantar los servicios: los tres backends, el servicio de voz y los portales.
5. Poner Nginx con HTTPS delante de todo y generar el APK apuntando al servidor.

Esta guía explica cómo poner Yalliq en un servidor Linux (Ubuntu 24.04 o similar). Hay dos caminos:

- **Opción A, instalación directa:** cada servicio corre con `systemd` y Nginx va delante.
- **Opción B, Docker en un VPS:** cada servicio corre en un contenedor con Docker Compose.

La arquitectura completa está en [diagramas/arquitectura.md](diagramas/arquitectura.md) y las tablas en [diagramas/mer.md](diagramas/mer.md).

## Contenido

1. [Qué se despliega](#qué-se-despliega)
2. [Requisitos](#requisitos)
3. [Variables de entorno](#variables-de-entorno)
4. [Opción A: instalación directa](#opción-a-instalación-directa)
5. [Nginx delante de todo](#nginx-delante-de-todo)
6. [Generar el APK apuntando al servidor](#generar-el-apk-apuntando-al-servidor)
7. [Opción B: Docker en un VPS](#opción-b-docker-en-un-vps)
8. [Consideraciones](#consideraciones)
9. [Lista de verificación](#lista-de-verificación)

## Qué se despliega

| Servicio | Carpeta | Puerto interno | ¿Se expone a internet? |
|---|---|---|---|
| Backend Admin (Django) | `backend/admin` | 8000 | Sí, por Nginx |
| Backend Docente (Spring Boot) | `backend/usuario/docente` | 8081 | Sí, por Nginx |
| Backend Estudiante (Spring Boot) | `backend/usuario/estudiante` | 8082 | Sí, por Nginx |
| Servicio de voz (FastAPI) | `backend/ia/voz` | 8090 | **No**, solo lo llama el backend estudiante |
| Portal de administración | `web-portal/admin` | archivos estáticos | Sí, por Nginx |
| Portal docente | `web-portal/docente` | archivos estáticos | Sí, por Nginx |
| Base de datos | Neon (PostgreSQL administrado) | 5432 | Ya está en la nube, no se instala |

Los puertos 8000, 8081, 8082 y 8090 escuchan solo en `127.0.0.1`. Hacia afuera solo se abren el 80 y el 443 (Nginx).

Se usa **un subdominio por backend**, porque el backend docente y el backend estudiante tienen rutas que empiezan igual (`/api/estudiante/...`) y no pueden compartir un mismo dominio. En esta guía se usan estos nombres de ejemplo; cámbialos por los tuyos:

| Subdominio | Qué sirve |
|---|---|
| `admin.tudominio.pe` | Portal de administración y API de Django (`/api/`, `/admin/`, `/media/`) |
| `docente.tudominio.pe` | Portal docente y API del backend docente (`/api/`, `/swagger-ui.html`) |
| `estudiante.tudominio.pe` | API del backend estudiante (la usa la app) |

## Requisitos

### Servidor

| Recurso | Mínimo | Recomendado |
|---|---|---|
| CPU | 2 vCPU | 4 vCPU (Whisper transcribe más rápido) |
| RAM | 4 GB | 8 GB (ver [Memoria para Whisper](#memoria-para-whisper)) |
| Disco | 20 GB | 40 GB o más, según cuántos audios se guarden |
| Sistema | Ubuntu 22.04 o 24.04 LTS | |

### Software

| Herramienta | Versión | Para qué |
|---|---|---|
| Java (JDK) | 21 | Compilar y correr los dos backends Spring Boot (traen `mvnw`, no hace falta instalar Maven) |
| Python | 3.12 o 3.13 | Backend Admin (Django 6.1 pide 3.12 o más) y servicio de voz |
| Node.js | 22 LTS o más | Solo para construir los portales (Vite 8). En el servidor no queda corriendo |
| PostgreSQL | 16 o más (Neon) | La base ya está en Neon. En el servidor solo hace falta el cliente `psql` para revisar |
| Nginx | 1.24 o más | Servidor web delante de todo |
| Certbot | | Certificados HTTPS gratuitos (Let's Encrypt) |
| ffmpeg | | Lo usa faster-whisper para leer el audio |
| Git | | Clonar el repositorio |

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk python3 python3-venv python3-pip nginx certbot python3-certbot-nginx ffmpeg git postgresql-client
# Node 22 desde NodeSource (o con nvm)
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt install -y nodejs
```

Si prefieres usar tu propio PostgreSQL en lugar de Neon, instala `postgresql-16`, crea la base `plataforma_educativa` y apunta las variables `DB_*` y `SPRING_DATASOURCE_*` a ella. Las migraciones crean todas las tablas al arrancar cada backend.

### Usuario y carpetas

```bash
sudo useradd --system --create-home --home-dir /opt/yalliq --shell /usr/sbin/nologin yalliq
sudo -u yalliq git clone https://github.com/estefany2311/PROYECTO-INTEGRADOR.git /opt/yalliq/app
# Datos que no van en el repositorio
sudo mkdir -p /srv/yalliq/{audios,respuestas,libros,media,whisper}
sudo chown -R yalliq:yalliq /srv/yalliq
sudo mkdir -p /etc/yalliq && sudo chmod 750 /etc/yalliq
```

## Variables de entorno

Los valores reales (contraseñas, claves, cadenas de conexión) **nunca se suben al repositorio**. En el servidor van en archivos `/etc/yalliq/*.env` con permiso `600` y dueño `root`, que `systemd` o Docker leen al arrancar.

### Backend Admin (Django): `/etc/yalliq/admin.env`

| Variable | Para qué |
|---|---|
| `SECRET_KEY` | Clave secreta de Django (firma sesiones y JWT) |
| `DB_NAME` | Nombre de la base |
| `DB_USER` | Usuario de la base |
| `DB_PASSWORD` | Contraseña de la base |
| `DB_HOST` | Host de Neon (sin `-pooler` o con él, según el plan) |
| `DB_PORT` | Puerto de la base |
| `DB_SSLMODE` | Modo SSL (`require` para Neon) |

### Backend Docente (Spring Boot): `/etc/yalliq/docente.env`

| Variable | Para qué |
|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC de la base (`jdbc:postgresql://HOST/BASE?sslmode=require`) |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base |
| `SPRING_PROFILES_ACTIVE` | Perfil activo; en el servidor usa `prod` para no cargar el perfil `local` |
| `PORT` | Puerto (8081) |
| `APP_CORS_ORIGENES` | Orígenes permitidos, separados por coma (el dominio del portal docente) |
| `APP_OPENAPI_SERVIDOR` | URL pública que muestra Swagger |
| `APP_EVIDENCIAS_DIRECTORIO` | Carpeta de las grabaciones. **Debe ser la misma** que `ESTUDIANTE_AUDIOS_CARPETA` |
| `APP_RESPUESTAS_DIRECTORIO` | Carpeta de los audios con que el alumno responde preguntas |
| `APP_BIBLIOTECA_DIRECTORIO` | Carpeta donde se guardan los PDF de libros descargados |

### Backend Estudiante (Spring Boot): `/etc/yalliq/estudiante.env`

| Variable | Para qué |
|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC de la base |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base |
| `SPRING_PROFILES_ACTIVE` | Perfil activo (`prod`) |
| `SERVER_PORT` | Puerto (8082) |
| `ESTUDIANTE_AUDIOS_CARPETA` | Carpeta de las grabaciones (la misma que `APP_EVIDENCIAS_DIRECTORIO`) |
| `ESTUDIANTE_IA_VOZ_URL` | URL del servicio de voz (`http://127.0.0.1:8090`) |
| `ESTUDIANTE_IA_VOZ_ESPERASEGUNDOS` | Cuánto espera la transcripción (por defecto 600) |

Spring Boot convierte cada propiedad de `application.properties` en variable de entorno: mayúsculas, puntos y guiones cambiados por `_` (por ejemplo `estudiante.audios.carpeta` pasa a `ESTUDIANTE_AUDIOS_CARPETA`).

### Servicio de voz: `/etc/yalliq/voz.env`

| Variable | Para qué |
|---|---|
| `WHISPER_MODELO` | Modelo de Whisper (`base`, `small`, `medium`). Por defecto `small` |
| `WHISPER_DISPOSITIVO` | `cpu` o `cuda` (si el servidor tiene GPU NVIDIA) |
| `WHISPER_TIPO` | Precisión del cálculo (`int8` en CPU, `float16` en GPU) |
| `HF_HOME` | Carpeta donde se descarga el modelo (por ejemplo `/srv/yalliq/whisper`) |

### Portales web (solo al construir)

| Variable | Portal | Para qué |
|---|---|---|
| `VITE_API_URL` | Admin | URL de la API de Django, con `/api` al final |
| `VITE_API_URL` | Docente | URL del backend docente, sin `/api` |

Vite copia estas variables dentro de los archivos JavaScript al construir. Por eso **no deben llevar secretos**, y si cambian hay que volver a construir.

### App móvil (solo al compilar)

| Clave en `app-movil/local.properties` | Para qué |
|---|---|
| `api.base.url` | URL del backend estudiante, con `/` al final |
| `api.docente.url` | URL del backend docente, con `/` al final |

## Opción A: instalación directa

Todos los comandos se corren desde `/opt/yalliq/app` con el usuario `yalliq`, salvo los que llevan `sudo`.

### 1. Backend Admin (Django)

```bash
cd /opt/yalliq/app/backend/admin
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt gunicorn
# Migraciones (crean o actualizan las tablas del módulo admin)
set -a; . /etc/yalliq/admin.env; set +a
.venv/bin/python manage.py migrate
.venv/bin/python manage.py collectstatic --noinput   # requiere STATIC_ROOT, ver Consideraciones
.venv/bin/python manage.py createsuperuser           # solo la primera vez
```

Servicio `/etc/systemd/system/yalliq-admin.service`:

```ini
[Unit]
Description=Yalliq - Backend Admin (Django)
After=network-online.target

[Service]
User=yalliq
WorkingDirectory=/opt/yalliq/app/backend/admin
EnvironmentFile=/etc/yalliq/admin.env
ExecStart=/opt/yalliq/app/backend/admin/.venv/bin/gunicorn config.wsgi:application --bind 127.0.0.1:8000 --workers 3 --timeout 120
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

En producción Django no se levanta con `manage.py runserver`, sino con Gunicorn, como en el servicio de arriba.

### 2. Backends Spring Boot (Docente y Estudiante)

Los dos se compilan igual. **Usa `-DskipTests`**: las pruebas de contexto se conectan a la base real y aplicarían migraciones al correrlas.

```bash
cd /opt/yalliq/app/backend/usuario/docente
./mvnw -B -DskipTests package
cp target/*.jar /opt/yalliq/docente.jar

cd /opt/yalliq/app/backend/usuario/estudiante
./mvnw -B -DskipTests package
cp target/*.jar /opt/yalliq/estudiante.jar
```

Al arrancar, cada backend aplica **solo sus migraciones Flyway** (historial en `flyway_historial_docente` y `flyway_historial_estudiante`). Arranca primero el backend docente: el estudiante usa tablas que crea el docente (`estudiante`, `nivel`, `evidencia`, `asignacion`).

Servicio `/etc/systemd/system/yalliq-docente.service`:

```ini
[Unit]
Description=Yalliq - Backend Docente (Spring Boot)
After=network-online.target

[Service]
User=yalliq
WorkingDirectory=/opt/yalliq
EnvironmentFile=/etc/yalliq/docente.env
ExecStart=/usr/bin/java -Xms256m -Xmx768m -Dserver.address=127.0.0.1 -jar /opt/yalliq/docente.jar
Restart=on-failure
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

Servicio `/etc/systemd/system/yalliq-estudiante.service`:

```ini
[Unit]
Description=Yalliq - Backend Estudiante (Spring Boot)
After=network-online.target yalliq-docente.service yalliq-voz.service

[Service]
User=yalliq
WorkingDirectory=/opt/yalliq
EnvironmentFile=/etc/yalliq/estudiante.env
ExecStart=/usr/bin/java -Xms256m -Xmx768m -Dserver.address=127.0.0.1 -jar /opt/yalliq/estudiante.jar
Restart=on-failure
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

### 3. Servicio de voz (FastAPI + faster-whisper)

```bash
cd /opt/yalliq/app/backend/ia/voz
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
```

Servicio `/etc/systemd/system/yalliq-voz.service`:

```ini
[Unit]
Description=Yalliq - Servicio de voz (faster-whisper)
After=network-online.target

[Service]
User=yalliq
WorkingDirectory=/opt/yalliq/app/backend/ia/voz
EnvironmentFile=/etc/yalliq/voz.env
ExecStart=/opt/yalliq/app/backend/ia/voz/.venv/bin/uvicorn app:app --host 127.0.0.1 --port 8090 --workers 1
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

Usa **un solo worker**: cada worker carga su propia copia del modelo en memoria. La primera vez descarga el modelo en `HF_HOME`, así que la primera transcripción tarda más. Para probarlo: `curl http://127.0.0.1:8090/salud`.

### 4. Portales web (build de producción)

Los portales no corren un servidor propio: se construyen una vez y Nginx sirve la carpeta `dist/`.

```bash
cd /opt/yalliq/app/web-portal/admin
npm ci
VITE_API_URL=https://admin.tudominio.pe/api npm run build

cd /opt/yalliq/app/web-portal/docente
npm ci
VITE_API_URL=https://docente.tudominio.pe npm run build

sudo mkdir -p /var/www/yalliq
sudo rsync -a --delete /opt/yalliq/app/web-portal/admin/dist/ /var/www/yalliq/admin/
sudo rsync -a --delete /opt/yalliq/app/web-portal/docente/dist/ /var/www/yalliq/docente/
```

### 5. Encender todo

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now yalliq-voz yalliq-docente yalliq-estudiante yalliq-admin
systemctl status yalliq-*                 # todos en "active (running)"
journalctl -u yalliq-estudiante -f        # registros en vivo
```

## Nginx delante de todo

Nginx recibe todo por HTTPS, sirve los portales y reenvía las llamadas de API a cada backend. Archivo `/etc/nginx/sites-available/yalliq`:

```nginx
# Portal admin + API de Django
server {
    server_name admin.tudominio.pe;
    root /var/www/yalliq/admin;
    client_max_body_size 20m;

    location /api/   { proxy_pass http://127.0.0.1:8000; include /etc/nginx/proxy_params; }
    location /admin/ { proxy_pass http://127.0.0.1:8000; include /etc/nginx/proxy_params; }
    location /static/ { alias /srv/yalliq/static/; }
    location /media/  { alias /srv/yalliq/media/; }
    # React Router: cualquier otra ruta abre index.html
    location / { try_files $uri /index.html; }
}

# Portal docente + API del backend docente
server {
    server_name docente.tudominio.pe;
    root /var/www/yalliq/docente;
    client_max_body_size 10m;

    location /api/ { proxy_pass http://127.0.0.1:8081; include /etc/nginx/proxy_params; }
    location ~ ^/(swagger-ui|v3/api-docs) { proxy_pass http://127.0.0.1:8081; include /etc/nginx/proxy_params; }
    location / { try_files $uri /index.html; }
}

# API del backend estudiante (la usa la app móvil)
server {
    server_name estudiante.tudominio.pe;
    # Grabaciones de hasta 12 MB
    client_max_body_size 15m;

    location / {
        proxy_pass http://127.0.0.1:8082;
        include /etc/nginx/proxy_params;
        proxy_read_timeout 120s;
    }
}
```

Actívalo y agrega HTTPS:

```bash
sudo ln -s /etc/nginx/sites-available/yalliq /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d admin.tudominio.pe -d docente.tudominio.pe -d estudiante.tudominio.pe
sudo ufw allow OpenSSH && sudo ufw allow 'Nginx Full' && sudo ufw enable
```

Certbot agrega los bloques `listen 443 ssl` y la redirección de HTTP a HTTPS. El servicio de voz no tiene bloque en Nginx a propósito: no debe ser accesible desde internet.

## Generar el APK apuntando al servidor

La app lee las URLs de los backends de `app-movil/local.properties` al compilar (`BuildConfig.API_BASE_URL` y `BuildConfig.API_DOCENTE_URL`). Este archivo no se sube a git.

1. En la PC donde compilas, abre `app-movil/local.properties` y define las dos claves con las URLs del servidor (con `https://` y `/` al final):

   ```properties
   api.base.url=https://estudiante.tudominio.pe/
   api.docente.url=https://docente.tudominio.pe/
   ```

2. Usa **HTTPS**. La configuración de red de la versión release (`res/xml/network_security_config.xml`) solo permite HTTP hacia `10.0.2.2` (el emulador), así que con una IP o dominio por HTTP la app no se conectaría.

3. Crea una llave de firma una sola vez y guárdala fuera del repositorio (si se pierde, no se puede actualizar la app ya instalada):

   ```bash
   keytool -genkeypair -v -keystore yalliq-release.jks -alias yalliq -keyalg RSA -keysize 2048 -validity 10000
   ```

4. Compila y firma:

   - **Con Android Studio:** *Build > Generate Signed App Bundle / APK > APK*, elige la llave y la variante `release`.
   - **Por consola** (Windows, desde `app-movil`):

     ```powershell
     .\gradlew.bat assembleRelease
     & "$env:LOCALAPPDATA\Android\Sdk\build-tools\<versión>\apksigner.bat" sign --ks yalliq-release.jks --out yalliq.apk app\build\outputs\apk\release\app-release-unsigned.apk
     ```

5. Instala el APK en las tablets (`adb install yalliq.apk` o copiándolo) y prueba el ingreso con un código de aula.

Antes de entregar el APK, sube `versionCode` y `versionName` en `app-movil/app/build.gradle.kts` si ya hay una versión instalada.

## Opción B: Docker en un VPS

Sirve para un VPS de DigitalOcean, Hetzner, Contabo, AWS Lightsail o similar, con Docker y el plugin Compose instalados:

```bash
curl -fsSL https://get.docker.com | sh
```

El backend docente ya trae su `Dockerfile` (`backend/usuario/docente/Dockerfile`). Para los demás se pueden crear archivos como estos en cada carpeta (no están en el repositorio todavía).

`backend/usuario/estudiante/Dockerfile` (igual que el del docente, con el puerto 8082):

```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q -DskipTests dependency:go-offline
COPY src ./src
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 spring
COPY --from=build /app/target/*.jar app.jar
USER spring
EXPOSE 8082
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

`backend/admin/Dockerfile`:

```dockerfile
FROM python:3.13-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt gunicorn
COPY . .
EXPOSE 8000
CMD ["sh", "-c", "python manage.py migrate && gunicorn config.wsgi:application --bind 0.0.0.0:8000 --workers 3"]
```

`backend/ia/voz/Dockerfile`:

```dockerfile
FROM python:3.13-slim
RUN apt-get update && apt-get install -y --no-install-recommends ffmpeg && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app.py transcriptor.py ./
EXPOSE 8090
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8090", "--workers", "1"]
```

`docker-compose.yml` en la raíz del servidor (por ejemplo `/opt/yalliq/docker-compose.yml`):

```yaml
services:
  voz:
    build: ./app/backend/ia/voz
    env_file: /etc/yalliq/voz.env
    environment:
      HF_HOME: /modelos
    volumes:
      - whisper:/modelos
    restart: unless-stopped
    deploy:
      resources:
        limits:
          memory: 2g

  docente:
    build: ./app/backend/usuario/docente
    env_file: /etc/yalliq/docente.env
    environment:
      APP_EVIDENCIAS_DIRECTORIO: /datos/audios
      APP_RESPUESTAS_DIRECTORIO: /datos/respuestas
      APP_BIBLIOTECA_DIRECTORIO: /datos/libros
    volumes:
      - datos:/datos
    ports:
      - "127.0.0.1:8081:8081"
    restart: unless-stopped

  estudiante:
    build: ./app/backend/usuario/estudiante
    env_file: /etc/yalliq/estudiante.env
    environment:
      ESTUDIANTE_AUDIOS_CARPETA: /datos/audios
      ESTUDIANTE_IA_VOZ_URL: http://voz:8090
    volumes:
      - datos:/datos
    ports:
      - "127.0.0.1:8082:8082"
    depends_on: [docente, voz]
    restart: unless-stopped

  admin:
    build: ./app/backend/admin
    env_file: /etc/yalliq/admin.env
    volumes:
      - media:/app/media
    ports:
      - "127.0.0.1:8000:8000"
    restart: unless-stopped

volumes:
  datos:     # grabaciones, respuestas y libros (compartido por docente y estudiante)
  media:     # imágenes y audios que sube el admin
  whisper:   # modelo descargado de Whisper
```

Puntos clave:

- `docente` y `estudiante` montan **el mismo volumen** `datos`, así el docente escucha las grabaciones que guarda el estudiante. El contenedor del docente corre con el usuario `1001`: el volumen debe tener ese dueño (`docker compose run --rm --user root docente chown -R 1001 /datos` la primera vez).
- El servicio `voz` no publica puertos: solo lo ve el backend estudiante por la red interna de Compose.
- Los puertos se publican en `127.0.0.1`, y Nginx (instalado en el VPS como en la opción A) sigue siendo la única puerta de entrada. Los portales se construyen igual que en la opción A y se copian a `/var/www/yalliq`.

```bash
cd /opt/yalliq
docker compose up -d --build
docker compose ps
docker compose logs -f estudiante
```

Para actualizar después de un `git pull`: `docker compose up -d --build`.

## Consideraciones

### Memoria para Whisper

El servicio de voz usa faster-whisper, que carga el modelo completo en RAM al recibir el primer audio y lo mantiene cargado.

| Modelo (`WHISPER_MODELO`) | Descarga | RAM en uso (CPU, `int8`) | Comentario |
|---|---|---|---|
| `base` | ~150 MB | ~0,5 GB | Rápido, pero se equivoca más con voces de niños |
| `small` (por defecto) | ~500 MB | ~1 a 1,5 GB | Buen equilibrio; es el que se probó en el proyecto |
| `medium` | ~1,5 GB | ~2,5 a 3 GB | Más preciso, mucho más lento en CPU |

Cifras aproximadas: dependen del largo del audio y del procesador.

- **Presupuesto total del servidor:** voz (~1,5 GB con `small`) + dos backends Spring Boot (~0,5 a 0,8 GB cada uno) + Django con 3 workers (~0,3 GB) + sistema y Nginx (~0,5 GB). Con 4 GB alcanza justo; con **8 GB** hay margen. En un VPS de 4 GB agrega 2 GB de swap como colchón.
- **Tiempo:** en CPU, transcribir una grabación de un minuto con `small` toma de decenas de segundos a un par de minutos, según los núcleos. Por eso la grabación se procesa en segundo plano y el backend estudiante espera hasta `ESTUDIANTE_IA_VOZ_ESPERASEGUNDOS` (600 s).
- **Un solo worker** en Uvicorn. Cada worker extra carga otra copia del modelo.
- **GPU:** si el servidor tiene NVIDIA, `WHISPER_DISPOSITIVO=cuda` y `WHISPER_TIPO=float16` aceleran mucho la transcripción (hace falta CUDA y cuDNN).
- Guarda el modelo descargado en una carpeta persistente (`HF_HOME`) para no bajarlo en cada reinicio.

### Dónde guardar los audios

Los audios **no se guardan en la base**, sino en disco. La base solo guarda la ruta.

| Qué | Lo escribe | Lo lee | Variable | Carpeta sugerida |
|---|---|---|---|---|
| Grabaciones de lectura y oralidad (WAV) | Backend Estudiante | Backend Docente | `ESTUDIANTE_AUDIOS_CARPETA` y `APP_EVIDENCIAS_DIRECTORIO` (la misma) | `/srv/yalliq/audios` |
| Respuestas en audio a las preguntas | Backend Docente | Backend Docente | `APP_RESPUESTAS_DIRECTORIO` | `/srv/yalliq/respuestas` |
| PDF de libros descargados | Backend Docente | Backend Docente | `APP_BIBLIOTECA_DIRECTORIO` | `/srv/yalliq/libros` |
| Imágenes y audios del catálogo | Backend Admin | Backend Admin | `MEDIA_ROOT` | `backend/admin/media` o `/srv/yalliq/media` |

Recomendaciones:

- Usa una carpeta **fuera del repositorio** y en un disco persistente (en un VPS, un volumen adicional montado en `/srv`), para que un `git pull`, un redeploy o borrar un contenedor no los elimine.
- Las grabaciones y las respuestas **no se publican** con Nginx: son voces de menores de edad y solo se entregan a través del backend, que revisa la sesión del docente.
- Espacio: un WAV de 16 kHz mono ocupa ~1,9 MB por minuto. Un aula de 30 alumnos con 3 grabaciones de un minuto por semana genera ~170 MB por semana. Vigila el disco con `df -h` y define cuánto tiempo se guardan.
- Haz **copias de seguridad** de `/srv/yalliq` (por ejemplo, un `rsync` o `restic` diario a otro servidor o a un bucket). Neon tiene su propio historial para la base, pero no guarda estos archivos.
- Permisos: dueño `yalliq` (o UID 1001 en Docker) y `chmod 750`.

### Ajustes recomendados antes de producción

Esta guía no cambia código. Para que el despliegue sea seguro, cada responsable debe revisar en su módulo:

- **Backend Admin (`backend/admin/config/settings.py`):**
  - `DEBUG` está fijo en `True` y `ALLOWED_HOSTS` está vacío. En producción deben leerse de variables de entorno (por ejemplo `DEBUG`, `ALLOWED_HOSTS`) con `DEBUG=False` y el dominio real.
  - `CORS_ALLOWED_ORIGINS` solo tiene `localhost`. Debe incluir `https://admin.tudominio.pe`.
  - Falta `STATIC_ROOT` para que funcione `collectstatic` (por ejemplo `/srv/yalliq/static`).
  - Agregar `gunicorn` a `requirements.txt` (en esta guía se instala aparte).
- **Backend Estudiante:** `spring.datasource.url` está escrito en `application.properties`. La variable `SPRING_DATASOURCE_URL` la reemplaza sin cambiar el archivo, así que no es urgente, pero conviene dejarla solo como variable.
- **Backends Spring Boot:** `spring.profiles.active=local` está en `application.properties`. Con `SPRING_PROFILES_ACTIVE=prod` en el servidor no se carga el perfil local.
- **App móvil:** la release solo permite HTTP hacia `10.0.2.2`. Si algún día se despliega sin HTTPS habría que agregar el dominio en `network_security_config.xml`; lo recomendado es mantener HTTPS.

### Otros

- **Neon:** el plan gratuito suspende la base cuando no se usa; la primera consulta después de un rato tarda unos segundos. Usa la URL con `-pooler` para los backends Spring Boot, que abren varias conexiones.
- **Zona horaria:** Django usa `America/Lima`. Configura el servidor igual (`sudo timedatectl set-timezone America/Lima`) para que coincidan las fechas límite de las tareas.
- **Actualizar:** `git pull`, volver a compilar el servicio que cambió y `sudo systemctl restart yalliq-<servicio>`. Las migraciones se aplican solas al reiniciar los backends Spring Boot; en Django corre `manage.py migrate`.

## Lista de verificación

- [ ] `curl http://127.0.0.1:8090/salud` responde.
- [ ] `systemctl status yalliq-*` (o `docker compose ps`) muestra todo activo.
- [ ] `https://admin.tudominio.pe` abre el portal admin y se puede iniciar sesión.
- [ ] `https://admin.tudominio.pe/api/docs/` muestra la documentación de la API de Django.
- [ ] `https://docente.tudominio.pe` abre el portal docente y se puede iniciar sesión con una cuenta creada por el admin.
- [ ] `https://docente.tudominio.pe/swagger-ui.html` abre Swagger del backend docente.
- [ ] La app instalada entra con un código de aula, muestra el mapa y las tareas.
- [ ] Una grabación de lectura llega con estrellas, y el docente la escucha en el portal.
- [ ] `http://IP_DEL_SERVIDOR:8090` **no** responde desde afuera.
