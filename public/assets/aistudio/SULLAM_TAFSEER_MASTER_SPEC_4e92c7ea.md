# Sullam Tafsir — المواصفة المرجعية الشاملة للمطوّر (Master Developer Spec)

**المنتج:** سُلَّم التفسير (Sullam Tafsir)  
**المنصة:** Android — Kotlin + Jetpack Compose + Material 3 + Hilt + Room + DataStore  
**المعمارية:** Clean Architecture + MVVM / MVI  
**الاتجاه:** Arabic RTL-first  
**الإصدار:** 1.0 (مرجع بناء التطبيق من الصفر)

> **الغرض من هذه الوثيقة:** تجميع كل المتطلبات الوظيفية وغير الوظيفية، معمارية المنظومة، نظام الحزم والـ Offline، نظام البلوكات، محرك الأسئلة (31 نوعاً)، الشاشات، **ونظام الثيمات الإسلامي المتكامل (12 ثيماً)** في ملف واحد واضح وقابل للتنفيذ مباشرة من قبل أي مبرمج أو وكيل برمجة.

---

## 1. هوية المنتج والمبادئ الأساسية

**Sullam Tafsir** هو **تطبيق تعلّم للمستخدم النهائي (Learning-first Consumer App)** ضمن منظومة Sullam — وليس منصة إنشاء أو تحرير محتوى.

- **ممنوع داخل التطبيق:**
  - إنشاء أو تعديل Courses أو Lessons أو Questions من واجهة المستخدم.
  - تعديل Question schema.
  - الاعتماد على قاعدة بيانات أو سيرفر `Sullam Content Studio`.
  - الاعتماد على وجود ملف `.sullam` في مجلد Downloads بعد التثبيت.
  - استخدام AI Import في الإصدار الأول (الـ AI يعمل في Content Studio فقط لتوليد المحتوى وتصديره كحزمة `.sullam`).
- **مطلوب في التطبيق:**
  - استيراد حزم `.sullam` الجاهزة، التحقق منها، تثبيتها ذرياً، وتشغيلها بالكامل Offline.
  - تقديم تجربة تعليمية متكاملة بالإيقاع:  
    `تعلّم → تفاعل → تقييم → تغذية راجعة → تدبّر → مراجعة → تتبع تقدّم`.

### الخصائص الإلزامية
| الخاصية | المتطلب التنفيذي |
|---|---|
| **Arabic RTL-first** | التصميم يُبنى أصلاً من اليمين لليسار، وليس ترجمة لاحقة لتصميم LTR |
| **Mobile-first** | الشاشة الأساسية هاتف محمول، مع قابلية التوسع للتابلت والويب لاحقاً |
| **Offline-first** | كل محتوى مثبّت يعمل بلا اتصال بالكامل باستثناء الروابط الخارجية (مثل YouTube) |
| **Guest-first** | لا يُشترط تسجيل حساب لبدء التعلّم؛ التخزين محلي أولاً والمزامنة اختيارية مستقبلاً |
| **هادئ ومريح بصرياً** | إيقاع تعلّم لا إيقاع لعبة؛ لا ألوان صارخة، لا اهتزازات مبالغة، لا أصوات عقابية، لا Leaderboards |
| **إسلامي الهوية** | طباعة ورموز ونبرة تربوية تحترم طبيعة القرآن والتفسير |
| **Accessible (WCAG AA)** | تباين ألوان محسوب آلياً، دعم قارئ الشاشة، أحجام لمس مناسبة، عدم الاعتماد على اللون وحده (✓/✗ + نص) |

---

## 2. المعمارية العامة ومنظومة الحزم (Ecosystem & Content Packs)

### 2.1 مخطط المنظومة ومبدأ العزل المزدوج
```text
Sullam Content Studio (Authoring / Validation / AI / Export)
                        │
                        │  .sullam package (ZIP) + Content Contract
                        ▼
        Sullam Tafsir (Runtime Consumer App)
  [Import → Validate → Preview → Atomic Install → Render → Evaluate → Progress]
```
- **الجسر الوحيد بين التطبيقين** هو **Sullam Content Contract** (`schemaVersion`, `Content Contract`, `manifest`, `Question/Block types`, `Asset refs`, `Evaluator definitions`, `Extensions`).
- **تحديث المحتوى ≠ تحديث التطبيق:** تغيير الكورس أو إضافة دروس يتم عبر حزمة `.sullam` جديدة دون إعادة بناء APK ما دام `schemaVersion` مدعوماً.
- **لا Course ID ثابت (Hard-coded):** عند التثبيت تُستخرج الكورسات تلقائياً من الحزمة وتُعرض في `Course Catalog` (يدعم تثبيت عدة حزم معاً).

