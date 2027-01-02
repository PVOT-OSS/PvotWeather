<!--
SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
SPDX-License-Identifier: Apache-2.0
-->

# Weather

Weather is an open source weather app for Android that builds every forecast from two free, open
sources, Open-Meteo and MET Norway. It has no ads, no account and no tracking.

<a href="https://play.google.com/store/apps/details?id=org.prauga.weather"><img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>
<a href="https://github.com/PVOT-OSS/PvotWeather/releases"><img src="https://user-images.githubusercontent.com/69304392/148696068-0cfea65d-b18f-4685-82b5-329a330b1c0d.png" alt="Get it on GitHub" height="80"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/PVOT-OSS/PvotWeather"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/b1c8ac6f2ab08497189721a788a5763e28ff64cd/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a>

[![Exodus Privacy](https://img.shields.io/badge/Exodus-0%20trackers-brightgreen)](https://reports.exodus-privacy.eu.org/en/reports/org.prauga.weather/latest/)

<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="The forecast for Cairo" width="230">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Rain in Tokyo" width="230">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="Both sources side by side" width="230">
</p>

## Features

- One forecast from two free, open sources: where both have a value it shows their average, and
  you can always see what each one said
- Temperature and rain hour by hour for the next 24 hours, and highs, lows and the chance of rain for
  10 days
- Feels like, wind, humidity, UV index, visibility, sunrise and sunset
- Compare sources: both forecasts side by side for the next 48 hours
- Rain starting or stopping in the next two hours
- How sure the forecast is: MET Norway's likely range and a 40-run ensemble
- Weather warnings from the national services: MET Norway, the National Weather Service in the
  United States, and elsewhere those gathered by the WMO
- Notifications, off until you turn them on: new warnings, rain starting within the hour and a daily
  forecast
- Rain for the next 24 hours, hour by hour, in a chart
- Air quality from two sources, pollen in Europe
- Search for any city, or use your location without Google services
- Your units for temperature, wind, rain and snow, and visibility
- Home screen widgets, each with its own place and background opacity

Requires Android 8.1 or newer.

## Privacy

To get forecasts and warnings, the app sends the coordinates of the places you look at to public
weather services, and nothing else about you. See the [privacy policy](PrivacyPolicy.md) and the
[terms of service](TermsOfService.md).

## Build

```sh
git clone https://github.com/PVOT-OSS/PvotWeather
cd PvotWeather
./gradlew assembleDebug
```

You need JDK 21 and the Android SDK.

## Chat

You can chat with the community on [Discord](https://discord.gg/mkYWaJhV6U).

## Reporting bugs

Open an [issue](https://github.com/PVOT-OSS/PvotWeather/issues) with:

- Steps to reproduce it
- What you did, and what happened
- Weather version and the place you were looking at
- Device / OS information

Leave out anything private.

## Contributing

Contributions welcome! Please see the [contributing guide](https://pvot-oss.github.io/contribute/guide/), and
sign off your commits (`git commit -s`). Before you open a pull request, run:

```sh
./gradlew spotlessCheck detekt dependencyGuard :quality:konsist:test lintDebug testDebugUnitTest assembleDebug
```

## Credits

- Launcher icon by Shivansh Pandey
- Weather data by [Open-Meteo.com](https://open-meteo.com/) and [MET Norway](https://api.met.no/)
  (CC BY 4.0); place names from [GeoNames](https://www.geonames.org/); past temperatures from ERA5, air
  quality from CAMS and river flow from GloFAS (Copernicus)
- [Tabler Icons](https://tabler.io/icons)

Full details are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Contact

Weather is developed and maintained by [Saalim Quadri](https://github.com/danascape).

## License

Apache-2.0, see [LICENSE.md](LICENSE.md). Tabler icons are under the [MIT License](LICENSES/MIT.txt); test
fixtures of Open-Meteo and MET Norway data are under [CC BY 4.0](LICENSES/CC-BY-4.0.txt).

Google Play and the Google Play logo are trademarks of Google LLC.
