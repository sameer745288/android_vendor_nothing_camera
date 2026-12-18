# NTCamera changes

`NTCamera.apk` is 17.0.00.78.04 (170007804) from Asteroids_C5.0-261106-1007 with
`NTCamera-C5.0.patch` applied. Patch and patched APK come from
`fuzailmansuri/vendor_nothing_camera` (`a664976`).

| File | SHA1 |
|---|---|
| Stock APK | `8ca1c7afb3154d57f0d879520e69f4091ac9a441` |
| Patched APK | `5d3a69b33738e9aab66f8c5bb42e3dfec8952723` |

| Method | Change |
|---|---|
| `UFSManager.saveImage` | Return false if there is no save handler or the post fails, so the caller saves the photo itself |
| `UFSManager.updateRequestPriority` | Return if there is no save handler |
| `NcfBokehMode.getCalibrationData` | Skip missing dual camera calibration data |
| `SettingCharacteristics.init`, `SettingContext.getCameraId` | Use the rear camera if no camera was stored yet |
| `AbstractBaseMode.lambda$deleteProcessPacket$1` | Also handle `IllegalArgumentException`, thrown because AOSP's MediaProvider lacks Nothing's columns |

Stock 17.0 already handles the other missing Nothing framework classes that
16.0 needed patches for.

The app picks its feature set from `ro.product.device`, which must be
`Asteroids`. The device tree sets that.
