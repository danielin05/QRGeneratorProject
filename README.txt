# QR Generator Java Project

## Requisitos
- Java 17+
- Biblioteca ZXing Core

Descarga ZXing:
https://repo1.maven.org/maven2/com/google/zxing/core/

Ejemplo (versión 3.5.3):
```
wget https://repo1.maven.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar
```

## Compilación
```
javac -cp .:core-3.5.3.jar src/com/example/qr/QRGenerator.java -d out
```

## Ejecución
```
java -cp out:core-3.5.3.jar com.example.qr.QRGenerator "https://ejemplo.com" "qr.png" png 300
```