### 2.2 هيكل البيانات المشترك (Content Contract Hierarchy)
```text
Course
 └── Unit
      └── Lesson
           └── Page
                └── Block (عرض / تدريب / تدبر / تنظيم)
                     └── Question (حالة خاصة من Activity Block)
                          └── QuestionAttempt (وقت التشغيل فقط — في User DB)

KnowledgeItem   (كيان مستقل؛ تربطه Questions و Lessons)
MediaAsset      (كيان مستقل؛ تستخدمه Blocks و Questions)
Assessment      (تجميعة من Questions: Practice / LessonQuiz / UnitQuiz / Exam / Review)
Manifest        (بيانات وصفية لكل حزمة تصدير)
```

### 2.3 الفصل الإلزامي لقواعد البيانات
```text
Content DB (Read-only per installed pack)       User DB (App-level Room DB)
─────────────────────────────────────────       ───────────────────────────
courses, units, lessons, pages,                 progress, lastPage, bookmarks,
blocks, questions, assessments,                 questionAttempts, reviewStates,
knowledgeItems, mediaAssets                     achievements, streaks
```
- `User DB` لا تُمسّ عند تحديث أو إعادة استيراد حزمة محتوى.
- الإعدادات وتفضيل الثيم تُحفظ في **Jetpack DataStore**.

### 2.4 صيغة حزمة المحتوى الرسمية (`.sullam`)
حاوية **ZIP** منظمة تحتوي على:
```text
manifest.json      # packId, schemaVersion, contentVersion, title, stats
content.db         # قاعدة بيانات SQLite/Room لمحتوى الحزمة
assets/            # الصور، الصوتيات، الفيديوهات المحلية
attribution.json   # المصادر والتراخيص
checksums.json     # بصمات التحقق من سلامة الملفات
```
> ملاحظة تطويرية: يمكن وضع حزم اختبار داخل `app/src/main/assets/content/` أو `test-fixtures/content/`، لكن محتوى المستخدم وقت التشغيل يعيش دائماً في `app-private/content-packs/<packId>/<version>/`.

### 2.5 مسار الاستيراد والتثبيت الذري (Atomic Install)
1. **اختيار الملف:** عبر `ACTION_OPEN_DOCUMENT` / File Picker (Downloads, Google Drive, Telegram, WhatsApp, Files, USB).
2. **التحقق (Validation Screen):**
   - الملف صالح؟
   - `schemaVersion` مدعوم؟
   - سلامة `checksums.json`؟
   - اكتمال المحتوى والمراجع (`content.db`)؟
   - وجود جميع الأصول المطلوبة في `assets/`؟
   - *عند أي فشل: لا يُثبّت أي جزء، وتظهر رسالة سبب واضحة مع خيارات `[ تحديث التطبيق ]` أو `[ إغلاق ]`.*
3. **المعاينة قبل التثبيت (Preview):** عرض الاسم، الإصدار، عدد الوحدات/الدروس/الصفحات/الأسئلة، الحجم، وحالة التحديث إن كانت هناك نسخة مثبتة (`currentVersion` → `newVersion`).
4. **التثبيت الذري (Atomic Install):**
   ```text
   Temporary staging directory → Extract → Verify checksums
       → Open content.db → Validate references → Commit install
   ```
   *عند أي فشل أثناء التثبيت: احذف مجلد `staging` وأبقِ النسخة السابقة سليمة (Rollback).*
5. **الإصدارات:** نسخة فعّالة واحدة لكل `packId` مع إمكانية الاحتفاظ المؤقت بـ `previousVersion` أثناء التحديث لضمان الاسترجاع الآمن.

---

## 3. نظام البلوكات (Unified Block System)

كل درس يُبنى من صفحات، وكل صفحة تحتوي على مجموعة **بلوكات** مرتبة وقابلة لإعادة الاستخدام (بدل بناء شاشة خاصة لكل كورس).

