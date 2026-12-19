# NTCamera changes

`NTCamera.apk` is 17.0.01.11.01 (170011101) from Asteroids_C5.0-261209-1815 with
`NTCamera-C5.0.patch` applied. The stock APK comes from Nothing's official
incremental OTA from 261106-1007, applied to the 261106-1007 full OTA; the
resulting images match nothing_archive's published SHA256. The patch is the one
from `fuzailmansuri/vendor_nothing_camera` (`bcdf64d`), only moved to the new
line numbers.

| File | SHA1 |
|---|---|
| Stock APK | `b732cd70c1adcaeaf55c861072745dde4d5fd6c6` |
| Patched APK | `e0c6a840ebc1429cfb4c1bfedfd359086710280b` |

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
