# أعمال أشهر النور

عدّاد لأعمال الليل في أشهر رجب وشعبان ورمضان (٩٠ يوم)، عمل بعد عمل، مع:

- مواقيت الصلاة (الطريقة الجعفرية) والصلاة القادمة
- التاريخ الهجري والميلادي ومناسبات الليلة
- تذكير من المغرب حتى الفجر، مع الوقت الباقي لصلاة الصبح
- عدّاد عائم فوق كل التطبيقات (أندرويد)

## التحميل
- صفحة التحميل: https://ashumar23.github.io/a3mal-noor/
- أندرويد مباشرة: https://github.com/ashumar23/a3mal-noor/releases/latest/download/A3mal-Noor.apk

## البنية
- `app/src/main/assets/index.html` — الواجهة (نفس صفحة الويب)
- `MainActivity` — WebView + جسر `window.Android`
- `OverlayService` — العدّاد العائم
- `ReminderReceiver` — التذكيرات
- `site/` — صفحة التحميل وتذكيرات الآيفون (GitHub Pages)
