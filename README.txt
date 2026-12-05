Ninebot GRide
=============
Aplicacion Android independiente para telemetria local de Ninebot MAX G2.
Velocimetro digital, bateria animada, autonomia estimada, temperaturas,
versiones de firmware, kilometraje y registro de recorridos por Bluetooth.
Sin afiliacion con Segway-Ninebot. No modifica la cuenta vinculada ni firmware.

Android 8.0 o posterior. Permite Dispositivos cercanos/Bluetooth y notificaciones.
En Android 8-11 se necesita permiso de ubicacion para escanear BLE.
Cierra otras aplicaciones conectadas al scooter. Introduce su direccion BLE,
pulsa Conectar y confirma con una pulsacion breve del boton cuando lo indique.
La direccion se recuerda solo en el almacenamiento local del telefono.

Actualizaciones
---------------
En Sistema > Buscar actualizaciones, la app consulta el ultimo Release publico
de https://github.com/replayfix/Ninebot-GRide. No necesita cuenta ni token.
Los tags deben ser vMAJOR.MINOR.PATCH (ejemplo v0.2.0), sin sufijos.
Adjunta un unico APK firmado en cada Release estable; los tags sin Release
no sirven y las versiones marcadas como prerelease no se ofrecen por latest.
La descarga se abre en el navegador; el usuario abre el APK y Android confirma
Actualizar. No hay instalaciones silenciosas. La version 0.1 necesita instalar
manualmente la 0.2.0 una sola vez para disponer del boton.
Conserva el applicationId com.jonathan.ninebot y la firma existente. Incrementa
versionCode en cada publicacion y versionName/tag en formato semantico.
No subas el keystore al repositorio; su perdida impide actualizar la instalacion
actual sin desinstalar, salvo un proceso de rotacion compatible preparado.
El actualizador solo abre assets APK del mismo repositorio de GitHub y utiliza
HTTPS. No ejecuta paginas remotas en el WebView que contiene el puente BLE.
La nueva version incluye permiso Internet para esta consulta manual; no sube
telemetria. Los recorridos siguen en almacenamiento privado del telefono.

Compilar en Windows
-------------------
Requiere JDK, Android SDK Platform 35 y Build Tools 35.0.0.
Ejecuta build.ps1 -SdkRoot RUTA_SDK -JavaHome RUTA_JDK -KeyStore RUTA_JKS
La contrasena de firma se obtiene de GRIDE_STORE_PASSWORD y GRIDE_KEY_PASSWORD;
el alias de GRIDE_KEY_ALIAS (predeterminado g2ride). No se incorporan al APK.
La compilacion produce el APK en la carpeta superior al proyecto.

Pruebas y limites
-----------------
El APK 0.1 obtuvo telemetria real en Android con el scooter del usuario.
La 0.2 cambia nombre, actualizador y direccion local, conservando el protocolo.
Compilacion y firma verificadas. El actualizador requiere una Release publicada
para probar descarga real; requiere confirmar instalacion en Android.
Autonomia, capacidad y odometro son lecturas comunitarias pendientes de
validacion segun firmware; no equivalen a mediciones independientes.

AGPL-3.0-or-later. Ver LICENSE y NOTICE. Crypto.java es un port de miauth
NbCrypto (Copyright 2021 Daljeet Nandha), obtenido a traves de ha-ninebot.