### 3.1 بلوكات عرض المعرفة
| النوع | الغرض والقواعد |
|---|---|
| **`quran_verse`** | عرض آية واحدة بنص قرآني معتمد ومشكول (ممنوع تعديل أو توليد النص آلياً) مع اسم السورة ورقم الآية وإجراءات صغيرة: استماع، تفسير، مفضلة، فتح السورة |
| **`quran_passage`** | عرض عدة آيات متصلة في سياق واحد مع إمكانية تمييز الآية محل الشرح وتوضيح حدود السور |
| **`quran_word_focus`** | عرض الآية كاملة مع تمييز بصري لطيف لكلمة أو تركيب داخلها؛ عند الضغط تظهر بطاقة معناها المختصر |
| **نصوص وشروحات** | `text`, `richText`, `quote`, `callout`, `summary`, `table` |
| **وسائط** | `image`, `gallery`, `audio`, `video`, `youtube` (يتطلب شبكة), `pdfLink`, `documentLink` |
| **محتوى مخصص** | `htmlCustom` — يُعرض إلزامياً داخل **WebView معزول (Sandbox + CSP)** |

### 3.2 بلوكات التدريب والتفاعل (`question`, `quiz`)
تعمل عبر محرك الأسئلة الموحّد (القسم 4 أدناه).

### 3.3 بلوكات التدبر والتأمل (`reflection`)
تساعد المتعلم على التوقف والتفكر واستخلاص المعنى الموثق:
- لا تُعامل كإجابة صحيحة أو خاطئة آلياً.
- تمييز واضح بين **التفسير المنقول الموثق** و**التأمل الشخصي**.

### 3.4 بلوكات التنظيم والتحكم
عناوين الأقسام، الفواصل (`divider`)، والتنبيهات، وإعدادات ظهور البلوك (`required`, `autoplay`, إلخ).

---

## 4. محرك الأسئلة (Question Engine & Runtime)

### 4.1 المبدأ الجوهري والفصل المعماري
- **`Question ≠ KnowledgeItem`:** الـ `KnowledgeItem` هو المعلومة (مثل: معنى كلمة "الرَّحْمَن")، والـ `Question` هو وسيلة اختبارها عبر `knowledgeItemIds[]`. هذا الربط هو أساس المراجعة المتباعدة والتعلّم التكيّفي لاحقاً.
- **الفصل الإلزامي بين العرض والتقييم:**
```text
Question Definition (بيانات ساكنة — لا تعرف كيف تُقيَّم)
         ↓
QuestionRendererRegistry  ──►  QuestionHost (واجهة موحّدة)
         ↓
Response Controller (إدخال/اختيار المستخدم)
         ↓
QuestionEvaluatorRegistry ──►  تقييم مستقل تماماً حسب evaluation.mode
         ↓
Feedback Renderer (صحيح / خطأ / جزئي / تلميح / شرح / remediation)
         ↓
QuestionAttempt (يُحفظ في User DB دون تعديل تعريف السؤال)
```

### 4.2 مكوّن `QuestionHost` الموحّد
ممنوع بناء شاشة منفصلة لكل نوع سؤال (`SingleChoiceScreen`, `MatchingScreen`...) أو كتابة `if/switch` ضخم داخل شاشة الدرس. كل سؤال يُعرض داخل:
```text
QuestionHost
 ├── ProgressHeader
 ├── PromptArea
 ├── MediaArea (text / image / audio / video — محلول محلياً)
 ├── InteractiveArea (المُختار من QuestionRendererRegistry)
 ├── HintArea
 ├── FeedbackArea
 └── PrimaryAction (تحقق / متابعة / حاول مرة أخرى)
```

### 4.3 حالات السؤال أثناء التشغيل
```text
idle → interacting → readyToSubmit → submitted → (correct | incorrect | partial) → feedback → completed
```
*(مع دعم `autoSubmit` لبعض أنواع الاختيار البسيط إذا سمح إعداد الـ Assessment بذلك.)*

