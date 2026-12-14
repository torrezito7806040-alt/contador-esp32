#include <WiFi.h>
#include <WebServer.h>

const int PIN_SENSOR = 4;
const int ACTIVO = LOW;
const unsigned long FILTRO = 30;
WebServer web(80);
portMUX_TYPE mux = portMUX_INITIALIZER_UNLOCKED;
unsigned long total = 0;
bool presente = false, candidato = false, listo = false;
unsigned long cambio = 0;

void medir(bool lectura, unsigned long ahora) {
  if (lectura != candidato) {
    candidato = lectura;
    cambio = ahora;
  }
  if (ahora - cambio < FILTRO) return;
  portENTER_CRITICAL(&mux);
  if (!candidato) listo = true;
  if (candidato && listo) {
    total++;
    listo = false;
  }
  presente = candidato;
  portEXIT_CRITICAL(&mux);
}

void sensor(void *) {
  for (;;) {
    medir(digitalRead(PIN_SENSOR) == ACTIVO, millis());
    delay(2);
  }
}

void responder(bool borrar) {
  portENTER_CRITICAL(&mux);
  if (borrar) total = 0;
  unsigned long n = total;
  bool p = presente;
  portEXIT_CRITICAL(&mux);
  String s = String("P1,") + n + "," + (p ? "1" : "0");
  web.sendHeader("Cache-Control", "no-store");
  web.send(200, "text/plain", s);
}

void setup() {
  pinMode(PIN_SENSOR, INPUT_PULLUP);
  WiFi.mode(WIFI_AP);
  WiFi.softAP("Sensor-ESP32", "Prueba4826");
  web.on("/estado", HTTP_GET, [] { responder(false); });
  web.on("/cero", HTTP_POST, [] { responder(true); });
  web.begin();
  cambio = millis();
  xTaskCreate(sensor, "sensor", 3072, nullptr, 2, nullptr);
}

void loop() {
  web.handleClient();
  delay(2);
}
