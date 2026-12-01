import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:geolocator/geolocator.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import 'package:provider/provider.dart';

import '../models/class_session.dart';
import '../providers/student_provider.dart';

class MarkAttendanceScreen extends StatefulWidget {
  const MarkAttendanceScreen({super.key, required this.session});

  final ClassSession session;

  @override
  State<MarkAttendanceScreen> createState() => _MarkAttendanceScreenState();
}

class _MarkAttendanceScreenState extends State<MarkAttendanceScreen> {
  final MobileScannerController _scannerController = MobileScannerController(
    autoStart: false,
    formats: const [BarcodeFormat.qrCode],
  );

  bool _isPreparing = false;
  bool _isHandlingScan = false;
  bool _cameraStarted = false;
  String? _message;
  bool _success = false;

  @override
  void dispose() {
    unawaited(_scannerController.dispose());
    super.dispose();
  }

  Future<void> _prepareAndStart() async {
    if (_isPreparing || _isHandlingScan) return;
    setState(() {
      _isPreparing = true;
      _message = null;
    });

    try {
      final locationReady = await _ensureLocationPermission();
      if (!locationReady || !mounted) return;
      final cameraExplained = await _confirm(
        title: 'Camera access',
        message: 'Camera access is needed to scan your teacher’s class QR.',
        confirmLabel: 'Continue',
      );
      if (!cameraExplained || !mounted) return;

      await _scannerController.start();
      if (mounted) {
        setState(() {
          _cameraStarted = true;
          _message = 'Point the camera at your teacher’s class QR.';
        });
      }
    } on MobileScannerException {
      _showMessage('Camera access is required to scan the class QR.');
    } on PlatformException {
      _showMessage('Camera access is required to scan the class QR.');
    } finally {
      if (mounted) setState(() => _isPreparing = false);
    }
  }

  Future<bool> _ensureLocationPermission() async {
    if (!await Geolocator.isLocationServiceEnabled()) {
      _showMessage('Turn on location services to mark attendance.');
      await _showLocationSettingsDialog();
      return false;
    }

    var permission = await Geolocator.checkPermission();
    if (permission == LocationPermission.deniedForever) {
      await _showAppSettingsDialog();
      return false;
    }
    if (permission == LocationPermission.denied) {
      final explained = await _confirm(
        title: 'Location access',
        message: 'Your current location is sent with your attendance request so the server can verify your presence at class.',
        confirmLabel: 'Continue',
      );
      if (!explained) return false;
      permission = await Geolocator.requestPermission();
    }
    if (permission == LocationPermission.deniedForever) {
      await _showAppSettingsDialog();
      return false;
    }
    if (permission != LocationPermission.whileInUse &&
        permission != LocationPermission.always) {
      _showMessage('Location permission was denied. Allow it to continue.');
      return false;
    }
    return true;
  }

  Future<bool> _confirm({
    required String title,
    required String message,
    required String confirmLabel,
  }) async {
    return await showDialog<bool>(
          context: context,
          builder: (context) => AlertDialog(
            title: Text(title),
            content: Text(message),
            actions: [
              TextButton(
                onPressed: () => Navigator.of(context).pop(false),
                child: const Text('Not now'),
              ),
              FilledButton(
                onPressed: () => Navigator.of(context).pop(true),
                child: Text(confirmLabel),
              ),
            ],
          ),
        ) ??
        false;
  }