### 4.4 جميع أنواع الأسئلة (31 نوعاً) وخارطة التنفيذ
| المرحلة | الأنواع | ملاحظات تنفيذية |
|---|---|---|
| **V1 — Phase A (الأساسية)** | `single_choice`, `true_false`, `multiple_choice`, `matching` (ويُدمج معه `pair_matching`), `meaning_to_word`, `word_to_meaning`, `fill_blank`, `flashcard` (Reveal) | تغطي Demo سورة الفاتحة ومفردات القرآن. `matching` يُفضّل Tap-to-match في V1 |
| **V2 — Phase B (تفاعلية ولمسية)** | `ordering`, `drag_and_drop`, `drag_the_words`, `select_missing_words`, `word_bank`, `categorization` | تعتمد على primitives مشتركة: `SortableList`, `DragDropBoard`, `WordBank` — مع **بديل النقر (Tap fallback)** لإمكانية الوصول |
| **V2 — Phase C (وسائط ونصوص متقدمة)** | `image_choice`, `audio_choice`, `short_answer`, `multiple_synonyms`, `recall` | مع تحسين التطبيع العربي وإعادة/إبطاء الصوت في `audio_choice` |
| **Future — Phase D** | `video_choice`, `mark_the_words`, `hotspot`, `context_question`, `reading_comprehension`, `arrange_sentence`, `sequence`, `numerical_answer`, `calculated_question`, `essay`, `speaking` | تتطلب بنية تحتية مستقبلية (مجموعات أسئلة، محرك حساب، تقييم بشري، تعرّف صوتي) |

**التدرّج التعليمي (Scaffolding):**  
`Recognition → Single Choice → Matching → Word Bank → Fill Blank → Free Recall → Production / Speaking`

### 4.5 أوضاع التقييم (`EvaluatorConfig.mode`)
| Mode | الاستخدام | ملاحظات |
|---|---|---|
| `exactMatch` | `single_choice`, `true_false` | مقارنة مباشرة بمعرّف الخيار الصحيح |
| `multipleAcceptedAnswers` | `fill_blank`, `multiple_synonyms` | `params.acceptedValues: string[]` |
| `normalizedText` | أي إجابة نصية عربية | **إلزامي:** إزالة التشكيل، توحيد الألف والهمزات، تقليم المسافات |
| `caseInsensitive` | نصوص لاتينية مستقبلاً | محفوظ للعمومية |
| `partialCredit` | `multiple_choice` متعدد الإجابات | عرض أن الإجابة جزئية وعدم معاملتها كنجاح كامل |
| `ordering` | `ordering`, `arrange_sentence` | مقارنة تسلسل كامل أو LCS |
| `multiSelect` | `multiple_choice`, `categorization` | تطابق مجموعات (Set comparison) |
| `numericalTolerance` | `numerical_answer` (Future) | `params.tolerance` |
| `rubric` | `essay` (Future) | مراجعة بشرية أو AI-assisted |

### 4.6 التغذية الراجعة (Feedback)، الإعادة، ونموذج المحاولة
- **حقول `feedback`:** `correct`, `incorrect`, `partial`, `hint` (قبل الإجابة، لا يكشف الحل), `explanation` (بعد الإجابة في منطقة مستقلة), `remediation` (رابط `linkedLessonId` أو `linkedKnowledgeItemId`).
- **نبرة الرسائل:** هادئة ومحترمة (`✓ أحسنت` / `ليس بعد — الإجابة الصحيحة...` / `إجابة جزئية: أصبت في 2 من 3`). ممنوع الأحمر الصارخ أو الاهتزاز المبالغ أو الأصوات العقابية.
- **سلوك الإعادة (`retryBehavior`):** `noRetry` · `retryUnlimited` · `retryLimited` (مع `retriesAllowed`).
- **حقول مستقبلية جاهزة في المخطط (بدون كسر للتوافق):** `difficulty (easy|medium|hard)`، `randomizeOptions`، `questionPool`، `variants`.
- **نموذج المحاولة (`QuestionAttempt`):**
  `questionId`, `sessionId`, `startedAt`, `submittedAt`, `response`, `evaluationResult`, `score`, `feedbackShown`, `retryIndex`.

