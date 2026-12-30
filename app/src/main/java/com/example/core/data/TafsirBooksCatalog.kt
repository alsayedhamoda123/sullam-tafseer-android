package com.example.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object DeveloperContact {
    const val WHATSAPP_DISPLAY = "01208969671"
    private const val WHATSAPP_INTL = "201208969671"

    fun openWhatsApp(context: Context, message: String) {
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$WHATSAPP_INTL?text=$encoded")
        openUrl(context, uri.toString())
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "تعذّر فتح الرابط على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }
}

data class TafsirBookItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val author: String,
    val category: String,
    val volumes: String,
    val description: String,
    val pdfUrl: String,
    val coverUrl: String?,
    val shortTitleForCover: String,
)

object TafsirBooksCatalog {

    val categories: List<String> = listOf(
        "الكل",
        "مبسّط",
        "بالمأثور",
        "غريب القرآن",
        "أحكام وبيان",
    )

    val books: List<TafsirBookItem> = listOf(
        TafsirBookItem(
            id = "tafsir-muyassar",
            title = "التفسير الميسّر",
            subtitle = "إصدار مجمع الملك فهد لطباعة المصحف الشريف",
            author = "نخبة من العلماء",
            category = "مبسّط",
            volumes = "مجلد واحد",
            description = "بيان معاني آيات القرآن الكريم بعبارة سهلة وموجزة بعيدة عن التعقيد اللغوي، مناسب جداً للمبتدئين وعموم القراء.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("التفسير الميسر مجمع الملك فهد")}",
            coverUrl = "https://archive.org/services/img/20200101_20200101_0616",
            shortTitleForCover = "التفسير\nالميسّر",
        ),
        TafsirBookItem(
            id = "mukhtasar-tafsir",
            title = "المختصر في تفسير القرآن الكريم",
            subtitle = "إصدار مركز تفسير للدراسات القرآنية",
            author = "مركز تفسير للدراسات القرآنية",
            category = "مبسّط",
            volumes = "مجلد واحد",
            description = "يجمع بين وضوح المعنى الإجمالي وبيان مقاصد السور واستخراج أبرز الهدايات والتدبّرات في حاشية كل صفحة.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("المختصر في تفسير القرآن الكريم مركز تفسير")}",
            coverUrl = "https://archive.org/services/img/aalsifri33_gmail",
            shortTitleForCover = "المختصر\nفي التفسير",
        ),
        TafsirBookItem(
            id = "tafsir-saadi",
            title = "تيسير الكريم الرحمن",
            subtitle = "في تفسير كلام المنان (تفسير السعدي)",
            author = "الشيخ عبد الرحمن بن ناصر السعدي",
            category = "مبسّط",
            volumes = "مجلد واحد",
            description = "يمتاز بسهولة الأسلوب وعمق الفوائد التربوية والإيمانية والتركيز على مراد الآيات وهداياتها العملية.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("تيسير الكريم الرحمن في تفسير كلام المنان السعدي")}",
            coverUrl = "https://archive.org/services/img/Tafseeerr",
            shortTitleForCover = "تفسير\nالسعدي",
        ),
        TafsirBookItem(
            id = "tafsir-ibn-kathir",
            title = "تفسير القرآن العظيم",
            subtitle = "تفسير ابن كثير",
            author = "الإمام الحافظ ابن كثير الدمشقي",
            category = "بالمأثور",
            volumes = "٤ مجلدات / ٨ أجزاء",
            description = "من أعظم وأشهر كتب التفسير بالمأثور؛ يفسّر القرآن بالقرآن ثم بالسنة النبوية وأقوال الصحابة والتابعين.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("تفسير القرآن العظيم ابن كثير")}",
            coverUrl = "https://archive.org/services/img/20200104_20200104_1818",
            shortTitleForCover = "تفسير\nابن كثير",
        ),
        TafsirBookItem(
            id = "tafsir-tabari",
            title = "جامع البيان عن تأويل آي القرآن",
            subtitle = "تفسير الإمام الطبري",
            author = "الإمام محمد بن جرير الطبري",
            category = "بالمأثور",
            volumes = "موسوعي",
            description = "شيخ التفاسير وأقدمها وأجمعها لروايات السلف وأقوالهم مع الترجيح اللغوي والفقهي الدقيق.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("جامع البيان تفسير الطبري")}",
            coverUrl = null,
            shortTitleForCover = "تفسير\nالطبري",
        ),
        TafsirBookItem(
            id = "tafsir-baghawi",
            title = "معالم التنزيل",
            subtitle = "تفسير الإمام البغوي",
            author = "الإمام الحسين بن مسعود البغوي",
            category = "بالمأثور",
            volumes = "٤ مجلدات",
            description = "تفسير رصين ومختصر بالمأثور، صافٍ من الإسرائيليات والبدع، محبوب لدى طلبة العلم.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("معالم التنزيل تفسير البغوي")}",
            coverUrl = null,
            shortTitleForCover = "معالم\nالتنزيل",
        ),
        TafsirBookItem(
            id = "tafsir-jalalayn",
            title = "تفسير الجلالين",
            subtitle = "إيجاز بديع في شرح المفردات والمعاني",
            author = "جلال الدين المحلي وجلال الدين السيوطي",
            category = "غريب القرآن",
            volumes = "مجلد واحد",
            description = "تفسير مختصر جداً على قدر المصحف، يعتني بالمعنى اللغوي المباشر وبيان الإعراب والوجوه القرآنية.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("تفسير الجلالين")}",
            coverUrl = null,
            shortTitleForCover = "تفسير\nالجلالين",
        ),
        TafsirBookItem(
            id = "gharib-sijistani",
            title = "غريب القرآن (نزهة القلوب)",
            subtitle = "مرجع كلاسيكي في مفردات التنزيل",
            author = "أبو بكر محمد بن عزيز السجستاني",
            category = "غريب القرآن",
            volumes = "مجلد واحد",
            description = "من أقدم وأدق معاجم غريب القرآن المرتّبة هجائياً لبيان معاني الكلمات القرآنية بإيجاز ووضوح.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("غريب القرآن نزهة القلوب السجستاني")}",
            coverUrl = null,
            shortTitleForCover = "غريب\nالقرآن",
        ),
        TafsirBookItem(
            id = "tafsir-qurtubi",
            title = "الجامع لأحكام القرآن",
            subtitle = "تفسير الإمام القرطبي",
            author = "الإمام محمد بن أحمد القرطبي",
            category = "أحكام وبيان",
            volumes = "موسوعي",
            description = "مرجع فذ في تفسير آيات الأحكام الفقهية واللغة والآداب القرآنية وأسباب النزول.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("الجامع لأحكام القرآن تفسير القرطبي")}",
            coverUrl = null,
            shortTitleForCover = "تفسير\nالقرطبي",
        ),
        TafsirBookItem(
            id = "aysar-tafasir",
            title = "أيسر التفاسير لكلام العلي الكبير",
            subtitle = "شرح المفردات والمعنى العام والهداية",
            author = "الشيخ أبو بكر جابر الجزائري",
            category = "مبسّط",
            volumes = "٥ مجلدات",
            description = "مقسّم إلى شرح لغوي للمفردات، ثم معنى عام للآيات، ثم الهداية والفوائد العملية بأسلوب تعليمي واضح.",
            pdfUrl = "https://www.noor-book.com/?search_for=${Uri.encode("أيسر التفاسير أبو بكر الجزائري")}",
            coverUrl = null,
            shortTitleForCover = "أيسر\nالتفاسير",
        ),
    )
}
