## Configuración del servicio de correo electrónico

PagoFlex utiliza SMTP de Gmail para el envío de códigos de recuperación de contraseña y credenciales temporales de las cuentas de agentes y administradores.

Para habilitar esta funcionalidad, se debe crear el archivo `pagoflex-mail.properties` en la siguiente ubicación:

`usuarios-service/config/pagoflex-mail.properties`

El archivo debe contener las siguientes propiedades:

```properties
spring.mail.username=correo@gmail.com
spring.mail.password=contraseña_de_aplicacion
pagoflex.mail.destinatario=correo@gmail.com
```

### Descripción de las propiedades

- `spring.mail.username`: dirección de correo electrónico utilizada para el envío de mensajes.
- `spring.mail.password`: contraseña de aplicación generada desde la configuración de seguridad de Google.
- `pagoflex.mail.destinatario`: dirección de correo electrónico receptora de los mensajes durante la demostración.

### Consideraciones de seguridad

Por motivos de seguridad, el archivo `pagoflex-mail.properties` se encuentra excluido del repositorio público mediante `.gitignore`, evitando la exposición de credenciales privadas.

Para efectos académicos y demostrativos, se utiliza una cuenta de correo electrónico creada exclusivamente para PagoFlex, centralizando la recepción de códigos de recuperación de contraseña y credenciales temporales.

En un entorno de producción, los mensajes se enviarían directamente al correo electrónico de cada usuario y las credenciales del servicio se gestionarían mediante variables de entorno o mecanismos seguros de almacenamiento.

El archivo debe configurarse localmente antes de iniciar el microservicio `usuarios-service` para habilitar las funcionalidades de envío de correos electrónicos.
