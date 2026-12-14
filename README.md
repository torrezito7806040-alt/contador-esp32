# Contador de pasadas

Prueba local para Android 6 o superior y ESP32 con Wi-Fi. La placa cuenta aunque el teléfono esté desconectado. El total se pierde al apagar la placa.

## Generar la APK

1. Descomprime el ZIP y sube el contenido a la raíz de un repositorio. Incluye la carpeta oculta .github con workflows/prueba.yml. Si usas el navegador y omite esa carpeta, crea .github/workflows/prueba.yml con «Add file → Create new file» y pega el contenido del archivo.
2. Abre Actions → Contador. El flujo se inicia al subir cambios. También puedes usar Run workflow.
3. En la ejecución terminada, descarga Sensor-Android en Artifacts, descomprime e instala Sensor.apk. Cada compilación usa una firma de prueba nueva. Desinstala la versión anterior antes de instalar otra.
4. El trabajo esp32 verifica por separado la compilación para ESP32 Dev Module.

Para compilar en Linux con JDK 17, SDK Android 35, Build Tools 35.0.0 y zip, define ANDROID_HOME y ejecuta `bash build.sh`. Para simular el conteo con g++, ejecuta `bash tests/test.sh`.

## Probar

1. Usa una placa ESP32 DevKit clásica y un módulo de proximidad digital compatible con 3,3 V. Con la placa desconectada une VCC a 3V3, GND a GND y DO a GPIO 4. No conectes una señal de 5 V directamente. Un contacto seco entre GPIO 4 y GND también sirve. Sensores I²C o ultrasónicos TRIG/ECHO requieren otro programa.
2. Abre firmware/Contador/Contador.ino en Arduino IDE. Instala la plataforma esp32 de Espressif Systems (3.2.0), selecciona ESP32 Dev Module y el puerto USB. Carga el programa. Deja el sensor libre al arrancar. Si tu módulo entrega HIGH al detectar, cambia ACTIVO a HIGH.
3. Abre la app, pulsa Abrir Wi-Fi y elige **Sensor-ESP32** con clave **Prueba4826**. Acepta permanecer conectado sin internet y vuelve a la app. Si el teléfono cambia de red, desactiva el cambio automático durante la prueba.
4. Pasa un objeto tres veces, retirándolo entre pasadas. Debe marcar 3. Mantenlo delante en la tercera pasada. El total debe permanecer en 3. Pulsa Poner a cero, retíralo y acércalo otra vez. Debe marcar 1.
5. Cada detección y cada liberación deben durar al menos 30 ms estables. Ajusta FILTRO si es necesario. La app consulta cada 350 ms, por lo que puede omitir la indicación visual de un pulso corto aunque el total sí lo registre.

## Diagnóstico

Con el teléfono conectado, abre http://192.168.4.1/estado en el navegador. P1,3,0 indica tres pasadas y sensor libre. El último campo vale 1 al detectar. POST /cero reinicia la cuenta. La red usa una clave de prueba compartida. Cualquier equipo conectado puede reiniciar el contador. Usa esta versión solo en pruebas locales.
