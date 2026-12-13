# Resource and license record

## Museum content
- The Met — Hokusai, Under the Wave off Kanagawa: https://www.metmuseum.org/art/collection/search/45434 ; API https://collectionapi.metmuseum.org/public/collection/v1/objects/45434 ; save `artifacts/wave.jpg` only from an image confirmed public domain by the API. Object page checked.
- The Met — Andokides, Terracotta amphora: https://www.metmuseum.org/art/collection/search/255154 ; API https://collectionapi.metmuseum.org/public/collection/v1/objects/255154 ; save `artifacts/amphora.jpg` only when confirmed public domain. Object page checked.
- Open Access API guide: https://metmuseum.github.io/ . The scripts require actual returned public-domain flag; no simulated downloads.
- Armenian museum images from the supplied handoff (verify each file's license before distribution):
  - https://commons.wikimedia.org/wiki/File:360_panorama_-_Initial_room_in_Hovhannes_Tumanyan_house_museum_in_Dsegh.jpg
  - https://commons.wikimedia.org/wiki/File:360_panorama_-_Room_in_Hovhannes_Tumanyan_house_museum_in_Dsegh.jpg
  - https://commons.wikimedia.org/wiki/File:360_panorama_-_Room_in_Hovhannes_Tumanyan_house_museum_in_Dsegh_2.jpg
  - https://commons.wikimedia.org/wiki/File:360_panorama_-_Monument_to_Hovhannes_Tumanuan_in_his_house_museum_in_Dsegh.jpg
- Handoff attributes these panoramas to Aleksey Chalabyan (Xelgen), CC BY-SA 4.0; resized derivatives must retain the same license. This turn did not independently validate each file. https://creativecommons.org/licenses/by-sa/4.0/ . View order illustrative, not real floor plan. The Greek/Japanese objects are not in these scenes.
- Pannellum 2.5.7, MIT: https://github.com/mpetroff/pannellum ; retain the license notice when fetching via `setup-assets.ps1`.

## Google Street View
- Native Android integration: https://developers.google.com/maps/documentation/android-sdk/streetview
- API key setup: https://developers.google.com/maps/documentation/android-sdk/get-api-key
- Version information: https://developers.google.com/maps/documentation/android-sdk/versions
- The Met historically participated in Google museum Street View: https://maps.googleblog.com/2011/02/street-view-takes-you-inside-museums.html ; historical announcement does not confirm current coverage or Android availability.
- Met location preset (approximate building coordinates, not indoor image ID): https://mapcarta.com/36093756 . No known indoor panorama ID has been verified; users must test one before demo.
- Google imagery remains Google-hosted and attributed. Do not download/cache or redistribute it in project assets. API billing and restrictions must be configured.

## Development and verification
- Android Studio: https://developer.android.com/studio
- AGP 8.9 compatibility: https://developer.android.com/build/releases/agp-8-9-0-release-notes
- Firebase authentication: https://firebase.google.com/docs/auth/android/password-auth
- Firestore rules tests: https://firebase.google.com/docs/rules/unit-tests
- Kotlin test and parsing tools installed locally; Android SDK and network dependency resolution not available here.

Google Maps URLs (external viewer, no API key): https://developers.google.com/maps/documentation/urls/get-started
Android SDK Manager: https://developer.android.com/tools/sdkmanager
