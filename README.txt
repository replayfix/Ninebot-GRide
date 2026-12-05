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

Version 0.3.0: mapa GPS integrado y modo de conduccion
---------------------------------------------------
Mapa > Activar GPS solicita ubicacion precisa o aproximada. Para registrar
un trazado util se recomienda precisa; la app descarta puntos con precision
peor de 50 m. Ubicacion del telefono debe estar activada. El GPS utiliza un
servicio en primer plano con notificacion propia, independiente del servicio
Bluetooth. Deten GPS y Bluetooth al finalizar. Puede continuar con pantalla
apagada, sujeto a las restricciones de Android/fabricante.

Leaflet 1.9.4 esta incluido localmente, con su licencia BSD-2-Clause.
Las imagenes del mapa se descargan de https://tile.openstreetmap.org unicamente
al activar GPS y disponer de una posicion. Se incluye atribucion visible,
User-Agent identificado y cache normal del WebView. No hay precarga ni mapas
offline. Servicio sin garantia de disponibilidad, pensado para uso ligero.
El proveedor recibe IP y zonas consultadas. El trazado GPS y destino no se
suben a un servidor de rutas. Se guardan archivos gps_FECHA.jsonl privados;
Exportar ultimo trazado GPS permite guardarlos donde el usuario elija.
GPS y telemetria tienen registros independientes.

Destino: toca el mapa o introduce latitud/longitud. La linea discontinua y
su distancia son EN LINEA RECTA, no una ruta por calles. No hay busqueda de
direcciones, instrucciones de giro, voz ni deteccion de vias aptas para scooters.
Esas funciones requieren un proveedor de rutas adicional y no se simulan.
El trazado azul es la trayectoria GPS que ya recorriste, no una ruta sugerida.
La vista conserva hasta unos 5000 puntos recientes; el registro en archivo
conserva los puntos recibidos. La distancia GPS excluye saltos no plausibles.

Modo: consulta controlador 20/75. No se asume la correspondencia de codigos
entre firmware. En Sistema, con el scooter detenido, pon ECO en el tablero,
espera una lectura del codigo y pulsa ECO. Repite para D y S/SPORT. La tabla
se guarda en preferencias locales, y el nombre se muestra automaticamente
bajo el velocimetro segun el codigo Bluetooth. Si dos modos dan el mismo codigo,
no puede distinguirlos este registro; comparte ese resultado para revisar el
mapa del firmware. S y Sport son el mismo modo. No cambia ajustes del vehiculo.
Una lectura de modo de mas de 15 segundos se muestra como no actualizada.

Validacion 0.3.0: APK compilado y firma verificada. Pruebas de interfaz con
GPS simulado, trazado de dos puntos, destino/distancia directa, coordenadas
invalidas, cambios ECO/Sport por codigos calibrados y almacenamiento WebView
bloqueado. Cinco apartados sin desbordamiento ni errores JS a 412px. No se
ha probado GPS/servicio/permisos ni modos de esta version en Android real.

Version 0.3.1: estados de conexion
---------------------------------
Desconectado: solo Conectar, verde. Intento activo: Cancelar conexion, rojo.
Sesion autenticada y primera lectura BLE confirmada: check animado y solo
Desconectar, rojo. La direccion se bloquea durante el intento/sesion.
Se usa sessionReady del cliente BLE para no confundir un enlace GATT con una
sesion autenticada. Al reconectar se oculta el check; al terminar vuelve
Conectar. Datos sin actualizar siguen marcados como tales.
Prueba UI cubre los estados y los colores. APK compilado y firmado, pendiente
confirmar el flujo en Android real. No se modifica el protocolo del scooter.

Version 0.3.2: actualizador sin API REST
--------------------------------------
Desde esta version el boton consulta directamente update.json en main mediante
raw.githubusercontent.com. No usa la API REST de GitHub ni necesita token.
Cuando publiques una nueva Release, actualiza tambien update.json con tag_name,
body y assets/browser_download_url. Conservar formato de version semantica.
El APK aun se descarga de Releases y Android valida su firma al instalar.
Si falla la consulta, ofrece Abrir Releases en navegador. Puede fallar por
red o bloqueo del proveedor; el cambio no garantiza disponibilidad universal.
La 0.2.1 que mostro HTTP 403 debe actualizarse manualmente a la 0.3.2.

Version 0.3.3: mapa en blanco
---------------------------
Se corrigen rutas de recursos del APK generado en Windows: aapt2 almacenaba
assets/leaflet\leaflet.js y CSS con barras inversas, que Android no resuelve.
El script normaliza las entradas ZIP a / antes de firmar. Verificacion del APK:
sin entradas con barras inversas y presencia exacta de los recursos Leaflet.
Prueba del panel realizada usando los recursos EXTRAIDOS del APK firmado,
con GPS simulado y tiles de red bloqueados deliberadamente: carga Leaflet,
controles, trazado, destino y modos. Falta verificar descarga de tiles y GPS
en el telefono. Si Leaflet no carga, el estado GPS ya no oculta ese error.
