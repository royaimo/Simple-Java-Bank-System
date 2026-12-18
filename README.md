# 🏦 Simple Java Bank System

Simulación de un sistema bancario por consola desarrollado en **Java** con persistencia de datos en **SQLite**. Este proyecto fue creado como parte de la ruta de aprendizaje de Java en Hyperskill (JetBrains Academy).

## ✨ Características

* **Creación de cuentas:** Genera números de tarjeta de 16 dígitos válidos utilizando el **algoritmo de Luhn** y un PIN aleatorio de 4 dígitos.
* **Autenticación:** Inicio de sesión seguro verificando el número de tarjeta y el PIN en la base de datos.
* **Gestión de saldo:**
  * Consulta de saldo actual.
  * Depósito de ingresos a la cuenta.
  * Transferencias entre cuentas (validando el algoritmo de Luhn, existencia de la cuenta destino y fondos suficientes).
* **Cierre de cuenta:** Eliminación permanente de la cuenta y sus registros de la base de datos.

## 🛠️ Tecnologías utilizadas

* **Java** (JDK 17+)
* **SQLite** (JDBC)
* **Gradle**

## 🚀 Cómo ejecutar el proyecto

1. **Clona este repositorio:**
   ```bash
   git clone https://github.com
   cd Simple-Java-Bank-System
   ```

2. **Compila el proyecto con Gradle:**
   ```bash
   ./gradlew build
   ```

3. **Ejecuta la aplicación** pasando el nombre del archivo de base de datos SQLite como argumento (`-fileName`):
   ```bash
   java -jar build/libs/Simple-Banking-System.jar -fileName card.s3db
   ```
   *(Nota: Si lo ejecutas desde IntelliJ IDEA, recuerda configurar `-fileName card.s3db` en **Edit Configurations -> Program arguments**).*

## 📋 Ejemplo de uso

```text
1. Create an account
2. Log into account
0. Exit
> 1

Your card has been created
Your card number:
4000008449433403
Your card PIN:
4291
```