### 4.7 أنواع التقييم المُجمَّع (`Assessment Types`)
| النوع | Timed | Scored | Pass Threshold | Feedback | ملاحظات |
|---|---|---|---|---|---|
| **Practice** | لا | اختياري | لا | فوري | داخل الدرس، بلا ضغط، إعادة غير محدودة |
| **Lesson Quiz** | لا عادة | نعم | اختياري | فوري أو نهاية الدرس | يقيس الفهم قبل الانتقال |
| **Unit Quiz** | اختياري | نعم | نعم عادة | نهاية الاختبار | يحدد إكمال الوحدة رسمياً |
| **Exam** | نعم | نعم | نعم | مؤجّل (بعد التسليم) | محاولة واحدة عادة |
| **Review** | لا | لا | لا | فوري | مبني على `KnowledgeItems` ضعيفة الإتقان |

### 4.8 جدول الربط (Content Studio → Sullam Tafsir)
| حقل Contract | يقابله في Runtime |
|---|---|
| `type` | اختيار Composable من `QuestionRendererRegistry` |
| `prompt` | `PromptArea` |
| `media` | `MediaArea` |
| `options` | `InteractiveArea` |
| `answerKey` + `evaluation` | `QuestionEvaluatorRegistry` |
| `feedback` | `FeedbackRenderer` |
| `retryBehavior` | `RetryController` |
| `knowledgeItemIds` | طبقة المراجعة (`ReviewLayer` / FSRS) |
| `difficulty` | `LearningEngine` |
| `randomizeOptions` | ترتيب الخيارات وقت التشغيل |

---

## 5. الشاشات ورحلة المستخدم (Screens & Navigation)

```text
Splash
 └─ Onboarding (أول تشغيل فقط — 2-3 شاشات — قابل للتخطي — بلا تسجيل إلزامي)
     └─ MainShell (Bottom Navigation)
         ├─ Home (الرئيسية)
         ├─ Path / Courses (المسار والوحدات والدروس)
         ├─ Review (المراجعة المتباعدة + الأخطاء)
         ├─ Progress (التقدّم والإنجازات والملف الشخصي)
         └─ Settings (الإعدادات + إدارة المحتوى + المظهر)
```

| الشاشة | المحتوى والسلوك الأساسي |
|---|---|
| **Splash** | شعار + مؤشر تحميل خفيف + تحقق من المحتوى المثبّت محلياً (بلا محتوى تسويقي) |
| **Onboarding** | (1) ترحيب وهدف التطبيق، (2) اختيار المستوى (مبتدئ/متوسط)، (3) بدء أول درس مباشرة + زر "تخطي" |
| **Home** | بطاقة **"أكمل من حيث توقفت"** بالأعلى + قائمة الكورسات + المراجعات المستحقة + تذكير لطيف بالاستمرارية (Streak اختياري بلا ضغط) |
| **Course Detail** | الغلاف، العنوان، الوصف، المؤلف، المستوى، المدة، عدد الوحدات/الدروس، شريط التقدّم العام، قائمة الوحدات (مكتملة / قيد التقدّم / مقفلة اختيارياً حسب `prerequisites`) |
| **Unit Detail** | عنوان ووصف الوحدة + قائمة الدروس بالترتيب وحالتها (لم يبدأ / قيد التقدّم / مكتمل) + **Unit Quiz** إن وُجد |
| **Lesson Player** | تسلسل صفحات مرن (`تعلّم → تفاعل → تعلّم → تفاعل → تدبّر → خلاصة`) · مؤشر تقدّم نقطي (`● ● ○ ○`) · تنقّل خطي التالي/السابق · منع تخطي سؤال `required: true` دون محاولة · **حفظ تلقائي للموضع (Autosave)** عند الخروج أو المقاطعة |
| **Lesson Complete** | ملخص أداء مختصر (عدد الإجابات الصحيحة) + تحديث فوري للتقدّم (`Lesson → Unit → Course`) + أزرار: **التالي** / **مراجعة الدرس** / **العودة للوحدة** |
| **Tafsir Room** *(ميزة موصى بها)* | مساحة قراءة هادئة للآيات مع التفسير والمفردات والحفظ للمفضلة |
| **Review & Mistakes** | V1: قائمة `KnowledgeItems` الضعيفة أو التي أخطأ فيها المستخدم · V2: جدولة متباعدة (**FSRS** / SM-2 مبسّط) + بطاقات Flashcard/Recall |
| **Progress & Achievements** | تقدّم على 4 مستويات (Page/Lesson/Unit/Course)، وقت التعلّم، آخر نشاط، وشارات هادئة غير تنافسية (لا Leaderboards) |
| **Content Manager (`Downloads`)** | استيراد `.sullam`، شاشة الفحص والتحقق، شاشة المعاينة، تحديث/حذف الحزم، عرض الإصدار والحجم وتاريخ التثبيت |
| **Settings** | اللغة، حجم خط القرآن، وضع القراءة المريحة، إدارة المحتوى، التنبيهات، حول التطبيق/التراخيص، والدخول لـ **`AppearanceScreen`** |
| **AppearanceScreen** | واجهة اختيار الثيم من بين الـ **12 ثيماً** مع فلتر سريع ومعاينة مصغّرة وحفظ فوري عبر DataStore (تفاصيلها في القسم 6) |

