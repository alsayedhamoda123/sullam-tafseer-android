# SULLAM ECOSYSTEM ARCHITECTURE

**الغرض:** الصورة المعمارية الشاملة التي تربط كل الوثائق السابقة، بالإضافة إلى رحلة المستخدم النهائي الكاملة، المتطلبات غير الوظيفية والوظيفية، وتقرير القرارات النهائية.

---

## 1. المخطط العام (Ecosystem Diagram)

```
                              SULLAM
                                 |
                +----------------+-----------------+
                |                                   |
        Sullam Tafsir                    Sullam Content Studio
    (Learning-first, Consumer)           (Authoring-first, Internal)
                |                                   |
                +----------------+-----------------+
                                 |
                    SULLAM CONTENT CONTRACT
                    (المخطط المشترك، لا منطق برمجي)
                                 |
              Courses / Units / Lessons / Pages /
              Blocks / Questions / Assessments /
              Knowledge Items / Media Assets
                                 |
                    Export Package (.sullam)
                                 |
                +----------------+-----------------+
                |                                   |
        Import → Sullam Tafsir              أرشفة / نسخ احتياطي /
        (تثبيت واستهلاك)                    نقل بين بيئات الفريق
                                 |
                          Future Apps
        (Sullam Fiqh, Sullam Tajweed, Sullam Hadith,
         Sullam Programming, Sullam Mathematics, Sullam Languages...)
        — تستهلك نفس الـ Content Contract عبر آلية Extensions
          دون تعديل الأداتين الأساسيتين.
```

### مبدأ العزل المزدوج (الأهم في كل المنظومة)
- **Sullam Tafsir لا يعرف تفاصيل داخلية عن Content Studio.** لا يستدعي أي API خاص بها، لا يعتمد على بنية ملفاتها الداخلية، يتعامل فقط مع حزمة `.sullam` النهائية المطابقة للعقد.
- **Content Studio لا يحتوي منطقًا خاصًا بتطبيق تفسير واحد.** كل خصوصية (مثل `quranText` Block) هي نوع بيانات معرَّف في العقد، متاح لأي تطبيق يريد استخدامه، لا شيفرة صلبة مقيَّدة بـ Sullam Tafsir وحده.

---

## 2. رحلة المستخدم النهائي الكاملة (Runtime User Journey)

```
افتح Sullam Tafsir
   ↓
Splash (تحقق من محتوى مثبَّت)
   ↓
Onboarding (أول تشغيل فقط، 2-3 شاشات، قابل للتخطي)
   ↓
Home (بطاقة "أكمل من حيث توقفت" + قائمة Courses)
   ↓
اختر/أكمل Course
   ↓
Unit (قائمة دروس بحالة كل درس)
   ↓
Lesson (تسلسل صفحات)
   ↓
Page (محتوى: نص/آية/صورة/صوت...)
   ↓
تفاعل (سؤال/وقفة تدبرية)
   ↓
Question → إجابة → Feedback فوري
   ↓
Next (الصفحة/الدرس التالي)
   ↓
Lesson Complete (ملخص أداء + تحديث تقدّم)
   ↓
Progress (تحديث على مستوى Unit وCourse)
   ↓
Review (لاحقًا، اختياري، مبني على Knowledge Items الضعيفة)
```

هذه الرحلة مطابقة تمامًا لما ورد في `SULLAM_LEARNING_APP_PRD.md` §2–7، وموضوعة هنا كمرجع سريع ضمن الصورة الشاملة.

---

## 3. المتطلبات غير الوظيفية (NFRs) — موحّدة عبر المنظومة

| البُعد | المتطلب |
|---|---|
| **الأداء** | فتح درس مثبَّت محليًا < ثانية واحدة؛ تحميل حزمة `.sullam` متوسطة الحجم (~50MB) في وقت معقول على اتصال عادي |
| **Offline** | كل محتوى مثبَّت (عدا YouTube/الروابط الخارجية) يعمل بلا اتصال بالكامل |
| **إمكانية الوصول** | التزام WCAG AA كخط أساس؛ Alt text/Captions/Transcript إلزامية أو مُحذَّر عليها بوضوح |
| **الأمان** | عزل كامل لأي محتوى `htmlCustom` (Sandbox + CSP)؛ لا وصول لتخزين المستخدم أو بيانات حساسة من محتوى المؤلف |
| **الخصوصية** | لا تتبع بدون إذن؛ بيانات تقدّم محلية أولًا |
| **سلامة البيانات (Data Integrity)** | Import عملية ذرية (Atomic) — فشل جزئي لا يُفسد محتوى قائمًا |
| **الإصدارات (Versioning)** | فصل `schemaVersion` عن `contentVersion`؛ توافق خلفي عبر Extensions لا كسر مباشر |
| **التوافق الخلفي** | نوع Block/Question غير معروف → يُعرض كعنصر غير مدعوم محليًا، لا Crash للتطبيق كله |
| **RTL** | التصميم يُبنى أصلًا RTL، ليس ترجمة لاحقة لتصميم LTR |
| **التوطين (i18n)** | بنية النصوص تدعم لغات متعددة حتى لو V1 عربي فقط |
| **أداء الوسائط** | ضغط/تحميل تدريجي للصور والصوت؛ عدم تحميل كل أصول الكورس دفعة واحدة عند فتح درس واحد |
| **استرداد الأخطاء (Error Recovery)** | أي خطأ في عرض كتلة محتوى واحدة لا يمنع عرض بقية الصفحة |
| **أمان الانهيار (Crash Safety)** | لا فقدان تقدّم المستخدم عند إغلاق غير متوقع للتطبيق (Autosave لموضع القراءة) |
| **قابلية الاختبار** | كل كيان في العقد قابل للتحقق آليًا (Validation Rules واضحة وقابلة للأتمتة) |
| **قابلية الصيانة** | لا منطق مجال محدد (Domain-specific logic) في كود التطبيقين الأساسيين — كله بيانات ضمن العقد |