  Future<void> _showLocationSettingsDialog() async {
    await showDialog<void>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Location is off'),
        content: const Text(
          'Turn on location services in device settings, then try scanning again.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () async {
              Navigator.of(context).pop();
              await Geolocator.openLocationSettings();
            },
            child: const Text('Open settings'),
          ),
        ],
      ),
    );
  }

  Future<void> _showAppSettingsDialog() async {
    await showDialog<void>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Location permission needed'),
        content: const Text(
          'Allow location access in app settings to mark attendance.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () async {
              Navigator.of(context).pop();
              await Geolocator.openAppSettings();
            },
            child: const Text('Open settings'),
          ),
        ],
      ),
    );
  }

  void _onDetect(BarcodeCapture capture) {
    if (_isHandlingScan) return;
    String? token;
    for (final barcode in capture.barcodes) {
      final value = barcode.rawValue;
      if (value != null && value.isNotEmpty) {
        token = value;
        break;
      }
    }
    if (token == null) return;

    _isHandlingScan = true;
    setState(() {
      _cameraStarted = false;
      _message = 'Checking location…';
    });
    unawaited(_stopAndSubmit(token));
  }

  Future<void> _stopAndSubmit(String token) async {
    try {
      await _scannerController.stop();
    } on MobileScannerException {
      _showMessage('Unable to stop the camera. Attendance was not submitted.');
      return;
    }
    if (!mounted) return;

    try {
      if (!await Geolocator.isLocationServiceEnabled()) {
        _showMessage('Turn on location services to mark attendance.');
        return;
      }
      final position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.high,
          timeLimit: Duration(seconds: 20),
        ),
      );
      if (!mounted) return;
      if (position.isMocked) {
        _showMessage('Mock location detected. Attendance was not submitted.');
        return;
      }

      final result = await context.read<StudentProvider>().markAttendance(
        sessionId: widget.session.id,
        token: token,
        latitude: position.latitude,
        longitude: position.longitude,
      );
      if (!mounted) return;
      switch (result) {
        case AttendanceSubmissionResult.success:
          _showMessage('Attendance marked successfully.', success: true);
        case AttendanceSubmissionResult.alreadyMarked:
          _showMessage('Attendance already marked');
        case AttendanceSubmissionResult.failed:
          _showMessage('Could not mark attendance.');
      }
    } on LocationServiceDisabledException {
      _showMessage('Turn on location services to mark attendance.');
    } on PermissionDeniedException {
      _showMessage('Location permission was denied. Allow it to continue.');
    } on TimeoutException {
      _showMessage('Unable to get your location. Please try again.');
    } on PlatformException {
      _showMessage('Unable to get your location. Please try again.');
    }
  }

  void _showMessage(String message, {bool success = false}) {
    if (!mounted) return;
    setState(() {
      _message = message;
      _success = success;
    });
  }

  void _onDetectError(Object error, StackTrace stackTrace) {
    _showMessage('Unable to scan the QR. Check camera access and try again.');
  }

  @override
  Widget build(BuildContext context) {
    final colorScheme = Theme.of(context).colorScheme;
    return Scaffold(
      appBar: AppBar(title: const Text('Mark attendance')),
      body: Column(
        children: [
          Expanded(
            child: Stack(
              fit: StackFit.expand,
              children: [
                MobileScanner(
                  controller: _scannerController,
                  onDetect: _onDetect,
                  onDetectError: _onDetectError,
                ),
                if (!_cameraStarted)
                  ColoredBox(
                    color: colorScheme.surface,
                    child: Center(
                      child: Padding(
                        padding: const EdgeInsets.all(24),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            if (_isPreparing)
                              const CircularProgressIndicator()
                            else if (!_isHandlingScan)
                              FilledButton.icon(
                                onPressed: _prepareAndStart,
                                icon: const Icon(Icons.qr_code_scanner),
                                label: const Text('Start scanning'),
                              ),
                            if (_message != null) ...[
                              const SizedBox(height: 16),
                              Text(
                                _message!,
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  color: _success
                                      ? colorScheme.primary
                                      : colorScheme.onSurface,
                                ),
                              ),
                            ],
                          ],
                        ),
                      ),
                    ),
                  ),
              ],
            ),
          ),
          if (_cameraStarted)
            const Padding(
              padding: EdgeInsets.all(16),
              child: Text('Scan the QR code displayed by your teacher.'),
            ),
        ],
      ),
    );
  }
}
