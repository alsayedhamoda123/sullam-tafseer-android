# خطة التطوير — إضافة المصحف والتفاسير ودروس الكلمات (سُلَّم التفسير)

## 1. الحالة الأصلية قبل التعديل
- **الحزمة (Package):** `namespace = "com.example"`, `applicationId = "com.aistudio.sullamtafsir.qrkmdp"`
- **التقنيات:** Kotlin `2.4.21`، Jetpack Compose (BOM `2026.06.01`)، Material 3، Room `2.7.0`، KSP `2.3.14`، DataStore `1.1.7`، Navigation Compose `2.8.9`، OkHttp `4.10.0`، Moshi `1.15.2`، Coil `2.7.0`، Robolectric `4.16.1`.
- **الخطوط:** Alexandria (5 أوزان ثابتة 400–800) للواجهة + Amiri Quran للآيات والكلمات القرآنية.
- **قواعد البيانات الحالية:**
  - `sullam_content.db` (`ContentDatabase`, `version = 2`, `exportSchema = false`, كان يستخدم `fallbackToDestructiveMigration` — ستُزال بالكامل).
  - `sullam_user.db` (`UserDatabase`, `version = 2`, `exportSchema = false`, كان يستخدم `fallbackToDestructiveMigration` — ستُزال بالكامل).
- **حالة Git:** المستودع ليس مهيأً كـ git repository (لا يوجد مجلد `.git`). سيتم توثيق ذلك في `REPORT.md`.
- **ملف `nour-alwird-reference.html`:** غير موجود في مساحة العمل. سيتم الحفاظ على نظام الثيمات الدلالية القائم (14 ثيمًا في `ThemePalettes.kt`).
- **نتيجة الاختبارات الأساسية:** `./gradlew :app:testDebugUnitTest --quiet` نجح (exit code 0).

---

## 2. المصادر المعتمدة والـ Commits المثبّتة
| المصدر | الرابط | الـ Commit المثبّت | الرخصة | الاستخدام |
|---|---|---|---|---|
| `hanafiakh/tafsir-api` | `https://github.com/hanafiakh/tafsir-api` | `101f8c59c4a40aff083f498a26a438d43fb7231a` | بيانات من Quranpedia (تفاصيل في `LICENSE-DATA.md`؛ إصدار `2026-12-25`) | مدمج: `muyassar`, `mukhtasar`, `siraaj` (معاني الكلمات). قابل للتحميل: `saadi`, `jalalayn` |
| `spa5k/tafsir_api` | `https://github.com/spa5k/tafsir_api` | `3dc9adbd08e899343a55ae1883fb32dc6fa2e480` | MIT | قابل للتحميل: `ar-tafsir-ibn-kathir`, `ar-tafsir-al-tabari`, `ar-tafsir-al-baghawi`, `ar-asbab-al-nuzul-al-wahidi` |
| `akg418/quraan` | `https://github.com/akg418/quraan` | `b98711e1d2839d2144ac7edfa0fc441e3dd92ea5` | بدون رخصة (`None`) | مرجع بنيوي فقط — لا يُنسخ منه محتوى دون إذن |

> **قاعدة صارمة:** جميع الآيات والتفاسير ومعاني الكلمات تُحمَّل حرفيًا بترميز UTF-8 من الـ commits المثبّتة أعلاه. لا يُولَّد ولا يُلخَّص أي نص ديني بالذكاء الاصطناعي، وما لا يوجد له معنى مفرد في «السراج» يظهر بعبارة **«لا يوجد معنى مفرد في المصدر»**.

---

## 3. تصميم قواعد البيانات والفهارس

### أ) قاعدة بيانات المصحف والتفاسير المدمجة (Read-Only): `app/src/main/assets/quran/quran_content.db`
تُبنى بواسطة السكربت `scripts/build_quran_db.py` وتُفتح للقراءة فقط عبر SQLite / `createFromAsset`:
- `surahs(id PK, name_ar, name_en, revelation_type, ayah_count, bismillah_pre)` — 114 سورة.
- `ayahs(id PK, surah, ayah, text_uthmani, text_plain_norm, UNIQUE(surah, ayah))` + Index على `(surah, ayah)` — 6236 آية.
- `ayah_words(id PK, surah, ayah, word_position, word_text, word_norm, meaning, meaning_source, meaning_norm, UNIQUE(surah, ayah, word_position))` + Index على `(surah, ayah, word_position)` — **المعرّف الثابت `surah:ayah:position`**.
- `tafsir_sources(id PK, name_ar, author_ar, is_bundled, is_default, repo_url, pinned_commit, license_note, approx_size_mb, slug)`.
- `tafsir_entries(id PK, source_id, surah, ayah, text, text_norm, UNIQUE(source_id, surah, ayah))` + Index على `(surah, ayah)` و `(source_id, surah, ayah)` — المدمج: `muyassar` (افتراضي), `mukhtasar`, `siraaj`.
- جداول البحث النصي السريع (FTS4 على نصوص مطبّعة بدون تشكيل):
  - `ayahs_fts`
  - `tafsir_fts`
  - `words_fts`

### ب) حزم التفاسير القابلة للتحميل (On-Demand via WorkManager)
- تُخزَّن محليًا في `filesDir/tafsir_packs/{sourceId}.db` (قاعدة SQLite مستقلة لكل تفسير: `tafsir_entries` + `tafsir_fts` + جدول `meta` لحالة التقدم والـ SHA-256 والسور المحمّلة).
- التحميل يدعم: شريط تقدم حي، استئناف السور المتبقية (resumable checkpoint per surah) + HTTP Range للروابط المباشرة، تحقق SHA-256، وإمكانية الحذف الكامل، ويعمل أوفلاين بالكامل بعد التحميل.

