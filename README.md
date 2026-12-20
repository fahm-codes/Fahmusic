# Fahmusic 🎵 (APK First — স্ট্যান্ডঅ্যালোন বাংলা মিউজিক ও বেতার)

সম্পূর্ণ ফ্রি, **কোনো সার্ভার বা পিসি ছাড়াই** সরাসরি অ্যান্ড্রয়েড ফোনে চলা বাংলা মিউজিক ও বেতার অ্যাপ!
**অরিজিনাল ডিজাইন:** Midnight Indigo + Warm Sunset Coral/Amber (`#FF6B4A → #FFB347`) — ভিনাইল ডিস্ক ও ফ্লোটিং গ্লাস ক্যাপসুল প্লেয়ার।

---

## APK-তে যা যা আছে (`android-app/`)

- **সার্ভার ছাড়াই YouTube সার্চ ও স্ট্রিমিং:** `NewPipeExtractor` সরাসরি ফোনের ভেতর থেকেই অডিও আনে
- **ব্যাকগ্রাউন্ড প্লে ও লক-স্ক্রিন কন্ট্রোল:** `Media3 ExoPlayer` + `MediaSessionService` (স্ক্রিন বন্ধ থাকলেও গান বাজে)
- **বেতার মোড:**
  - *অটো-বেতার:* একটা গান শেষ হলে একই ধরনের পরের গান নিজে থেকেই চলবে
  - *লাইভ বাংলা বেতার:* বাংলাদেশ বেতার, ঢাকা এফএম, বাংলা ক্লাসিক হিটস ও লোফাই স্ট্রিম
- **অফলাইন ডাউনলোড:** অ্যাপের ভেতর অফলাইনে সেভ হয় + ফোনের `Music/Fahmusic` ফোল্ডারেও কপি থাকে
- **প্লেলিস্ট, লাইক ও সম্প্রতি শোনা গান:** ফোনেই সেভ থাকে (লগইন ছাড়াই, শূন্য খরচে)
- **সিঙ্ক করা লিরিক্স:** LRCLIB থেকে অটো-হাইলাইট লিরিক্স
- **স্লিপ টাইমার, শাফেল, রিপিট ও কিউ**

---

## v1.1.0 release ও পরের in-app updates

App version `1.1.0` (`versionCode 2`)। Branch push-এ তৈরি `app-debug.apk` শুধু পরীক্ষার জন্য; release install/update-এর জন্য স্থায়ী signing key দিয়ে তৈরি APK ব্যবহার করুন।

### একবার release keystore তৈরি

Windows PowerShell-এ চালান; command-টি keystore password চাইবে:

```powershell
keytool -genkeypair -v -keystore "$HOME\fahmusic-release.jks" -alias fahmusic -keyalg RSA -keysize 2048 -validity 10000
$env:FAHMUSIC_KEYSTORE_BASE64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\fahmusic-release.jks"))
Set-Clipboard -Value $env:FAHMUSIC_KEYSTORE_BASE64
```

GitHub repository → **Settings → Secrets and variables → Actions**-এ এই secrets যোগ করুন:

- `FAHMUSIC_KEYSTORE_BASE64` — উপরের PowerShell variable-এর মান
- `FAHMUSIC_KEYSTORE_PASSWORD` — keystore password
- `FAHMUSIC_KEY_ALIAS` — `fahmusic`
- `FAHMUSIC_KEY_PASSWORD` — key password

Keystore-এর নিরাপদ backup রাখুন; `.jks`/`.keystore` ফাইল repository-তে commit করবেন না। এই একই key সব ভবিষ্যৎ release-এ লাগবে।
প্রতিটি নতুন release-এ `android-app/app/build.gradle.kts`-এর `versionCode` বাড়ান এবং `versionName` আপডেট করুন; `applicationId` ও signing key অপরিবর্তিত রাখুন।

### v1.1.0 release করা

Secrets যোগ করার পর:

```powershell
git tag v1.1.0
git push origin v1.1.0
```

Actions release-signed APK তৈরি করে GitHub Release-এ attach করবে। v1.0.0-এর debug signing key পাওয়া না গেলে, v1.0.0 একবার uninstall করে v1.1.0 install করতে হবে; সেই v1.0.0-এ update checker নেই, তাই সেটি in-app notification পাবে না। v1.1.0 এবং পরের compatible installs startup-এ নতুন release check করে in-app prompt দেখাবে। Update-এর সময় uninstall না করে Android installer-এর **Update** prompt-টি ব্যবহার করুন—app data তখনই বজায় থাকবে।

---

## ফোল্ডার কাঠামো

- `android-app/` — **মূল স্ট্যান্ডঅ্যালোন অ্যান্ড্রয়েড অ্যাপ (Kotlin + Jetpack Compose + NewPipeExtractor + Media3)**
- `.github/workflows/build-apk.yml` — GitHub Actions স্বয়ংক্রিয় APK বিল্ড ও রিলিজ
- `frontend/` ও `backend/` — ভবিষ্যতে ওয়েবসাইট সংস্করণ বানানোর জন্য সংরক্ষিত
