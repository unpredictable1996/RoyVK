# RoyVK

Personal Android VK web shell. It has its own package name (`roy.vk.client`)
and is not a modified Kate Mobile build. It displays the official mobile VK
website and does not use undocumented API calls, scrape the page, or automate
actions.

## License

Released under the [Unlicense](LICENSE). Copy, modify, publish, and distribute
it freely, at your own risk.

## First build

Open this folder in Android Studio and run the `app` configuration, or run
`gradlew.bat assembleDebug` after the wrapper is generated.

## Signed release APK

The release certificate is intentionally stored outside this project. Copy
`keystore.properties.example` to `keystore.properties`, fill the local
keystore password and key password, then build with:

```
gradlew.bat assembleRelease
```

The output is `app/build/outputs/apk/release/app-release.apk`. Keep both the
certificate and its passwords backed up; every future update must use this
same certificate.

## VK ID credentials

The app ID is public, but the protected VK ID key is not. Copy
`vkid.properties.example` to `vkid.properties`, fill it locally, and keep the
file outside version control. These credentials are not used by the WebView
prototype; they are reserved for a future official API/OAuth integration.
