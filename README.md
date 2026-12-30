# GlassSky

![It said snow. GlassSky asks nine forecasts and keeps count of who's right.](docs/images/banner.jpg)

https://github.com/user-attachments/assets/1092a3d1-6e3f-47d8-a9f2-359a5bd8e38b

I live in Korea, and the forecast here is wrong all the time. It says snow, and
then it's sunny all day. The next app says something else. And whenever I wanted
to know more, I was sent to a website. So I made my own.

GlassSky is a weather app for Android phones, tablets and TVs. You open it and
look out of a window: the sky is the one that's outside right now, with a big
number on it, and a sentence that tells you what to do about it. If you want to
know more, tap on it. It all opens right there, as a picture you can read, and
nothing takes you to a website.

It doesn't take one forecast's word for it, either. It asks nine of them, straight
from the weather services that make them, and holds each one against what the
weather station nearest to you really had. The ones that are usually right where
you live count the most.

You can download the latest APK from the
[releases page](https://github.com/theglassmaker/GlassSky-for-Android/releases/latest).
GlassSky looks there for updates itself, so you only need to install it by hand
once.

It's from the same place as
[GlassCast](https://github.com/theglassmaker/GlassCast-for-Android), a podcast
app, [GlassBook](https://github.com/theglassmaker/GlassBook-for-Android), an
audiobook player, and
[GlassTV](https://github.com/theglassmaker/GlassTV-for-Android), a home screen
for your TV. It's free, there are no ads, and there's no account.

<p align="center">
  <img src="docs/images/today.webp" width="24%" alt="Seoul on a clear morning: 4 degrees, sunny all day, wear a warm coat">
  <img src="docs/images/nine.webp" width="24%" alt="What each of the nine forecasts says about the rain, hour by hour">
  <img src="docs/images/map.webp" width="24%" alt="The map, with the rain that's on its way">
  <img src="docs/images/moon.webp" width="24%" alt="The moon as it looks tonight">
</p>

## What you see

At the top is how warm it is, what it's like, and what that means for you: take a
small umbrella, wear a warm coat, leave more time for everything. Slide along the
hours at the bottom and the window goes with you. The sun goes down, the rain
starts, and the number and the sentence change with it.

Under that are the next ten days. Tap one to see it hour by hour. Then there's
everything else: rain, wind, fine dust, humidity, UV, clouds, pressure, how far
you can see, the sun and the moon, what to wear, and how today compares with
yesterday. Every one of them opens into a page with one large picture that shows
what the number means. Pull it down, from anywhere, and you're back.

The map shows where it's going to rain around you over the next twelve hours, and
you can zoom in to your own street.

![Pages that open out of the main screen](docs/images/pages.jpg)

## What it means for you

A number doesn't say much by itself, so GlassSky says what to do about it.

- **What to wear** over the next hours, from a rain jacket to a scarf, and when
  you'll need it.
- **Sunscreen or not.** How strong the sun gets, and how long it takes until bare
  skin burns.
- **The day in a few sentences.** If your phone has Gemini Nano, Gemini writes
  them. That happens on the phone, so nothing is sent anywhere, and GlassSky checks
  the numbers against the forecast before you see them. On any other phone the app
  puts the sentences together itself.

![A summary of the day, what to wear, and how long until bare skin burns](docs/images/day.jpg)

## How it knows

The nine are picked for where you are. In Seoul they come from the weather
services of Europe, the US, Germany, the UK, France, Canada and Japan. In other
places there are closer ones, like those of the Netherlands, Denmark and Norway.

When you add a place, GlassSky goes back two months: what did each forecast say
the day before, and what did the weather station nearest to you have in the end?
After that it does the same thing every day.

- **How warm it is.** Whatever a forecast is usually off by at that time of day is
  taken off. The ones that miss by less then count for more.
- **Rain and snow.** They vote. One that's often wrong hardly has a say.

It doesn't hide any of that. Tap on "All 9 forecasts agree" to see who says what,
or that one of them sees rain where the others don't. Another page has the count
of who's been right where you live, with GlassSky in the same list.

![Who's been right in Seoul, and who says something else today](docs/images/who.jpg)

What it's like right now comes from the weather stations at airports near you, and
not from a forecast.

## Your city, outside the window

91 cities have their landmark there, by day and at night. Tap it to hear about it.
Some of them tell you something, as they do in real life: N Seoul Tower lights up
in the color of the fine dust, Taipei 101 in the color of the weekday, and the
lights in Boston and Toronto say what weather is on its way. Clocks show the time
there. If you'd rather have only the sky, one switch takes them all away.

![Landmarks from 91 cities, each in its own weather](docs/images/landmarks.jpg)

## Three kinds of window

There are three looks, in Settings under Theme.

- **Material Glass** is clear glass. Rain runs down it, it fogs up when it's cold
  and wet out, and your finger takes the fog off.
- **Original** is an open window. The pages are solid color, and you can have
  every card in a color of its own or all of them plain.
- **Sea Glass** is glass the sea has worn. It's always frosted, and the titles are
  set in a serif.

The weather in any of them can be realistic or drawn.

![The three looks](docs/images/looks.jpg)

## Without opening it

- **Widgets.** There are seven, from a whole window with the hours in it to a
  single small cookie. Touch an hour, and the window goes there.
- **Alerts.** A little before rain or snow starts, and when it stops. In the
  evening, when wet streets are going to freeze. When it gets a lot colder or
  warmer, when the wind is enough to take an umbrella, and when the air gets bad.
  You choose which. It can also tell you about the day at 7 every morning.
- **Rain as it happens.** On Android 16 and newer, rain that's close stays at the
  top of the screen until it's over. On OPPO phones it's in the capsule at the
  camera.
- **The lock screen.** The window can be your wallpaper, with the real weather in
  it all the time. There's also a card that stays with your notifications, without
  a sound.
- **The icon.** It changes with the weather, or stays the way you like it. There's
  a glass set and a flat one.

![Widgets on a home screen](docs/images/widgets.jpg)

## Tablets and TVs

It's the same APK on all of them. A tablet has room for all ten days and the tiles
next to each other, upright or on its side. On Google TV and Android TV everything
works with the remote, and when you leave it alone, only the sky is left.

![GlassSky on a TV and on a tablet](docs/images/big-screens.jpg)

## Installing it

GlassSky isn't in a store. Download the APK from the
[releases page](https://github.com/theglassmaker/GlassSky-for-Android/releases/latest)
and open it. Android asks once whether your browser may install apps.

On a TV, send it over with any app that sends files to a TV, or use adb:

```
adb connect <the TV's address>
adb install -r GlassSky.apk
```

After that it keeps itself up to date. It looks at the releases page twice a day
at most and says when there's something newer. Nothing is downloaded until you
press Update, and what comes in is checked against the sum that GitHub gives for
it.

It needs Android 8.0 or newer. The glass bends what's behind it on Android 13 and
newer. Older phones get the same colors without the bending. It's in English.

## What it talks to

There's no account, there are no analytics, and nothing is sent to me.

- [Open-Meteo](https://open-meteo.com) passes on the forecasts and the air
  quality. It's told where you are to about a kilometer, and nothing else.
- The [US National Weather Service](https://aviationweather.gov) has the readings
  of airports all over the world, and
  [Iowa State University](https://mesonet.agron.iastate.edu) has the older ones.
- [OpenFreeMap](https://openfreemap.org) has the map.
- GitHub is asked whether there's a newer GlassSky.

Your exact place stays on your phone. If you'd rather not share it at all, type
the name of a town instead. That works without asking anybody: 97,000 of them are
in the app.

## If it's wrong

No forecast is right every time, and nine of them aren't either. If GlassSky keeps
getting it wrong where you are, or something in it doesn't work,
[open an issue](https://github.com/theglassmaker/GlassSky-for-Android/issues) with
the place and the time, or tell me on X,
[@thegIassmaker](https://x.com/thegIassmaker).

## Building it

Open the folder in Android Studio, choose **release** under Build Variants, and
build an APK. There's nothing to fill in, no keys and no accounts. Don't judge how
smooth it is by a debug build.

Android only lets an app be replaced by one that was signed with the same key, so
what you build doesn't go over the one from the releases page. Uninstall one
before you install the other.

It's Kotlin and Jetpack Compose. `data` gets the weather and makes sense of it,
`sky` is the window, `ui` is what's on it, `widget`, `wall` and `alerts` are what
their names say, and `tools` has the scripts that made the landmarks and the
map's place names.

## Support

If you'd like to support it, you can
[buy me a coffee](https://buymeacoffee.com/theglassmaker).

## License

GlassSky is free software under the GNU General Public License v3.0, like the
others. You can use it, change it and share it, as long as what you share stays
under the same license with its source available. The full text is in
[LICENSE](LICENSE).

## Credits

The forecasts are by ECMWF, NOAA, DWD, the Met Office, Météo-France, Environment
Canada, JMA, KNMI, DMI, MET Norway and CMA. They come through
[Open-Meteo](https://open-meteo.com) under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Air quality is from the
Copernicus Atmosphere Monitoring Service.

The map is by [OpenFreeMap](https://openfreemap.org) and
[OpenMapTiles](https://openmaptiles.org), with data from
[OpenStreetMap](https://www.openstreetmap.org/copyright). The names of places are
from [GeoNames](https://www.geonames.org) (CC BY 4.0), and the coasts from
[Natural Earth](https://www.naturalearthdata.com).

The Material Glass look started from [Rikin Marfatia](https://x.com/heyrikin)'s
[Material Glass](https://github.com/Rahkeen/MaterialGlass), his blend of
Material 3 Expressive and glass. GlassSky has its own code for it. Sea Glass is
adapted from the [Sea Glass](https://github.com/mttmcknn/sea-glass) library for
Compose, under the Apache License 2.0 (see SEA-GLASS-LICENSE.txt).

It's set in [Google Sans Flex](https://github.com/googlefonts/googlesans-flex) by
Google, and the Sea Glass look in
[Figtree](https://github.com/erikdkennedy/figtree) by Erik Kennedy and
[Newsreader](https://github.com/productiontype/Newsreader) by Production Type, all
under the SIL Open Font License (see GOOGLE-SANS-FLEX-OFL.txt, FIGTREE-OFL.txt and
NEWSREADER-OFL.txt). Google Sans
and Gemini are trademarks of Google. GlassSky isn't affiliated with Google.

The landmarks and skies of the realistic weather are pictures made with ChatGPT,
not photos. Everything in the drawn weather is drawn by the app.
