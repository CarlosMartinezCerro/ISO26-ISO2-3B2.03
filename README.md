# ISO26-ISO2-3B2.03

# Instalación y ejecución de Radiodiagnóstico

## 1. Requisitos previos

Antes de ejecutar la aplicación, es necesario disponer de las siguientes herramientas:

- **Java JDK 21** o superior compatible con la configuración del proyecto.
- **Apache Maven**.
- **MySQL Server**.
- **MySQL Workbench** (recomendado para administrar la base de datos).
- Git para obtener el repositorio.

## 2. Obtener el proyecto

Clonar el repositorio:

```bash
git clone https://github.com/CarlosMartinezCerro/ISO26-ISO2-3B2.03.git
```

Acceder a la carpeta del proyecto:

```bash
cd ISO26-ISO2-3B2.03
```

Comprobar que Java y Maven están correctamente instalados:

```bash
java -version
mvn -version
```

## 3. Configurar la base de datos MySQL

### 3.1. Crear la base de datos

Iniciar MySQL Server y acceder mediante MySQL Workbench.

Crear la base de datos:

```sql
CREATE DATABASE radiodiagnostico;
```

### 3.2. Crear las tablas

Abrir el archivo:

```text
servidor/src/main/resources/schema.sql
```

Ejecutar su contenido sobre la base de datos `radiodiagnostico`.

Este paso prepara las tablas necesarias para el funcionamiento de la aplicación, incluyendo las relacionadas con la autenticación.

## 4. Crear las cuentas de demostración

El proyecto incorpora un provisionador independiente que permite crear cuatro cuentas de demostración, una por cada rol del sistema.

El provisionador solicita interactivamente los datos de conexión a MySQL y requiere confirmar que se está trabajando en un entorno de desarrollo.

Desde una terminal PowerShell, situada en la raíz del proyecto, ejecutar:

```powershell
mvn "-Dmaven.compiler.source=21" "-Dmaven.compiler.target=21" -pl servidor compile dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
```

A continuación, ejecutar el provisionador directamente:

```powershell
$cp = Get-Content "servidor\target\classpath.txt" -Raw
$cp = $cp.Trim()
java -cp "servidor\target\classes;$cp" es.uclm.esi.iso2.radiodiagnostico.autenticacion.ProvisionadorCuentasDemo
```

El programa solicitará:

1. URL JDBC de MySQL. Por defecto:

   ```text
   jdbc:mysql://localhost:3306/radiodiagnostico
   ```

2. Usuario de MySQL.
3. Contraseña de MySQL (introducida de forma oculta).
4. Confirmación del entorno escribiendo exactamente `DESARROLLO`.

Si la conexión es correcta, se crearán las cuentas que todavía no existan. Las cuentas existentes no se sobrescriben ni modifican.

### 4.1. Credenciales de demostración

| Usuario               | Contraseña              | Rol                     |
| --------------------- | ----------------------- | ----------------------- |
| `demo.paciente`       | `CdU38-Paciente!`       | PACIENTE                |
| `demo.medico`         | `CdU38-Medico!`         | MEDICO                  |
| `demo.administrativo` | `CdU38-Administrativo!` | PERSONAL_ADMINISTRATIVO |
| `demo.administrador`  | `CdU38-Administrador!`  | ADMINISTRADOR           |

Las contraseñas se almacenan mediante hashes PBKDF2 y sales individuales. No se guardan en texto plano.

**Importante:** estas cuentas y contraseñas están destinadas exclusivamente a entornos de desarrollo y pruebas. No deben utilizarse en instalaciones de producción.

## 5. Configurar la conexión del servidor con MySQL

Antes de arrancar el servidor, es necesario configurar las variables de entorno que permiten acceder a la base de datos.

En Windows PowerShell, establecer:

```powershell
$env:MYSQL_URL = "jdbc:mysql://localhost:3306/radiodiagnostico"
$env:MYSQL_USER = "root"
```

Sustituir `root` por el usuario correspondiente de MySQL.

Para introducir la contraseña sin mostrarla en pantalla:

```powershell
$secure = Read-Host "Introduce tu contraseña de MySQL" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:MYSQL_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
}
```

Estas variables deben estar configuradas en la misma terminal desde la que se inicia el servidor.

## 6. Ejecutar la aplicación

La aplicación está organizada en dos módulos Maven: `servidor` y `cliente`.

Es necesario arrancar primero el servidor y posteriormente el cliente.

### 6.1. Arrancar el servidor

En la primera terminal PowerShell, desde la raíz del proyecto, ejecutar:

```powershell
mvn -pl servidor exec:java
```

Si el arranque es correcto, aparecerá un mensaje indicando que Javalin está escuchando en:

```text
http://localhost:7070/
```

Mantener esta terminal abierta mientras se utiliza la aplicación.

### 6.2. Arrancar el cliente

Abrir una segunda terminal PowerShell, acceder a la raíz del proyecto y ejecutar:

```powershell
mvn -pl cliente javafx:run
```

Se abrirá la interfaz gráfica de Radiodiagnóstico.

## 7. Iniciar sesión

Una vez abierta la aplicación, utilizar cualquiera de las cuatro cuentas de demostración del apartado 4.1.

Cada cuenta dispone de un rol diferente y, por tanto, de los permisos correspondientes a dicho rol.

Para probar otro perfil, cerrar la sesión actual e iniciar sesión con las credenciales del siguiente usuario.

## 8. Ejecución de pruebas

Para compilar el proyecto y ejecutar la suite completa de pruebas automatizadas desde la raíz:

```powershell
mvn "-Dmaven.compiler.source=21" "-Dmaven.compiler.target=21" clean verify
```

La compilación se considerará satisfactoria si Maven finaliza con:

```text
BUILD SUCCESS
```

## 9. Solución de problemas habituales

| Problema                              | Posible solución                                                                       |
| ------------------------------------- | -------------------------------------------------------------------------------------- |
| El servidor no conecta con MySQL      | Comprobar `MYSQL_URL`, `MYSQL_USER` y `MYSQL_PASSWORD`.                                |
| Error al iniciar sesión               | Verificar que el servidor utiliza la misma base de datos donde se crearon las cuentas. |
| No se puede conectar a MySQL          | Comprobar que MySQL Server está iniciado, así como el puerto y las credenciales.       |
| El cliente no conecta con el servidor | Comprobar que el servidor está ejecutándose en el puerto 7070.                         |
| No se abre la interfaz gráfica        | Comprobar la instalación de Java y la configuración de JavaFX.                         |
| El provisionador no solicita datos    | Ejecutarlo desde una terminal interactiva compatible, como PowerShell.                 |

**Importante:** las variables de entorno configuradas mediante `$env:` en PowerShell son temporales. Si se cierra la terminal, será necesario establecerlas de nuevo antes de arrancar el servidor.