### ج) ترقية قواعد البيانات الحالية (بدون `fallbackToDestructiveMigration`)
- **`ContentDatabase` (`sullam_content.db`): `v2 → v3`**
  - إزالة `fallbackToDestructiveMigration`.
  - إضافة `MIGRATION_2_3` آمنة تحفظ كل الدورات والوحدات والدروس الحالية.
- **`UserDatabase` (`sullam_user.db`): `v2 → v3`**
  - إزالة `fallbackToDestructiveMigration`.
  - إضافة `MIGRATION_2_3` لإنشاء الجداول الجديدة دون المساس بأي بيانات سابقة:
    - `quran_bookmarks(id PK, surah, ayah, word_id, note_text, created_at)` + Index على `(surah, ayah)`.
    - `word_lesson_progress(lesson_id PK, surah, lesson_index, is_completed, words_viewed_count, total_words, completed_at)`.
    - `seen_words(word_id PK, seen_at, action)`.
    - `downloaded_tafsir_packs(source_id PK, status, progress_percent, file_path, sha256, size_bytes, downloaded_surahs, updated_at)`.
    - `ayah_reflections(id PK, surah, ayah, text, updated_at)` + Unique Index على `(surah, ayah)`.

---

## 4. خطة التعديلات والملفات

### ملفات جديدة
- `scripts/build_quran_db.py` — تحميل من الـ commits المثبّتة، تطبيع عربي مطابق لـ `ArabicNormalizer.kt`، ربط كلمات السراج حرفيًا، بناء FTS4، تحقق 114/6236، إنتاج `quran_content.db` و `tafsir_manifest.json` و `scripts/build_report.json`.
- `app/src/main/java/com/example/core/quran/QuranModels.kt`
- `app/src/main/java/com/example/core/quran/QuranDatabaseHelper.kt`
- `app/src/main/java/com/example/core/quran/QuranRepository.kt`
- `app/src/main/java/com/example/core/quran/TafsirDownloadWorker.kt`
- `app/src/main/java/com/example/core/quran/TafsirDownloadManager.kt`
- `app/src/main/java/com/example/feature/quran/QuranViewModel.kt`
- `app/src/main/java/com/example/feature/quran/SurahListScreen.kt`
- `app/src/main/java/com/example/feature/quran/QuranReaderScreen.kt`
- `app/src/main/java/com/example/feature/quran/WordDetailScreen.kt`
- `app/src/main/java/com/example/feature/quran/WordLessonsScreen.kt`
- `app/src/main/java/com/example/feature/quran/PostSessionWordDialog.kt`
- `app/src/main/java/com/example/feature/search/QuranSearchScreen.kt`
- `app/src/test/java/com/example/QuranFeaturesRobolectricTest.kt`
- `REPORT.md`

### ملفات تُعدَّل
- `gradle/libs.versions.toml` و `app/build.gradle.kts` (إضافة `androidx.work:work-runtime-ktx` فقط).
- `app/src/main/java/com/example/core/database/ContentDatabase.kt` (`v2 → v3`, `MIGRATION_2_3`).
- `app/src/main/java/com/example/core/database/UserDatabase.kt` (`v2 → v3`, `MIGRATION_2_3`, كيانات وDAO الجداول الجديدة).
- `app/src/main/java/com/example/core/preferences/PreferencesRepository.kt` (إعدادات بطاقة معنى جديد، الزخرفة، التفسير الافتراضي، ترتيب/إخفاء التبويبات، آخر موضع قراءة، آخر كلمة جلسة معروضة).
- `app/src/main/java/com/example/core/di/AppContainer.kt`.
- `app/src/main/java/com/example/feature/main/MainViewModel.kt` (توصيل الإعدادات الجديدة ومشغّل بطاقة «معنى جديد»).
- `app/src/main/java/com/example/ui/SullamApp.kt` (الشريط السفلي: الدروس، المصحف، البحث، المحفوظات، الإعدادات + المسارات الجديدة، مع إبقاء جميع الميزات القديمة متاحة).
- `app/src/main/java/com/example/feature/bookmarks/BookmarksScreen.kt` (عرض محفوظات المصحف بجانب الملاحظات والبطاقات والمحفوظات السابقة).
- `app/src/main/java/com/example/feature/settings/SettingsAndAppearanceScreens.kt` (إعدادات التفسير الافتراضي وترتيب التبويبات وإدارة التنزيلات والزخرفة وبطاقة معنى جديد وتصدير الكلمات JSON).
- `app/src/main/res/values/strings.xml`.

---

## 5. الاختبارات المطلوبة
1. اختبار ترقية Room من `v2` إلى `v3` (`UserDatabase.MIGRATION_2_3` و `ContentDatabase.MIGRATION_2_3`) مع التأكد من بقاء البيانات القديمة سليمة.
2. اختبار سلامة `assets/quran/quran_content.db` (114 سورة، 6236 آية، معرّف `surah:ayah:position`، نصوص الميسّر والمختصر والسراج، ورسالة «لا يوجد معنى مفرد في المصدر»).
3. اختبار البحث النصي FTS4 وتطبيع العربية (بدون تشكيل، توحيد الألف والهمزات والياء والتاء المربوطة).
4. اختبار اختيار كلمة «معنى جديد» بعد الجلسة بدون تكرار وحتى نفاد القائمة، ومنع التكرار عند التدوير أو العودة.
5. اختبار تجميع دروس الكلمات (5–7 كلمات غريبة لكل درس، حالات مقفل/متاح/مكتمل) وتصدير JSON.