---

## 6. نظام الثيمات الإسلامي المتكامل (Jetpack Compose + Material 3)

يحتوي التطبيق على **12 ثيماً احترافياً (6 داكنة + 6 فاتحة)** مبنية على بنية مركزية واحدة.

### 6.1 نموذج الألوان الموحّد (`AppThemePalette`)
```kotlin
package com.sullam.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * حساب التباين التلقائي وفق WCAG Relative Luminance.
 * ممنوع كتابة لون نص ثابت على أي زر أو شارة أو FAB أو Switch.
 */
fun onColorFor(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF0F172A) else Color.White

@Immutable
data class AppThemePalette(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
) {
    val onAccent: Color get() = onColorFor(accent)
    val onSuccess: Color get() = onColorFor(success)
    val onWarning: Color get() = onColorFor(warning)
    val onError: Color get() = onColorFor(error)
    val onInfo: Color get() = onColorFor(info)
    val onBackground: Color get() = onColorFor(background)
    val onSurface: Color get() = onColorFor(surface)
}
```

### 6.2 الثيمات الـ 12 الكاملة (6 داكنة + 6 فاتحة)

#### الثيمات الداكنة (`isDark = true`)
| # | `id` | الاسم العربي | `background` | `surface` | `surfaceHigh` | `border` | `textPrimary` | `textSecondary` | `accent` | `success` | `warning` | `error` | `info` |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | `emerald_night` | **ليل زمردي** | `#0B1512` | `#12211C` | `#192D26` | `#244036` | `#ECFDF5` | `#9CAEA7` | `#34D399` | `#22C55E` | `#F59E0B` | `#F87171` | `#38BDF8` |
| 2 | `midnight_mosque` | **سماء المئذنة** | `#0B1120` | `#111A2E` | `#1A2540` | `#263554` | `#F1F5F9` | `#94A3B8` | `#60A5FA` | `#34D399` | `#FBBF24` | `#FB7185` | `#38BDF8` |
| 3 | `obsidian_gold` | **ذهب الأندلس** | `#121110` | `#1C1A17` | `#26231E` | `#3A352C` | `#FAF5EB` | `#B5AA99` | `#D4AF37` | `#4ADE80` | `#F59E0B` | `#F87171` | `#60A5FA` |
| 4 | `deep_teal` | **ياقوت القيروان** | `#071618` | `#0E2326` | `#153236` | `#21484D` | `#ECFEFF` | `#94B4B8` | `#2DD4BF` | `#34D399` | `#FBBF24` | `#FB7185` | `#38BDF8` |
| 5 | `plum_manuscript` | **مخطوط أرجواني** | `#130E1A` | `#1D1628` | `#281E37` | `#3D2E52` | `#F5F3FF` | `#B2A6C4` | `#A78BFA` | `#4ADE80` | `#FBBF24` | `#FB7185` | `#60A5FA` |
| 6 | `night_cedar` | **أرز الليل** | `#11140E` | `#191F15` | `#232B1D` | `#34402B` | `#F4F7EE` | `#A5B09A` | `#9CCC65` | `#4ADE80` | `#EAB308` | `#F87171` | `#38BDF8` |

