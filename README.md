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

## GitHub-এ আপলোড ও APK ডাউনলোড

এই রিপোতে `.github/workflows/build-apk.yml` আগে থেকেই সেট করা আছে। পিসিতে Android Studio ইনস্টল করতে হবে না—GitHub নিজেই APK বিল্ড করে দেবে:

```powershell
git init
git add .
git commit -m "Fahmusic standalone Android APK"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/fahmusic.git
git push -u origin main
```

Push করার পর:
1. GitHub রিপোর **Actions** ট্যাবে যান।
2. **Build Standalone Android APK** রানটি শেষ হলে **Fahmusic-Standalone-APK** থেকে `app-debug.apk` ডাউনলোড করে ফোনে ইনস্টল করুন।
3. **GitHub Release**-এ রাখতে চাইলে ট্যাগ পুশ করুন:
   ```powershell
   git tag v1.0.0
   git push origin v1.0.0
   ```

---

## ফোল্ডার কাঠামো

- `android-app/` — **মূল স্ট্যান্ডঅ্যালোন অ্যান্ড্রয়েড অ্যাপ (Kotlin + Jetpack Compose + NewPipeExtractor + Media3)**
- `.github/workflows/build-apk.yml` — GitHub Actions স্বয়ংক্রিয় APK বিল্ড ও রিলিজ
- `frontend/` ও `backend/` — ভবিষ্যতে ওয়েবসাইট সংস্করণ বানানোর জন্য সংরক্ষিত
