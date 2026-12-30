# SULLAM CONTENT CONTRACT

**الغرض:** الوثيقة المرجعية الوحيدة المشتركة بين Sullam Content Studio (المُنتِج) وSullam Tafsir (المُستهلِك)، وأي تطبيق Sullam مستقبلي. أي تغيير هنا يُعامَل كتغيير في عقد عام (Breaking Change) يتطلب ترقية `schemaVersion`.

**مبدأ أساسي:** Sullam Tafsir لا يعرف تفاصيل داخلية عن كيفية إنتاج المحتوى في Content Studio؛ وContent Studio لا يحتوي منطقًا خاصًا بتطبيق تفسير واحد. كلاهما يتحدث فقط عبر هذا العقد.

---

## 1. الكيانات الأساسية (Entities)

```
Course
 └── Unit
      └── Lesson
           └── Page
                └── Block
                     └── Activity (نوع خاص من Block تفاعلي)
                          └── Question
                               └── QuestionResponse (وقت التشغيل فقط)

KnowledgeItem   (مستقل، تربطه Questions وLessons)
MediaAsset      (مستقل، تستخدمه Blocks وQuestions)
Assessment      (تجميعة من Questions بسياق: Practice/LessonQuiz/UnitQuiz/Exam/Review)
Manifest        (بيانات وصفية لكل حزمة تصدير)
```

### 1.1 Course
```yaml
Course:
  id: string (UUID)
  schemaVersion: string       # مثال: "1.0"
  contentVersion: string      # مثال: "1.3"
  title: string
  subtitle: string?
  description: string (rich text - semantic)
  coverAssetId: string (ref → MediaAsset)?
  author: string
  category: string?
  level: enum [beginner, intermediate, advanced]
  language: string (BCP-47, مثال "ar")
  estimatedDurationMinutes: number
  tags: string[]
  prerequisites: string[] (ref → Course.id | Unit.id)?
  units: Unit.id[]           # ترتيب صريح
  createdAt / updatedAt: datetime
  license: string
```

### 1.2 Unit
```yaml
Unit:
  id: string
  courseId: string (ref)
  title: string
  description: string?
  order: number
  lessons: Lesson.id[]        # ترتيب صريح
  unitQuizId: string (ref → Assessment)?
  prerequisites: Unit.id[]?
```

### 1.3 Lesson
```yaml
Lesson:
  id: string
  unitId: string (ref)
  title: string
  order: number
  estimatedDurationMinutes: number?
  learningObjectives: string[]?
  pages: Page.id[]            # ترتيب صريح
  status: enum [draft, review, approved, published]
```

### 1.4 Page
```yaml
Page:
  id: string
  lessonId: string (ref)
  order: number
  layout: enum [default, centered, split]?
  theme: object? (semantic tokens فقط: background, spacing, accent)
  blocks: Block.id[]          # ترتيب صريح
```

### 1.5 Block
النموذج العام لكل عنصر داخل صفحة، بما فيه الأسئلة (Question هو حالة خاصة من Activity Block):
```yaml
Block:
  id: string
  pageId: string (ref)
  order: number
  type: enum [
    text, richText, quranText, image, gallery, audio, video, youtube,
    pdfLink, documentLink, htmlCustom, quote, callout, reflection,
    question, quiz, summary, divider, table, chart, math, mermaid
  ]
  content: object (بنية تختلف حسب type — انظر §2 لكل نوع)
  settings: object (خاص بالنوع: autoplay, required, etc.)
  style: object (semantic tokens فقط — لا CSS حر: { typography: "Body", align: "start" })
  metadata: { altText?, caption?, learningObjectiveRef? }
```

### 1.6 Activity / Question
Activity هو Block من النوع `question` أو `quiz`. تفاصيله الكاملة (الأنواع، التقييم، التغذية الراجعة) في `SULLAM_QUESTION_ENGINE_SPEC.md`. البنية العامة المُشتَركة هنا فقط:
```yaml
Question:
  id: string
  type: string (enum من Question Engine Spec)
  prompt: RichText
  media: MediaAsset.id[]?
  options: Option[]?          # حسب النوع
  answerKey: object           # حسب النوع، يُقيَّم عبر Evaluator منفصل
  evaluation: EvaluatorConfig
  feedback: { correct?, incorrect?, partial?, hint?, explanation? }
  points: number?
  difficulty: enum [easy, medium, hard]?
  retries: number? (default: unlimited في Practice، 1 في Exam)
  required: boolean (default: true)
  randomizeOptions: boolean?
  knowledgeItemIds: string[] (ref → KnowledgeItem)
  tags: string[]?
```