#### الثيمات الفاتحة (`isDark = false`)
| # | `id` | الاسم العربي | `background` | `surface` | `surfaceHigh` | `border` | `textPrimary` | `textSecondary` | `accent` | `success` | `warning` | `error` | `info` |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 7 | `parchment_emerald` | **رقّ زمردي** | `#F7F5EE` | `#FFFFFF` | `#EDE9DD` | `#D8D2C2` | `#132A23` | `#52665F` | `#1F6E54` | `#15803D` | `#B45309` | `#B91C1C` | `#0369A1` |
| 8 | `ivory_gold` | **عاج وذهب** | `#FBF8F1` | `#FFFFFF` | `#F2ECE0` | `#DFD6C3` | `#1F1A12` | `#665B4B` | `#A67C1E` | `#15803D` | `#B45309` | `#B91C1C` | `#1D4ED8` |
| 9 | `andalus_sand` | **رمال الأندلس** | `#F8F2EC` | `#FFFFFF` | `#EFE5DB` | `#DACBBD` | `#261B15` | `#6B584E` | `#B4532A` | `#15803D` | `#B45309` | `#B91C1C` | `#0369A1` |
| 10 | `fajr_sky` | **نور الفجر** | `#F3F6FB` | `#FFFFFF` | `#E7EDF6` | `#CFD9E8` | `#0F172A` | `#475569` | `#1D4ED8` | `#15803D` | `#B45309` | `#B91C1C` | `#0284C7` |
| 11 | `olive_garden` | **روضة الزيتون** | `#F4F6F0` | `#FFFFFF` | `#E7ECE0` | `#D0D8C5` | `#1C2415` | `#55614A` | `#4D6B2A` | `#15803D` | `#B45309` | `#B91C1C` | `#0369A1` |
| 12 | `damascus_rose` | **ورد دمشق** | `#FBF5F6` | `#FFFFFF` | `#F2E6E9` | `#DFCCD1` | `#2A141A` | `#6E4E57` | `#8F2D4E` | `#15803D` | `#B45309` | `#B91C1C` | `#1D4ED8` |

> **الربط مع Material 3:** استخدم `darkColorScheme` عندما `isDark == true` و`lightColorScheme` عندما `isDark == false`، وعيّن `primary = palette.accent`، و`onPrimary = palette.onAccent`، و`background/surface/surfaceVariant = background/surface/surfaceHigh`، و`outline = border`، و`error = error`، و`onError = onError`. ووفّر كائن `AppThemePalette` كاملاً عبر `LocalAppThemePalette = staticCompositionLocalOf { ... }`.

### 6.3 قاعدة الاستخدام الصارمة (Strict Rules)
1. **ممنوع أي كود لون Hex ثابت** داخل الشاشات أو المكونات (`Color(0xFF...)` محصورة فقط داخل ملف `ThemePalettes.kt` و`Color(0xFF0F172A)`/`Color.White` داخل `onColorFor`).
2. كل زر ممتلئ (`Button`) أو شارة (`Badge/Chip`) أو `FAB` أو `Switch` يقرأ لونه من `palette.accent` ولون نصه/أيقونته من `onColorFor(background)` (أو `palette.onAccent` / `onSuccess` / `onWarning` / `onError` / `onInfo`).
3. **ثبات الثيم المختار:** نفس الثيم الذي يختاره المستخدم يُطبّق على **جميع الشاشات الفرعية** دون تغيير اللون حسب القسم أو نوع العلم الشرعي.

### 6.4 واجهة اختيار الثيم والحفظ (`AppearanceScreen`)
- **فلتر سريع أعلى الشاشة:** `الكل` / `داكن` / `فاتح` (Filter Chips / Segmented Control).
- **بطاقات معاينة مصغّرة (Grid):** كل بطاقة تعرض:
  - الخلفية (`background`) وبطاقة داخلية (`surface`).
  - دوائر/أشرطة الألوان الأربعة الأساسية (`accent`, `success`, `warning`, `info`).
  - نموذج مصغّر لنص/آية أو كود/سطر قراءة بلون `textPrimary` و`textSecondary`.
  - الاسم بالعربية والإنجليزية + علامة اختيار واضحة للثيم النشط.
- **الحفظ الفوري عبر DataStore:** حفظ `theme_id` في Preferences DataStore وتطبيق التغيير لحظياً عبر `StateFlow` بدون إعادة تشغيل التطبيق.

---

## 7. الأداء، الأمان، والتعامل مع الأخطاء (NFRs)