---

## 4. المتطلبات الوظيفية (FRs) — ملخص موحّد بالإحالة

بدل تكرار كل التفاصيل، هذا القسم يُحيل لموقعها الكامل مع ملخص من سطر واحد لكل نطاق:

| النطاق | الوثيقة المرجعية | ملخص |
|---|---|---|
| تجربة المستخدم النهائي الكاملة | `SULLAM_LEARNING_APP_PRD.md` | تصفّح، تعلّم، اختبار، تقدّم، مراجعة — بلا إنشاء محتوى |
| تجربة التأليف الكاملة | `SULLAM_CONTENT_STUDIO_PRD.md` | إنشاء/تعديل/معاينة/تحقق/تصدير المحتوى بواجهة UI بلا JSON يدوي |
| نموذج البيانات المشترك | `SULLAM_CONTENT_CONTRACT.md` | كل الكيانات، صيغة الحزمة، Manifest، Versioning، Validation |
| محرك الأسئلة | `SULLAM_QUESTION_ENGINE_SPEC.md` | 31 نوع سؤال مصنّفة V1/V2/Future، فصل Evaluator عن العرض |
| الوسائط والأمان | `SULLAM_MEDIA_AND_ASSET_SPEC.md` | كل أنواع الوسائط + قواعد Sandbox الصارمة للمحتوى المخصص |
| إرشادات التأليف العملية | `SULLAM_AUTHORING_GUIDE.md` | رحلة المؤلف + أفضل ممارسات + قائمة تحقق قبل التصدير |
| المراجع مفتوحة المصدر | `SULLAM_OPEN_SOURCE_REFERENCE_MATRIX.md` | ما نتعلمه من H5P/Moodle/Oppia/إلخ بلا نسخ كود |

---

## 5. قسم القرارات النهائية (DECISIONS)

### 1. أفضل Content Model
شجرة هرمية صريحة: **Course → Unit → Lesson → Page → Block**، مع Question كنوع خاص من Block وليس كيانًا منفصلًا معزولًا عن تدفق المحتوى. هذا يتيح الإيقاع التربوي "تعلّم→تفاعل→تدبّر→خلاصة" بدل حصر الأسئلة في اختبار منفصل دائمًا.

### 2. أفضل Question Model
`Question ≠ Knowledge Item`، وفصل صارم بين **العرض (Type)** و**التقييم (Evaluator)** و**التغذية الراجعة (Feedback)**. هذا يسمح بإعادة استخدام نفس منطق التقييم (مثل `normalizedText`) عبر أنواع عرض مختلفة دون تكرار كود.

### 3. Page vs Block vs Activity
**كلاهما معًا، بتراتبية واضحة:** Page هو الحاوية الملاحية (ما يراه المستخدم كـ"شاشة")؛ Block هو اللبنة داخلها (وحدة محتوى واحدة)؛ Activity/Question هو نوع خاص تفاعلي من Block. لا نموذج بديل (فقط Page بلا Block، أو فقط Activity بلا Block) قادر على التعبير عن التنوع المطلوب (نص+صورة+سؤال+فيديو في نفس الصفحة) بنفس المرونة.

### 4. أفضل Package Format
`.sullam` كـ **ZIP container منظم**، وليس ملف JSON واحد — للأسباب المفصّلة في `SULLAM_CONTENT_CONTRACT.md` §4 (فصل البيانات عن الأصول الثقيلة، تصدير جزئي، تحقق سلامة لكل ملف).

### 5. هل `.sullam` أفضل من JSON فقط؟
**نعم بوضوح**، تحديدًا لأن محتوى Sullam يحتوي وسائط ثقيلة (صور/صوت/فيديو) من اليوم الأول. JSON فقط كان سيصبح غير عملي بسرعة مع نمو حجم الكورسات.