### 1.7 QuestionResponse (Runtime-only، لا يُصدَّر ضمن حزمة المحتوى)
```yaml
QuestionResponse:
  questionId: string
  userId: string (محلي أو مزامَن)
  response: object
  isCorrect: boolean | partial-score: number
  attemptNumber: number
  timestamp: datetime
```
هذا الكيان يعيش في تطبيق Sullam Tafsir فقط (Progress storage)، وليس جزءًا من Content Package.

### 1.8 KnowledgeItem
```yaml
KnowledgeItem:
  id: string
  title: string               # مثال: "الرَّحْمَن"
  summary: string
  domain: string?              # مثال: "quran-vocabulary"
  relatedQuestions: Question.id[]
  relatedLessons: Lesson.id[]
  tags: string[]?
```

### 1.9 MediaAsset
تفاصيل كاملة في `SULLAM_MEDIA_AND_ASSET_SPEC.md`. الحقول الأساسية هنا:
```yaml
MediaAsset:
  assetId: string
  type: enum [image, audio, video, youtube, pdf, svg, external]
  fileName: string?
  mimeType: string?
  source: enum [local, remote, cdn]
  license: string
  author: string?
  attribution: string?
  width/height: number? (للصور/الفيديو)
  durationSeconds: number? (للصوت/الفيديو)
  sizeBytes: number?
  hash: string (SHA-256 للتحقق من السلامة)
```

### 1.10 Assessment
```yaml
Assessment:
  id: string
  kind: enum [practice, lessonQuiz, unitQuiz, exam, review]
  questionIds: string[] | questionPoolIds: string[]
  timed: boolean
  timeLimitMinutes: number?
  passThresholdPercent: number?
  feedbackMode: enum [immediate, deferred, endOfAssessment]
  randomizeQuestionOrder: boolean?
```
الفروق الوظيفية بين الأنواع مفصّلة في `SULLAM_QUESTION_ENGINE_SPEC.md` §Assessment Types.

---

## 2. بنية `content` لكل نوع Block (V1 / V2 / Future)

| النوع | التصنيف | ملاحظات البنية |
|---|---|---|
| text | Core V1 | `{ text: string, style: SemanticStyle }` |
| richText | Core V1 | `{ html: SanitizedRichTextHTML }` — subset محدود، ليس HTML حر |
| quranText | Core V1 | `{ surahId, ayahRange, arabicText, tafsirText? }` |
| image | Core V1 | `{ assetId, altText, caption? }` |
| gallery | V2 | `{ assetIds: string[] }` |
| audio | Core V1 | `{ assetId, transcript? }` |
| video | Core V1 | `{ assetId, captionAssetId? }` |
| youtube | Core V1 | `{ videoId, startTime?, endTime?, captionUrl? }` |
| pdfLink | V2 | `{ assetId | url, openMode: external\|embedded }` |
| documentLink | Future | `{ url, title }` |
| htmlCustom | V2 (معزول) | `{ html, css, js }` — يخضع للـ Sandbox (انظر Media Spec) |
| quote | Core V1 | `{ text, source? }` |
| callout | Core V1 | `{ text, variant: info\|warning\|tip }` |
| reflection | Core V1 | `{ prompt, linkedQuestionId? }` |
| question | Core V1 | انظر §1.6 |
| quiz | Core V1 | مرجع إلى Assessment |
| summary | Core V1 | `{ bullets: string[] }` |
| divider | Core V1 | `{}` |
| table | V2 | `{ rows: [][] }` |
| chart | Future | `{ chartType, data }` عبر Chart.js |
| math | Future | `{ latex }` عبر MathJax |
| mermaid | Future | `{ definition }` عبر Mermaid.js |

**قرار:** V1 يغطي فقط الصف "Core V1" أعلاه — يكفي لبناء تجربة Sullam Tafsir الأولى (سورة الفاتحة) بالكامل. الباقي V2/Future دون كسر التوافق لأن `type` مُعرَّف كـ enum قابل للتوسعة (قيمة غير مدعومة تُعرض كـ "نوع محتوى غير مدعوم في هذا الإصدار" بدل Crash).

