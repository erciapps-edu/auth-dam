# Login Java + Oracle: Portainer desde Git Repository

Esta versión permite desplegar el proyecto Java del ZIP original mediante **Stacks → Git Repository** sin copiar carpetas a `/srv/...` del host ni usar `docker build`.

## 1. Preparar GitHub

1. Crear un repositorio privado o público donde subir **este paquete sin incluir archivos secretos**. 
2. En la raíz deben estar `docker-compose.yml` y la carpeta `LogIn/` (con `pom.xml` y `src/`).
3. **La versión de este Compose clona los fuentes también desde el contenedor `auth-source`. Por eso el repositorio debe permitir `git clone` sin credenciales (público), o deberá adaptarse el clonador para autenticarse.** Portainer puede autenticarse por separado para clonar un repo privado, pero eso no autoriza automáticamente al contenedor.

## 2. En Portainer

1. `Stacks` → `Add stack` → `Git Repository`.
2. `Repository URL`: URL HTTPS de tu repositorio.
3. `Repository reference`: `refs/heads/main` (o la rama correspondiente).
4. `Compose path`: `docker-compose.yml`.
5. Introducir estas variables de entorno antes de desplegar:

| Variable | Valor |
|---|---|
| `GIT_REPO_URL` | URL HTTPS del MISMO repositorio, accesible por `git clone` |
| `GIT_BRANCH` | `main` o rama real |
| `AUTH_PORT` | puerto libre asignado, por ejemplo `11090` |
| `ORACLE_JDBC_URL` | URL JDBC válida para Oracle, ver punto 3 |
| `ORACLE_DB_USER` | usuario de Oracle |
| `ORACLE_DB_PASSWORD` | contraseña de Oracle |
| `JWT_SECRET_BASE64` | clave de firma: `openssl rand -base64 32` |
| `ADMIN_INITIAL_PASSWORD` | opcional, mínimo 12 caracteres si se desea crear admin en BD vacía |
| `ORACLE_WALLET_ZIP_BASE64` | contenido del ZIP wallet en Base64 si requiere mTLS |

6. `Deploy the stack`. Se crearán tres servicios: `auth-source` (descarga), `auth-build` (compila WAR), `auth` (Tomcat). Los dos primeros terminan normalmente con `exit 0`.
7. Abrir `http://IP_SERVIDOR:AUTH_PORT/login`.

## 3. Oracle: dos formas

**A) Con wallet (mTLS)**: Si la base exige wallet, obtener el ZIP del wallet de Oracle y convertirlo a Base64 EN TU PC, sin copiar archivos al servidor:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes('C:\ruta\Wallet_FRANORACLEDAM.zip'))
```

Copiar el resultado en la variable de entorno `ORACLE_WALLET_ZIP_BASE64` de Portainer. La aplicación extrae el ZIP en `/wallet` dentro de su contenedor al arrancar. Configurar `ORACLE_JDBC_URL` como, por ejemplo:

```text
jdbc:oracle:thin:@franoracledam_medium?TNS_ADMIN=/wallet
```

El nombre del servicio debe existir en `tnsnames.ora` dentro del wallet. **No subir el wallet a GitHub.** Nota: los secretos en variables de entorno del contenedor son visibles a administradores del motor Docker. Para producción se recomiendan secretos protegidos.

**B) Sin wallet (TLS)**: Si Oracle Autonomous Database permite conexiones TLS de un solo sentido, Oracle JDBC admite conexión mediante una cadena TCPS sin wallet, indicada en la consola Oracle Cloud. Configurar `ORACLE_JDBC_URL` con esa cadena y dejar `ORACLE_WALLET_ZIP_BASE64` vacío. No funciona cuando el servidor exige mTLS.

## 4. Importante

- Este despliegue conserva Oracle y la web del login. **Todavía no entrega un JWT compatible con PowerSync a Avalonia**: se necesitará un endpoint y ajustar claims/firma/audiencia.
- No exponer el login con HTTP a Internet; usar HTTPS por reverse proxy y restringir el acceso.
- Antes de desplegar, comprobar que las variables están definidas.
- Para actualizar el código, volver a desplegar el stack forzando la recreación de `auth-source` y `auth-build`.
- No reutilizar las credenciales del ZIP original ni publicar el wallet o claves en el repositorio.