| البُعد | المتطلب |
|---|---|
| **الأداء** | فتح درس مثبّت محلياً في **< 1 ثانية** على جهاز متوسط |
| **سؤال/بلوك غير مدعوم** | **لا Crash أبداً**؛ يعرض رسالة محكومة (`هذا النشاط يحتاج إلى إصدار أحدث من التطبيق`) ويسجّل `unsupportedType`, `questionId`, `packId`, `version` |
| **وسائط مفقودة/فاشلة** | Placeholder واضح + إمكانية Retry بدون انهيار |
| **حزمة معطوبة أو تحديث فاشل** | حذف `staging` والإبقاء على النسخة السابقة سليمة |
| **انقطاع الإنترنت** | كل المحتوى المحلي يعمل؛ YouTube/الروابط الخارجية تعرض حالة "غير متاح Offline" بلطف |
| **أمان `htmlCustom`** | WebView معزول (**Sandbox + CSP**)؛ ممنوع الوصول لملفات المستخدم أو User DB أو native APIs أو شبكة غير مصرح بها |
| **الخصوصية** | بيانات التقدّم والمحاولات محلية تماماً، بلا تتبع بدون إذن |
| **التوطين (i18n)** | بنية النصوص تدعم تعدد اللغات حتى لو V1 عربي فقط |
| **خارج النطاق (Out of Scope)** | التأليف من التطبيق، المشاركة الاجتماعية/Leaderboards، Course Marketplace، الدفع/الاشتراكات |

---

## 8. هيكل المشروع المقترح وترتيب التنفيذ

```text
app/src/main/kotlin/com/sullam/
├── core/
│   ├── designsystem/    # AppThemePalette, ThemePalettes (12), onColorFor, SullamTheme, Components
│   ├── preferences/     # DataStore (themeId, fontSize, onboardingDone)
│   ├── model/           # ContentContract models, Question, Assessment, KnowledgeItem
│   ├── content/         # .sullam Installer, Validator, Staging, ContentDatabase, AssetResolver
│   ├── database/        # UserDatabase (Progress, Attempts, Bookmarks, ReviewState)
│   ├── common/          # ArabicNormalizer, Dispatchers, Result
│   ├── question/        # QuestionHost, RendererRegistry, EvaluatorRegistry, Primitives, Renderers
│   ├── review/          # FsrsReviewScheduler, ReviewSessionManager
│   └── learning/        # LearningPathEngine, UnlockRules
└── feature/
    ├── splash/  onboarding/  home/  path/  lesson/
    ├── tafsirroom/  review/  progress/  downloads/  settings/ (AppearanceScreen)
```

### ترتيب التنفيذ الموصى به
1. **الأساس:** `core/designsystem` (الـ 12 ثيماً + `onColorFor` + `SullamTheme`) + `core/preferences` (DataStore) + `AppearanceScreen`.
2. **العقود والتخزين:** `core/model` + `core/content` (`.sullam` atomic install & validation) + `core/database` (`User DB`).
3. **المحرك:** `ArabicNormalizer` + `QuestionHost` + `RendererRegistry` + `EvaluatorRegistry` + أنواع V1 الثمانية.
4. **الشاشات الأساسية:** `Splash` → `Onboarding` → `Home` → `Course/Unit` → `LessonPlayer` → `LessonComplete` → `Downloads` → `Settings`.
5. **المراجعة والتوسع:** `Review` (FSRS) + `Progress/Achievements` + أنواع V2 (Phase B/C).

### معايير القبول النهائية (Definition of Done)
- استيراد ملف `.sullam` صالح ← Validate ← Preview ← Atomic Install ← ظهور الكورس ← تشغيل الدرس Offline ← عرض وتقييم الأسئلة ← حفظ التقدّم منفصلاً عن المحتوى.
- نجاح جميع الـ Fixtures المشتركة (`/question-fixtures/*.json`) في: `Validate → Export → Import → Render → Evaluate → Feedback`.
- فشل التحقق أو انقطاع التثبيت أو وجود سؤال/أصل غير مدعوم لا يسبب Crash ولا يفسد البيانات المثبتة.
- عدم وجود أي لون Hex ثابت في أي شاشة أو مكوّن، وتطبيق نفس الثيم المختار في جميع الشاشات بتبديل فوري محفوظ في DataStore.
- أول Demo مستهدف: كورس **تفسير القرآن للمبتدئين** ← وحدة **سورة الفاتحة** ← 3–5 دروس (تعريف، معاني كلمات، Single Choice + Matching + Fill Blank، وقفة تدبرية، خلاصة).