---

## 3. الأنماط الدلالية (Style Contract)

الالتزام: **Semantic tokens فقط، لا CSS حر عشوائي.**

```yaml
SemanticStyle (typography): [Display, H1, H2, H3, Body, Caption, Quote, Question, Answer]
SemanticColor: [primary, secondary, accent, success, warning, danger, neutral-1..neutral-5]
Alignment: [start, center, end]
Direction: [auto, rtl, ltr]   # auto يعتمد على لغة المحتوى
Spacing: [xs, sm, md, lg, xl]  # لا قيم بكسل حرة
```
أي `style` في أي Block يُقيَّد بهذه القوائم. القيم الحرة (hex colors عشوائية، px مباشرة) **غير مسموحة** في الحقول الرسمية، وتُرفض عند Validation. الاستثناء الوحيد: كتلة `htmlCustom` التي تدير CSS خاصة بها داخل بيئتها المعزولة، ولا تؤثر خارج حدودها.

---

## 4. صيغة الحزمة القياسية — `.sullam`

**القرار:** `.sullam` هو ZIP container منظم، وليس ملف JSON واحد ضخم.

### لماذا ليس JSON فقط
- فصل البيانات عن الأصول الثقيلة (صور/صوت) يمنع ملفات ضخمة غير عملية.
- يسمح بتصدير جزئي (Lesson واحد فقط) دون سحب الحزمة كاملة.
- يسهّل التحقق من السلامة عبر checksums لكل ملف على حدة.

### البنية الداخلية
```
course.sullam  (ZIP)
 ├── manifest.json
 ├── course.json
 ├── units/
 │    └── unit-<id>.json
 ├── lessons/
 │    └── lesson-<id>.json
 ├── pages/
 │    └── page-<id>.json
 ├── blocks/
 │    └── block-<id>.json      (اختياري: قد تُضمَّن داخل page-<id>.json مباشرة لتقليل عدد الملفات — قرار تنفيذي لاحق)
 ├── questions/
 │    └── question-<id>.json
 ├── knowledge/
 │    └── knowledge-<id>.json
 ├── assets/
 │    ├── images/...
 │    ├── audio/...
 │    └── video/...
 ├── licenses/
 │    └── LICENSES.md
 └── checksums.json
```

**ملاحظة تنفيذية:** يمكن لاحقًا دمج blocks داخل ملفات pages لتقليل عدد الملفات الصغيرة (تحسين أداء القراءة)، بشرط أن يبقى هذا القرار شفافًا خلف نفس الـ Contract المنطقي أعلاه (الكيانات المنطقية لا تتغير، فقط التسلسل الفيزيائي للملفات).

---

## 5. Manifest

```yaml
Manifest:
  contentId: string
  contentType: enum [course, unit, lesson, page, question, assetBundle]
  title: string
  version: string              # contentVersion
  schemaVersion: string
  language: string
  author: string
  createdAt / updatedAt: datetime
  minimumAppVersion: string
  dependencies: string[]?      # مثال: يعتمد على Knowledge Items من حزمة أخرى
  assets: { path, hash, sizeBytes }[]
  checksums: { file, sha256 }[]
  license: string
  attribution: string?
```

---

## 6. الاستيراد (Import) — سلوك إلزامي

تدفق الاستيراد في Sullam Tafsir:
```
Select Package → Validate → Preview → Install → Activate
```
- **Validate** يُشغَّل قبل أي كتابة فعلية على تخزين التطبيق (Dry-run).
- إذا فشل Validation: **لا يُلمَس المحتوى المثبَّت حاليًا إطلاقًا** (Atomic Import) — إما أن تنجح العملية بالكامل أو لا تُطبَّق أي تغييرات.
- رسالة خطأ محددة تشير لأول سبب فشل حاجز (لا قائمة أخطاء تقنية مبهمة للمستخدم النهائي إن كان هذا استيرادًا يدويًا من قِبل مستخدم متقدم؛ الحالة الشائعة هي استيراد مُدار من الفريق نفسه قبل الشحن).

---

## 7. الإصدارات (Versioning)

فصل صريح بين نوعين من الإصدارات:

| النوع | مثال | متى يتغيّر |
|---|---|---|
| `schemaVersion` | "1.0" → "2.0" | عند تغيير بنيوي في هذا العقد (حقل جديد إلزامي، تغيير معنى حقل) |
| `contentVersion` | "1.3" → "1.4" | عند أي تعديل محتوى (نص، سؤال جديد، تصحيح) دون تغيير البنية |

- تطبيق Sullam Tafsir يتحقق من `schemaVersion` أولًا: إن كانت أعلى مما يدعمه التطبيق المثبَّت → رفض الاستيراد مع رسالة "يتطلب تحديث التطبيق"، بدل قبول جزئي قد يُفسد البيانات.
- `minimumAppVersion` في الـ Manifest يُستخدم كفحص إضافي عملي.

---

## 8. التحقق (Validation) — القواعد

يتحقق الـ Validator من:
1. **IDs:** فريدة، بصيغة صحيحة، لا تعارض عند الدمج مع محتوى موجود.
2. **References:** كل `ref` (مثل `unitId` داخل Lesson) يشير لكيان موجود فعليًا ضمن نفس الحزمة أو حزمة تابعة معلَنة في `dependencies`.
3. **Question types:** النوع مدعوم أو مُعلَن كـ Future (يُعرض تحذير لا خطأ حاجز إن كان دعمه اختياريًا).
4. **Answers:** كل Question لديها `answerKey` متسق مع `evaluation.mode` الخاص به.
5. **Media:** كل `assetId` مُشار إليه موجود فعليًا داخل `assets/` وله `hash` مطابق فعليًا للملف (Checksum match).
6. **Required fields:** طبقًا لجدول الحقول الإلزامية لكل كيان (§1).
7. **Versions:** توافق `schemaVersion` مع النسخة المدعومة.
8. **Licenses:** كل Asset يحمل قيمة `license` غير فارغة (تحذير لا حظر إن كانت فارغة، حظر إن كانت قيمة مرفوضة صراحة مثل "unknown-restricted").
9. **Malformed data:** فحص أنواع الحقول (type-checking) وفق المخطط.
10. **Missing content:** Lesson بلا Pages، Page بلا Blocks — تحذير غير حاجز (قد تكون مسودة عمدًا).
11. **Unsupported block types:** إن ظهر `type` غير معروف بالكامل للتطبيق المستهلك → لا Crash، بل عرض "هذا العنصر غير مدعوم في هذا الإصدار" في مكانه، مع استمرار عرض بقية الصفحة.

---

## 9. الأولوية بين المستوى الدلالي ومستوى العرض (Runtime Behavior)

- Offline: كل نوع Block يحمل خاصية ضمنية `requiresNetwork: boolean` (مثال: `youtube=true`, `text=false`). التطبيق يستخدمها لعرض حالة "غير متاح Offline" دون كسر بقية الدرس.
- الأمان: أي Block من نوع `htmlCustom` يُعامَل دومًا كمحتوى غير موثوق (Untrusted) بصرف النظر عن مصدره — التفاصيل الكاملة في `SULLAM_MEDIA_AND_ASSET_SPEC.md` §HTML Security.

---

## 10. آلية التوسعة (Extensions) — للتوافق المستقبلي

لخدمة تطبيقات مستقبلية (Sullam Fiqh، Sullam Tajweed، Sullam Programming، Sullam Mathematics، Sullam Languages…) دون كسر هذا العقد:

```yaml
# على أي كيان رئيسي (Course, Lesson, Question, KnowledgeItem):
extensions:
  namespace: string          # مثال: "tajweed", "programming"
  customData: object         # حر داخل الـ namespace فقط
```

**القاعدة الصارمة:** لا حقول خاصة بمجال مضافة مباشرة إلى المخطط الأساسي (Core Schema). أي حاجة خاصة بمجال (مثال: "درجة التجويد" أو "لغة البرمجة المستخدمة في تمرين كود") تُوضَع حصرًا داخل `extensions.customData` تحت namespace واضح. تطبيقات لا تعرف namespace معيّن تتجاهله بأمان (Forward-compatible) بدل أن تفشل.

---

## 11. الترخيص (License Propagation)

كل Course/Asset يحمل `license` مستقلًا. عند التصدير، تُجمَّع كل التراخيص المستخدمة تلقائيًا في `licenses/LICENSES.md` داخل الحزمة، لضمان الامتثال والشفافية دون جهد يدوي من المؤلف في كل مرة.
