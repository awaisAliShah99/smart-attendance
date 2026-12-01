# Smart Attendance mobile app

## API URL

The Android emulator uses `http://10.0.2.2:8080` by default. To connect a real
phone to the backend running on your laptop, use the laptop's LAN IP address:

```shell
flutter run --dart-define=API_BASE_URL=http://<laptop-LAN-IP>:8080
```

Keep the phone and laptop on the same network and make sure the backend port is
reachable from the phone. Android cleartext HTTP is enabled only for debug
builds; release builds require HTTPS.

## Student attendance

Students can view enrolled courses, enter a course code to enroll, view course
sessions, scan an active session's QR code, and review attendance history.
Attendance is validated by the server. Android camera access is used only for
QR scanning, and foreground location is sent with the attendance request for
server-side verification. The app does not retain or log scanned QR tokens or
location coordinates.
