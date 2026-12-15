# CoC Tracker (Android, Kotlin + Compose)

প্লেয়ার/ক্ল্যান দেখায় এবং TH অনুযায়ী ট্রুপ, স্পেল, হিরো, সিজ, পেটের `বর্তমান/ম্যাক্স` লেভেল দেখায়।
ম্যাক্স লেভেলের ডেটা: `app/src/main/assets/data/*.json`

## সেটআপ
1. https://developer.clashofclans.com এ কী তৈরি করুন এবং IP হিসেবে দিন `45.79.218.79`
   (RoyaleAPI প্রক্সি; ব্যবহারের আগে https://docs.royaleapi.com/proxy এ IP মিলিয়ে নিন)
2. টোকেন দিন:
   - GitHub Actions: Repo → Settings → Secrets → `COC_TOKEN`
   - লোকাল বিল্ড: `local.properties` ফাইলে `COC_TOKEN=আপনার_টোকেন`
3. GitHub-এ পুশ করলে Actions থেকে `app-debug.apk` আর্টিফ্যাক্ট পাবেন।

## মনে রাখবেন
- টোকেন APK-র ভেতরে থাকে, কেউ APK খুললে বের করতে পারে। তাই ব্যক্তিগত/ছোট গ্রুপে ব্যবহার করুন, পাবলিক রিলিজের আগে নিজের সার্ভার প্রক্সি বানান।
- গেম আপডেটে নতুন লেভেল এলে JSON ফাইল আপডেট করতে হবে।
- সুপার ট্রুপ ও বিল্ডার বেস আপাতত দেখানো হয় না, কারণ JSON-এ ডেটা নেই।
