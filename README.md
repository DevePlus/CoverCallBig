<div dir="rtl">

# اتصال خارجي (CoverCallBig)

أسماؤك على **الشاشة الخارجية** لهاتف Galaxy Z Flip: الأكثر اتصالاً أولاً، وضغطة واحدة تتصل.

![قائمة الأسماء على الشاشة الخارجية](docs/screen.png)

<sub>صورة من المحاكي بأسماء تجريبية.</sub>

## الفكرة
تجربة كاملة من الشاشة الخارجية، دون فتح الهاتف.

## نسختان
| | الترتيب |
| --- | --- |
| **GitHub** (ملف APK هنا) | حسب سجل مكالمات الهاتف |
| **Google Play** (قيد التجهيز) | حسب اتصالاتك من التطبيق، والمفضلة أولاً. لا تقرأ السجل |

## التثبيت
1. نزّل ملف APK من [صفحة الإصدارات](../../releases/latest) وثبّته.
2. على Galaxy Z Flip 4: ثبّت **Good Lock ← MultiStar**، وأضف «اتصال خارجي» إلى قائمة **Launcher** على الشاشة الخارجية.
3. افتحه من Launcher ووافق على الأذونات مرة واحدة.

## الخصوصية
لا يملك التطبيق إذن الإنترنت. يقرأ جهات الاتصال وسجل المكالمات على هاتفك فقط. [التفاصيل](PRIVACY.md).

## تطبيقات الشاشة الخارجية
| التطبيق | ماذا يفعل |
| --- | --- |
| **اتصال خارجي** | الاتصال بأسمائك الأكثر تواصلاً |
| [USSD خارجي](https://github.com/DevePlus/UssdCover) | رموز USSD |

</div>

---

# CoverCallBig (English)

Your contacts on the Galaxy Z Flip **cover screen**, most called first. One tap calls. The idea is to get things done on the cover screen without unfolding. The interface is in Arabic.

Two variants: `full` (GitHub) orders by the phone's call log; `play` (Google Play) orders by calls made in the app, favorites first. No internet permission.

**Build** (JDK 21, Android SDK 36): `./gradlew :app:assembleFullRelease :app:bundlePlayRelease`. Release signing reads `~/.covercallbig-signing/signing.properties`.

**Cover screen apps:** CoverCallBig · [UssdCover](https://github.com/DevePlus/UssdCover)

Not affiliated with Samsung. [MIT](LICENSE).
