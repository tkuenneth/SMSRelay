### Welcome to SMS Relay

The purpose of this small app is to forward notifications about missed calls, as well as incoming SMS/MMS messages via email.

SMS Relay runs on Android 15 and newer. It is not on Google Play, but you can [install the APK from this repository](https://github.com/tkuenneth/SMSRelay/releases/latest/download/app-release.apk) or [get it on Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22de.thomaskuenneth.smsrelay%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ftkuenneth%2FSMSRelay%22%2C%22author%22%3A%22tkuenneth%22%2C%22name%22%3A%22SMS%20Relay%22%7D).

<a href='https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22de.thomaskuenneth.smsrelay%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ftkuenneth%2FSMSRelay%22%2C%22author%22%3A%22tkuenneth%22%2C%22name%22%3A%22SMS%20Relay%22%7D'><img height="80" alt='Get it on Obtainium' src='artwork/badge_obtainium.png'/></a>

### Setting up the mail server

The first launch opens *Mail server*. Enter the server, the port, the user name, the password, and the sender and recipient addresses. They are stored encrypted on the device. Tap *Send test mail* to see whether they work, then *Continue*.

To change them later, tap *Mail server settings*.

### License

Licensed under the MIT License, see [LICENSE](LICENSE).

### Development

A debug build installs beside a release build, as *SMS Relay (Debug)*.

The app icon is drawn by `artwork/render_app_icon.py`, which writes the SVG, the launcher
layers and the store icon, and the repository's social media preview by
`artwork/render_github_preview.py`. Run them after changing a drawing; a test keeps the
committed files and the scripts in step.