### 6. كيف نعمل Import/Export
تدفق ذري إلزامي: **Validate (Dry-run) → Preview → Install/Activate**، بحيث فشل أي خطوة لا يؤثر إطلاقًا على المحتوى المثبَّت مسبقًا (Atomic Import). التصدير يدعم مستويات جزئية (Course/Unit/Lesson/Question/Asset Bundle) لمرونة عمل الفريق.

### 7. كيف ندعم Multimedia
عبر `MediaAsset` مستقل بميتاداتا كاملة (ترخيص، مصدر، أبعاد، مدة، hash)، يُشار إليه (لا يُنسخ) من أي Block أو Question يستخدمه — إعادة استخدام حقيقية بدل تكرار الملفات.

### 8. كيف ندعم HTML/CSS/JS
مسموح (Vanilla فقط + مكتبات CDN محدودة عبر قائمة بيضاء)، لكن **معزول إلزاميًا** عبر Sandbox صارم (iframe/WebView بصلاحيات مقيّدة + CSP صارمة). يُعامَل دائمًا كمحتوى غير موثوق بصرف النظر عن مصدره.

### 9. كيف نضمن Security
- عزل كامل لأي محتوى غير مضمون (`htmlCustom`) بدون استثناءات.
- لا وصول لتخزين المستخدم أو Native APIs من داخل محتوى المؤلف.
- Validation صارم قبل أي Import، مع سلوك ذري يمنع إفساد بيانات موجودة.
- تحقق سلامة الملفات عبر checksums (SHA-256) في كل حزمة.

### 10. كيف نجعل إضافة Content سهلة
Content Studio بواجهة UI كاملة (Course/Lesson/Question Builders) بدون كتابة JSON يدوي أبدًا؛ Block Registry وQuestion Type Registry قابلان للتوسعة دون تعديل الكود الأساسي لإضافة نوع محتوى جديد ضمن الفئات المدعومة أصلًا.

### 11. كيف نجعل Future Apps متوافقة
آلية `extensions.namespace + customData` على كل كيان رئيسي، تسمح بإضافة بيانات خاصة بمجال جديد (فقه، تجويد، برمجة...) دون كسر العقد الأساسي أو تعديل التطبيقين الحاليين — تطبيقات لا تعرف namespace معيّن تتجاهله بأمان.

### 12. ما الذي يدخل V1
- **Learning App:** Splash→Onboarding→Home→Course→Unit→Lesson→Page→Question→Feedback→Progress، بمحتوى Demo (سورة الفاتحة).
- **Content Studio:** Course/Lesson/Question Builders الأساسية، Asset Manager بسيط، Validation، Export/Import، Live Preview.
- **Question Types V1:** Single Choice, True/False, Multiple Choice, Matching, Meaning↔Word, Fill in the Blank, Flashcard.
- **Block Types V1:** text, richText, quranText, image, audio, video, quote, callout, reflection, question, quiz, summary, divider.

### 13. ما الذي يؤجل (V2)
Drag & Drop family، Ordering، Categorization، Image/Audio Choice، Type Answer المتقدم، gallery، pdfLink، htmlCustom، table، YouTube، Achievements، Bulk import، AI-assisted question drafting.

### 14. ما الذي يجب ألا نبنيه الآن
- عارض PDF مخصص كامل (نستخدم فتحًا خارجيًا في البداية).
- خوارزمية Spaced Repetition متقدمة (Review V1 بسيط فقط).
- Course Marketplace أو أي شكل مشاركة عامة.
- إنشاء محتوى من داخل Sullam Tafsir (يبقى محظورًا بشكل دائم كمبدأ هوية، ليس فقط V1).
- محرك حساب ديناميكي للأسئلة الحسابية (Calculated Questions) — ينتظر Sullam Mathematics مستقبلًا.
- تقييم Speech/Essay آلي (Speaking، Essay) — يحتاج استثمارًا تقنيًا منفصلًا (تعرف صوتي/AI rubric) خارج نطاق هذه المرحلة بالكامل.

---

## 6. ملخص الهوية النهائية (لا يتغيّر)

> **Sullam Tafsir = "Learning-first".** يعرض محتوى مُعدًّا مسبقًا فقط.
> **Sullam Content Studio = "Authoring-first".** أداة داخلية، ليست منتجًا للمستخدم النهائي.
> **Sullam Content Contract = الجسر الوحيد بينهما**، ولا شيء آخر يربطهما معماريًا.

هذا المبدأ هو الحارس الأساسي ضد أي انحراف مستقبلي (تحويل Sullam Tafsir لمنصة إنشاء محتوى عامة)، ويجب أن يُراجَع عند أي قرار توسعة كبير قادم.
