package com.example.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

enum class GameCategory(val label: String) {
    ALL("Tümü"),
    WORD("Kelime & Bilgi"),
    MATH("Sayı & Mantık"),
    REFLEX("Hız & Hafıza"),
}

enum class ArenaGameType(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val category: GameCategory,
) {
    KELIME_MEYDANI(
        id = "kelime_duellosu",
        title = "Kelime Meydanı",
        subtitle = "8 harflik havuzdan 60 saniyede en yüksek puanlı Türkçe kelimeleri kur",
        badgeText = "60 sn • Türkçe Sözlük",
        category = GameCategory.WORD,
    ),
    SAYI_AVCISI(
        id = "sayi_avcisi",
        title = "Sayı Avcısı",
        subtitle = "6 sayıyı dört işlemle birleştir, hedef 3 basamaklı sayıya ulaş",
        badgeText = "60 sn • Dört İşlem",
        category = GameCategory.MATH,
    ),
    HIZLI_MATEMATIK(
        id = "hizli_matematik",
        title = "Hızlı İşlem",
        subtitle = "45 saniyede art arda gelen dört işlem sorularını doğru çöz, kombo yap",
        badgeText = "45 sn • Kombo Seri",
        category = GameCategory.MATH,
    ),
    HAFIZA_KARTLARI(
        id = "hafiza_kartlari",
        title = "Hafıza Arenası",
        subtitle = "16 kapalı kart içindeki 8 simge çiftini en az hamlede eşleştir",
        badgeText = "60 sn • 4×4 Kart",
        category = GameCategory.REFLEX,
    ),
    RENK_REFLEKSI(
        id = "renk_refleksi",
        title = "Renk Çelişkisi",
        subtitle = "Yazıyı değil kelimenin mürekkep rengini 45 saniyede hızla yakala",
        badgeText = "45 sn • Dikkat & Refleks",
        category = GameCategory.REFLEX,
    ),
    BILGI_YARISI(
        id = "bilgi_yarisi",
        title = "Genel Kültür",
        subtitle = "Bilim, tarih, coğrafya ve spordan 8 soruluk hızlı bilgi düellosu",
        badgeText = "8 Soru • Bilgi Yarışı",
        category = GameCategory.WORD,
    ),
    ADAM_ASMACA(
        id = "adam_asmaca",
        title = "Kelime Tahmin",
        subtitle = "İpucundan yararlanarak gizli Türkçe kelimeyi 6 hata hakkı bitmeden bul",
        badgeText = "6 Hak • Gizli Kelime",
        category = GameCategory.WORD,
    ),
    XOX_ARENA(
        id = "xox_arena",
        title = "XOX Düello",
        subtitle = "Akıllı Arena botuna karşı 3 rauntluk taktiksel XOX karşılaşması",
        badgeText = "3 Raunt • Strateji",
        category = GameCategory.MATH,
    );

    companion object {
        fun fromId(raw: String): ArenaGameType =
            entries.firstOrNull { it.id == raw } ?: KELIME_MEYDANI
    }
}

object TurkishWordEngine {
    private val trLocale = Locale("tr", "TR")

    // Curated Turkish vocabulary across 3..8 letter lengths for fast offline validation
    private val turkishWords: Set<String> = setOf(
        "ABA", "ADA", "ADI", "AĞA", "AİLE", "AKIL", "AKIN", "ALAN", "ALEV", "ALIM",
        "ALT", "ALTI", "AMA", "ANA", "ANI", "ANKA", "ANNE", "ARA", "ARAZ", "ARI",
        "ARZU", "ASİL", "AŞK", "ATA", "ATEŞ", "ATIK", "ATIL", "AYAK", "AYAR", "AYAZ",
        "AYNA", "AZIM", "BABA", "BACA", "BAĞ", "BAHAR", "BAKİ", "BAL", "BALE", "BALIK",
        "BANT", "BAR", "BARIŞ", "BASKI", "BAŞ", "BATI", "BAY", "BAYAT", "BEBEK", "BEDEL",
        "BEK", "BEL", "BELA", "BEN", "BENT", "BERİ", "BESİ", "BEŞ", "BEY", "BEYAZ",
        "BİLE", "BİLGE", "BİLGİ", "BİN", "BİNA", "BİR", "BİRİM", "BİZ", "BOĞA", "BOL",
        "BORÇ", "BORU", "BOŞ", "BOY", "BOYA", "BOZ", "BÖLGE", "BUĞU", "BULUT", "BURÇ",
        "BURUN", "BUZ", "BÜYÜ", "CAM", "CAN", "CANAN", "CEFA", "CENK", "CEP", "CESUR",
        "CEVAP", "CEZA", "CİHAN", "CİLT", "CUMA", "ÇABA", "ÇAĞ", "ÇAĞRI", "ÇAKI", "ÇALI",
        "ÇAM", "ÇAN", "ÇAPA", "ÇARE", "ÇARK", "ÇATI", "ÇAY", "ÇEK", "ÇELİK", "ÇENE",
        "ÇERİ", "ÇİÇEK", "ÇİFT", "ÇİLE", "ÇİN", "ÇİZİM", "ÇORAP", "ÇÖL", "ÇÖZÜM", "DAĞ",
        "DAHİ", "DAL", "DALGA", "DAM", "DAMAR", "DAMLA", "DANA", "DANS", "DAR", "DARI",
        "DAVA", "DAYI", "DEDE", "DEFİNE", "DEĞER", "DELİ", "DEM", "DEMİR", "DENGE", "DENİZ",
        "DERE", "DERGİ", "DERİ", "DERİN", "DERS", "DERT", "DESTE", "DEV", "DEVA", "DEVİR",
        "DIŞ", "DİK", "DİL", "DİLEK", "DİN", "DİNÇ", "DİREK", "DİRİ", "DİŞ", "DİZ",
        "DİZİ", "DOĞA", "DOĞRU", "DOĞU", "DOKU", "DOKUZ", "DOLU", "DON", "DOST", "DÖRT",
        "DÖVİZ", "DUA", "DUDAK", "DURAK", "DURU", "DUŞ", "DUT", "DUVAR", "DUYU", "DÜĞÜM",
        "DÜN", "DÜNYA", "DÜRÜM", "DÜŞ", "DÜZ", "DÜZEN", "EBEDİ", "ECE", "EDEP", "EFSANE",
        "EGE", "EĞİM", "EĞRİ", "EKİM", "EKİN", "EKLEM", "EKMEK", "EKSEN", "EL", "ELA",
        "ELMA", "ELMAS", "EMEK", "EMİN", "EMİR", "EN", "ENGEL", "ENGİN", "ER", "ERDEM",
        "ERİK", "ERKEK", "ERKEN", "ESAS", "ESER", "ESİN", "ESKİ", "EŞ", "EŞİK", "EŞİT",
        "ET", "ETEK", "ETKİ", "EV", "EVET", "EVLAT", "EVREN", "EYLÜL", "EZGİ", "FAİZ",
        "FARK", "FARS", "FAYDA", "FEDAKAR", "FENER", "FERAH", "FEZA", "FİDAN", "FİKİR",
        "FİL", "FİLM", "FİLO", "FİNAL", "FİRAR", "FİŞ", "FORUM", "FUAR", "GALİP", "GAM",
        "GAR", "GARİP", "GAZ", "GAZİ", "GECE", "GEÇ", "GEÇİT", "GELİN", "GELİR", "GEMİ",
        "GENÇ", "GENEL", "GENİŞ", "GERÇEK", "GERİ", "GEZİ", "GİBİ", "GİDER", "GİRİŞ", "GİZ",
        "GİZEM", "GOL", "GÖÇ", "GÖĞÜS", "GÖK", "GÖL", "GÖLGE", "GÖNÜL", "GÖREV", "GÖRÜŞ",
        "GÖZ", "GÖZDE", "GRAM", "GRİ", "GRUP", "GÜÇ", "GÜÇLÜ", "GÜL", "GÜLÜŞ", "GÜMÜŞ",
        "GÜN", "GÜNEŞ", "GÜNEY", "GÜREŞ", "GÜRZ", "GÜVEN", "GÜZEL", "HABER", "HAFİF", "HAK",
        "HAKEM", "HAL", "HALA", "HALI", "HALK", "HAM", "HAMLE", "HAN", "HANE", "HANIM",
        "HAP", "HARAP", "HARÇ", "HARF", "HARİTA", "HASAR", "HASAT", "HASTA", "HATA", "HATIR",
        "HAVA", "HAVLU", "HAVUZ", "HAYAL", "HAYAT", "HAZ", "HAZIR", "HEDEF", "HEKİM", "HEMEN",
        "HEVES", "HIZ", "HIZLI", "HİÇ", "HİLE", "HİS", "HİSSE", "HOBİ", "HOŞ", "HUY",
        "HÜCRE", "HÜKÜM", "HÜNER", "HÜZÜN", "IRAK", "IRMAK", "ISI", "ISLIK", "IŞIK", "IŞIN",
        "İADE", "İBRET", "İCAT", "İÇ", "İÇERİ", "İÇİM", "İDEA", "İFADE", "İĞNE", "İHALE",
        "İKİ", "İKİZ", "İKLİM", "İLAÇ", "İLAN", "İLAVE", "İLÇE", "İLERİ", "İLGİ", "İLHAM",
        "İLİK", "İLİM", "İLKE", "İLMİK", "İMAJ", "İMKAN", "İMZA", "İNANÇ", "İNCE", "İNCİ",
        "İNEK", "İNİŞ", "İNSAF", "İNSAN", "İP", "İPEK", "İPUCU", "İRADE", "İRİ", "İSİM",
        "İSKELE", "İSLAM", "İSTEK", "İŞ", "İŞARET", "İŞLEM", "İŞTE", "İTİBAR", "İYİ", "İZ",
        "İZİN", "İZLEM", "JALE", "JEST", "JİLET", "KABİL", "KABİN", "KABUK", "KABUL", "KAÇ",
        "KADEM", "KADER", "KADIN", "KADİM", "KADİR", "KADRO", "KAFE", "KAFES", "KAĞIT", "KAHIR",
        "KAHVE", "KAİDE", "KAL", "KALA", "KALE", "KALEM", "KALIN", "KALIP", "KALP", "KAM",
        "KAMA", "KAMÇI", "KAMU", "KAN", "KANAL", "KANAT", "KANIT", "KANUN", "KAP", "KAPI",
        "KAPLAN", "KAR", "KARA", "KARAR", "KARDEŞ", "KARE", "KARGA", "KARGI", "KARIŞ", "KARMA",
        "KARŞI", "KART", "KARTAL", "KAS", "KASA", "KASAP", "KASIM", "KAŞ", "KAŞIK", "KAT",
        "KATI", "KATKI", "KAVGA", "KAVİM", "KAVUK", "KAVUN", "KAYA", "KAYAK", "KAYGI", "KAYIK",
        "KAYIP", "KAYIT", "KAYNA", "KAZ", "KAZA", "KAZAN", "KEÇİ", "KEDİ", "KEFİL", "KEK",
        "KEL", "KELEBEK", "KELİME", "KEM", "KEMAN", "KEMER", "KEMİK", "KENAR", "KENDİ", "KENT",
        "KEREM", "KESİM", "KESİN", "KESİR", "KEŞİF", "KEYİF", "KIL", "KILIÇ", "KILIF", "KIN",
        "KINA", "KIR", "KIRAÇ", "KIRIK", "KIRIM", "KIRMIZI", "KISA", "KISIM", "KIŞ", "KITA",
        "KIYI", "KIZ", "KIZIL", "KİBAR", "KİBİR", "KİL", "KİLİM", "KİLİT", "KİLO", "KİM",
        "KİMYA", "KİN", "KİRA", "KİRAZ", "KİRİŞ", "KİRLİ", "KİŞİ", "KİTAP", "KİTLE", "KLAS",
        "KLİMA", "KOCA", "KOÇ", "KOD", "KOKU", "KOL", "KOLAY", "KOLEJ", "KOLİ", "KOMİK",
        "KONAK", "KONU", "KONUK", "KONUM", "KONUT", "KOPUK", "KOR", "KORKU", "KORNA", "KORU",
        "KOŞU", "KOŞUL", "KOVA", "KOY", "KOYU", "KOYUN", "KOZ", "KÖK", "KÖKEN", "KÖLE",
        "KÖMÜR", "KÖPEK", "KÖPRÜ", "KÖPÜK", "KÖR", "KÖŞE", "KÖŞK", "KÖTÜ", "KÖY", "KRAL",
        "KREDİ", "KREM", "KRİZ", "KROM", "KUBBE", "KUCAK", "KUDÜS", "KULE", "KUL", "KULAK",
        "KULÜP", "KUM", "KUMANDA", "KUMAŞ", "KUMRU", "KUR", "KURAL", "KURAM", "KURBAN", "KURGU",
        "KURŞUN", "KURT", "KURU", "KURUM", "KUSUR", "KUŞ", "KUŞAK", "KUŞKU", "KUT", "KUTLU",
        "KUTSAL", "KUTU", "KUTUP", "KUVVET", "KUYU", "KUZEY", "KUZU", "KÜÇÜK", "KÜF", "KÜL",
        "KÜLTÜR", "KÜME", "KÜPE", "KÜRE", "KÜREK", "KÜRSÜ", "KÜSKÜN", "KÜTÜK", "LAF", "LAHİT",
        "LAKAP", "LALE", "LAMBA", "LAZIM", "LEKE", "LEVHA", "LEZZET", "LİDER", "LİG", "LİMAN",
        "LİMON", "LİRA", "LİSAN", "LİSE", "LİSTE", "LOBİ", "LOCA", "LOKMA", "LÜKS", "LÜTUF",
        "MAÇ", "MADDE", "MADEM", "MADEN", "MAĞARA", "MAHAL", "MAHİR", "MAKALE", "MAKAM", "MAKAS",
        "MAKET", "MAKİNE", "MAL", "MALİK", "MAMA", "MANA", "MANAV", "MANDA", "MANGA", "MANİ",
        "MANTI", "MANTO", "MARAL", "MARKA", "MARŞ", "MART", "MARUL", "MASA", "MASAL", "MASKE",
        "MASRAF", "MAŞA", "MAT", "MATEM", "MAVİ", "MAYA", "MAYIN", "MAYIS", "MAZİ", "MECAL",
        "MECRA", "MEDYA", "MEĞER", "MEKAN", "MEKİK", "MEKTUP", "MELEK", "MELODİ", "MEME", "MEMUR",
        "MENDİL", "MENÜ", "MERAK", "MERCAN", "MERDİVEN", "MERHAMET", "MERKEZ", "MERMİ", "MESAJ",
        "MESEL", "MESLEK", "MEŞE", "MEŞGUL", "METAL", "METİN", "METOT", "METRE", "MEVDUAT",
        "MEVKİ", "MEVSİM", "MEYDAN", "MEYVE", "MEZAR", "MEZUN", "MISIR", "MİDE", "MİDYE",
        "MİHENK", "MİKTAT", "MİL", "MİLAS", "MİLLET", "MİMAR", "MİNA", "MİNDER", "MİNİK",
        "MİRAS", "MİSAFİR", "MİSAL", "MİSK", "MİT", "MİZAH", "MODA", "MODEL", "MODERN",
        "MOLA", "MONTE", "MOR", "MORAL", "MOTOR", "MOZAİK", "MUHTAR", "MUM", "MURAT", "MUSLUK",
        "MUT", "MUTFAK", "MUTLU", "MUZ", "MÜDÜR", "MÜHİM", "MÜHÜR", "MÜJDE", "MÜLK", "MÜMKÜN",
        "MÜZİK", "NABIZ", "NADİR", "NAĞME", "NAHİF", "NAKİL", "NAKİT", "NAL", "NAM", "NAMAZ",
        "NAME", "NAMLU", "NAN", "NAR", "NARİN", "NASIL", "NASİP", "NAZ", "NAZAR", "NAZİK",
        "NE", "NEDEN", "NEFES", "NEFİS", "NEHİR", "NEM", "NENE", "NESİL", "NESNE", "NEŞE",
        "NET", "NEVİ", "NEY", "NİCE", "NİDA", "NİHAT", "NİKAH", "NİMET", "NİNE", "NİSAN",
        "NİŞAN", "NİTEL", "NİYET", "NİZAM", "NOHUT", "NOKTA", "NORM", "NOT", "NOTA", "NÖBET",
        "NUR", "NÜFUS", "NÜSHA", "O", "OBJE", "OBUR", "OCAK", "ODA", "ODAK", "ODUN", "OFİS",
        "OĞLAN", "OĞUL", "OK", "OKUL", "OKUR", "OLAY", "OLGU", "OLTA", "OLUK", "OLUM", "OLUŞ",
        "OMUZ", "ON", "ONAR", "ONAY", "ONUR", "OPERA", "ORAN", "ORDU", "ORGAN", "ORMAN",
        "ORTA", "ORTAK", "ORTAM", "ORUÇ", "OT", "OTEL", "OTLAK", "OTO", "OTUR", "OTUZ",
        "OVA", "OY", "OYA", "OYMA", "OYNAK", "OYUN", "OYUNCU", "OZAN", "ÖBEK", "ÖBÜR",
        "ÖÇ", "ÖDEM", "ÖDEV", "ÖDÜL", "ÖDÜN", "ÖFKE", "ÖĞE", "ÖĞLE", "ÖĞRENCİ", "ÖĞÜT",
        "ÖKÜZ", "ÖLÇEK", "ÖLÇÜ", "ÖLÜM", "ÖMÜR", "ÖN", "ÖNCÜ", "ÖNEM", "ÖNERİ", "ÖNLEM",
        "ÖPÜCÜK", "ÖRDEK", "ÖRGÜ", "ÖRNEK", "ÖRTÜ", "ÖTE", "ÖTEKİ", "ÖTÜM", "ÖVGÜ", "ÖYKÜ",
        "ÖZ", "ÖZDEŞ", "ÖZEL", "ÖZEN", "ÖZET", "ÖZGÜ", "ÖZGÜR", "ÖZLEM", "ÖZNE", "ÖZÜR",
        "PAÇA", "PAHA", "PAK", "PAKET", "PALA", "PALET", "PALTO", "PAMUK", "PANCAR", "PANEL",
        "PANİK", "PANO", "PAPATYA", "PARA", "PARÇA", "PARK", "PARLAK", "PARMAK", "PARTİ",
        "PAS", "PASAJ", "PASTA", "PAŞA", "PATEN", "PATİK", "PATRON", "PAY", "PAYDA", "PAZAR",
        "PEÇE", "PEDAL", "PEK", "PEKMEZ", "PEMBE", "PENÇE", "PERDE", "PERİ", "PERON", "PEŞ",
        "PEŞİN", "PETEK", "PEYNİR", "PINAR", "PIRASA", "PIRLANTA", "PİDE", "PİL", "PİLAV",
        "PİLOT", "PİM", "PİPO", "PİRİNÇ", "PİS", "PİST", "PİŞMAN", "PİYADE", "PİYANO", "PLAJ",
        "PLAKA", "PLAN", "PLATO", "PLAZA", "POĞAÇA", "POLEN", "POLİS", "POMPA", "POST", "POSTA",
        "POT", "POTA", "POZ", "PRATİK", "PRENS", "PROJE", "PROVA", "PUAN", "PUDRA", "PUL",
        "PUS", "PUSULA", "PUT", "PÜF", "PÜRÜZ", "RAB", "RADAR", "RADYO", "RAF", "RAĞBET",
        "RAHAT", "RAHİM", "RAHİP", "RAKAM", "RAKİP", "RAKIT", "RAMAK", "RAMPA", "RANDIMAN",
        "RANT", "RAPOR", "RAST", "RAY", "RAZİ", "REÇEL", "REÇETE", "RED", "REFAH", "REHBER",
        "REHİN", "REİS", "REJİM", "REKLAM", "REKOR", "RENDE", "RENK", "RESİM", "RESMİ", "REST",
        "REVİR", "REY", "REYON", "REZİL", "RİCA", "RİMEL", "RİSK", "RİTİM", "RİVA", "ROBA",
        "ROBOT", "ROKA", "ROL", "ROMAN", "ROTA", "ROZET", "RÖLÖVE", "RUH", "RUJ", "RULO",
        "RUMUZ", "RÜŞVET", "RÜTBE", "RÜYA", "RÜZGAR", "SAAT", "SABAH", "SABAN", "SABIR", "SABİT",
        "SABUN", "SAÇ", "SAÇMA", "SADIK", "SADRAZAM", "SAF", "SAFA", "SAFHA", "SAFİR", "SAĞ",
        "SAĞIR", "SAĞLAM", "SAHA", "SAHAN", "SAHİ", "SAHİP", "SAHNE", "SAHTE", "SAKA", "SAKAL",
        "SAKAR", "SAKAT", "SAKIN", "SAKIZ", "SAKİN", "SAKLI", "SAL", "SALA", "SALATA", "SALÇA",
        "SALEP", "SALGI", "SALIH", "SALI", "SALIK", "SALİM", "SALON", "SALT", "SAMAN", "SAMİMİ",
        "SAN", "SANAL", "SANAT", "SANCI", "SANDIK", "SANE", "SANIK", "SANKİ", "SAP", "SAPA",
        "SARAY", "SARF", "SARGI", "SARI", "SARIK", "SARMA", "SARP", "SATIH", "SATIR", "SATIŞ",
        "SAVAŞ", "SAVCI", "SAVUN", "SAY", "SAYAÇ", "SAYFA", "SAYGI", "SAYI", "SAYIM", "SAZ",
        "SEBEP", "SEBZE", "SECDE", "SEÇİM", "SEÇKİN", "SEDA", "SEDEF", "SEDİR", "SEDYE", "SEFA",
        "SEFER", "SEHER", "SEKİZ", "SEKTÖR", "SEL", "SELAM", "SELE", "SELİ", "SEMA", "SEMPTOM",
        "SEMT", "SEN", "SENET", "SENE", "SEPET", "SER", "SERA", "SERBEST", "SERÇE", "SEREN",
        "SERGİ", "SERİ", "SERİN", "SERP", "SERT", "SERÜVEN", "SERVET", "SERVİS", "SES", "SEVGİ",
        "SEVİ", "SEVİYE", "SEYİR", "SEZİ", "SEZON", "SIĞ", "SIK", "SIKI", "SILA", "SINAV",
        "SINIF", "SINIR", "SIRA", "SIR", "SIRIK", "SIRMA", "SIRT", "SIVA", "SIVI", "SIZ",
        "SİCİL", "SİDİK", "SİFİR", "SİGARA", "SİHİR", "SİKKE", "SİLAH", "SİLGİ", "SİLİK",
        "SİLK", "SİLME", "SİMA", "SİMGE", "SİMİT", "SİNEMA", "SİNER", "SİNİR", "SİNSİ",
        "SİNYAL", "SİPARİŞ", "SİPER", "SİRK", "SİRKE", "SİSTEM", "SİTE", "SİVİL", "SİVRİ",
        "SİYAH", "SİYASET", "SİZ", "SKOR", "SOBA", "SODA", "SOFRA", "SOFU", "SOĞAN", "SOĞUK",
        "SOHBET", "SOKAK", "SOKET", "SOL", "SOLUK", "SOLUN", "SOM", "SOMUT", "SON", "SONRA",
        "SONUÇ", "SORGU", "SORU", "SORUN", "SOS", "SOY", "SOYA", "SOYUT", "SÖKÜM", "SÖYLEM",
        "SÖZ", "SÖZCÜK", "SÖZLÜK", "SPOR", "STAD", "STAJ", "STAND", "START", "STATÜ", "STİL",
        "STOK", "SU", "SUAL", "SUÇ", "SUDAN", "SUFLÖR", "SULH", "SULTAN", "SULU", "SUNAK",
        "SUNUM", "SUR", "SURAT", "SURET", "SUSAM", "SUT", "SÜLALE", "SÜNGER", "SÜNNET", "SÜPER",
        "SÜRÇ", "SÜRE", "SÜREÇ", "SÜRGÜN", "SÜRÜ", "SÜRÜM", "SÜS", "SÜT", "SÜTUN", "SÜZME",
        "ŞAFAK", "ŞAH", "ŞAHİN", "ŞAHIS", "ŞAHİT", "ŞAİR", "ŞAKA", "ŞAL", "ŞAM", "ŞAMPİYON",
        "ŞAN", "ŞANS", "ŞAPKA", "ŞARAP", "ŞARKI", "ŞART", "ŞAŞI", "ŞATO", "ŞEHİR", "ŞEHİT",
        "ŞEKER", "ŞEKİL", "ŞELALE", "ŞEMA", "ŞEMSİYE", "ŞEN", "ŞEREF", "ŞERİT", "ŞEF", "ŞEY",
        "ŞEYH", "ŞIFRE", "ŞIK", "ŞİFA", "ŞİFRE", "ŞİİR", "ŞİKAYET", "ŞİMDİ", "ŞİRİN", "ŞİŞ",
        "ŞİŞE", "ŞOFÖR", "ŞOK", "ŞÖHRET", "ŞÖLEN", "ŞÖVALYE", "ŞU", "ŞUBAT", "ŞUBE", "ŞURUP",
        "ŞÜPHE", "TABAK", "TABAN", "TABELA", "TABİ", "TABİAT", "TABLO", "TABU", "TABUR", "TAÇ",
        "TAHTA", "TAKAS", "TAKIM", "TAKİP", "TAKKE", "TAKMA", "TAKSİ", "TAKVİM", "TALAN",
        "TALEP", "TALİH", "TALİM", "TAM", "TAMAM", "TAMİR", "TANE", "TANIK", "TANIM", "TANRI",
        "TANSIYON", "TAPA", "TAPU", "TARAF", "TARAK", "TARİF", "TARİH", "TARIM", "TARLA",
        "TARTI", "TAS", "TASA", "TASAR", "TASMA", "TAŞ", "TAŞIT", "TAT", "TATAR", "TATİL",
        "TATLI", "TAVA", "TAVAN", "TAVIR", "TAVLA", "TAVŞAN", "TAVUK", "TAY", "TAYFA", "TAYİN",
        "TAZE", "TAZİ", "TEBESSÜM", "TEBRİK", "TECRÜBE", "TEDAVİ", "TEDBİR", "TEĞMEN", "TEHDİT",
        "TEK", "TEKER", "TEKİL", "TEKİR", "TEKLİF", "TEKNE", "TEKNİK", "TEKRAR", "TEL", "TELAŞ",
        "TELEFON", "TELGRAF", "TELVE", "TEMAS", "TEMBEL", "TEMEL", "TEMİN", "TEMİZ", "TEMPO",
        "TENEKE", "TENHA", "TENİS", "TENTE", "TEORİ", "TEPE", "TEPKİ", "TEPSİ", "TER", "TERAZİ",
        "TERBİ", "TERCİH", "TERE", "TERİM", "TERK", "TERLİK", "TERMAL", "TERS", "TERTİP",
        "TERZİ", "TESİS", "TESLİM", "TEST", "TESTİ", "TEŞVİK", "TETİK", "TEYZE", "TEZ", "TEZGAH",
        "TIBBİ", "TIĞ", "TIK", "TIKAN", "TILSIM", "TIN", "TIP", "TIRAŞ", "TIR", "TIRNAK",
        "TİCARET", "TİLKİ", "TİM", "TİMSAH", "TİP", "TİTRE", "TİYATRO", "TOHUM", "TOK", "TOKA",
        "TOKAT", "TOLERANS", "TOMAR", "TON", "TOP", "TOPAZ", "TOPLAM", "TOPLUM", "TOPUK", "TORBA",
        "TORUN", "TOST", "TOY", "TOZ", "TÖRE", "TÖREN", "TRAFİK", "TREN", "TRİBÜN", "TUĞLA",
        "TUHAF", "TULUM", "TUNÇ", "TUR", "TURA", "TURİST", "TURNA", "TURŞU", "TURUNÇ", "TUŞ",
        "TUT", "TUTAM", "TUTAR", "TUTKU", "TUTUM", "TUVAL", "TUZ", "TUZAK", "TUZLU", "TÜCCAR",
        "TÜFEK", "TÜKEN", "TÜL", "TÜM", "TÜMEN", "TÜMÖR", "TÜNEL", "TÜR", "TÜRBAN", "TÜRBE",
        "TÜREV", "TÜRK", "TÜRKÇE", "TÜRKÜ", "TÜRLÜ", "TÜTÜN", "TÜY", "TÜZÜK", "UCUZ", "UÇ",
        "UÇAK", "UÇAR", "UÇMA", "UÇUK", "UÇURUM", "UÇUŞ", "UFAK", "UFUK", "UĞRAŞ", "UĞUR",
        "UHDE", "UKDE", "ULAŞ", "ULU", "ULUS", "UMDE", "UMMAN", "UMRE", "UMUR", "UMUT", "UN",
        "UNSUR", "UNVAN", "UR", "URBA", "URFA", "US", "USAN", "USTA", "USUL", "UTANÇ", "UYAK",
        "UYARI", "UYDU", "UYGAR", "UYGUN", "UYKU", "UYUM", "UYUZ", "UZAK", "UZAM", "UZAY",
        "UZMAN", "UZUN", "UZUV", "ÜCRET", "ÜÇ", "ÜÇGEN", "ÜÇÜZ", "ÜLKE", "ÜLKER", "ÜLKÜ",
        "ÜMİT", "ÜMMET", "ÜN", "ÜNİTE", "ÜNLÜ", "ÜNSÜZ", "ÜNVAN", "ÜREME", "ÜRKÜ", "ÜRÜN",
        "ÜS", "ÜSLUP", "ÜST", "ÜSTAT", "ÜSTÜN", "ÜŞEN", "ÜTÜ", "ÜVEY", "ÜYE", "ÜZENGİ",
        "ÜZGÜN", "ÜZÜM", "ÜZÜNTÜ", "VAAT", "VADE", "VADİ", "VAGON", "VAH", "VAHİM", "VAHİY",
        "VAHŞİ", "VAKAR", "VAKIF", "VAKİT", "VALE", "VALİ", "VALİZ", "VAMPİR", "VAN", "VAPUR",
        "VAR", "VARİL", "VARIŞ", "VARLIK", "VAROŞ", "VASAT", "VASIF", "VASİYET", "VATAN",
        "VATKA", "VAZO", "VE", "VEBA", "VECİBE", "VEDA", "VEFA", "VEKİL", "VELİ", "VEREM",
        "VERGİ", "VERİ", "VERİM", "VESİLE", "VEYA", "VEZİR", "VEZNE", "VİCDAN", "VİDA",
        "VİDEO", "VİLLA", "VİNÇ", "VİRAJ", "VİRAN", "VİRÜS", "VİTES", "VİTRİN", "VİZE",
        "VİZYON", "VOKAL", "VOLKAN", "VOLT", "VURGU", "VURUŞ", "VÜCUT", "YABAN", "YAĞ",
        "YAĞIŞ", "YAĞIZ", "YAĞMA", "YAĞMUR", "YAHUDİ", "YAKA", "YAKIN", "YAKIT", "YAKUT",
        "YALAN", "YALAZ", "YALIN", "YALNIZ", "YAMA", "YAMAÇ", "YAMAN", "YAN", "YANA", "YANAK",
        "YANGIN", "YANIK", "YANIT", "YANKI", "YANLIŞ", "YAPAY", "YAPI", "YAPIM", "YAPRAK",
        "YAR", "YARA", "YARAR", "YARAT", "YARDA", "YAREN", "YARGI", "YARI", "YARIM", "YARIN",
        "YARIŞ", "YARMA", "YAS", "YASA", "YASAK", "YASAL", "YASTIK", "YAŞ", "YAŞAM", "YAŞLI",
        "YAT", "YATAK", "YATAY", "YATIR", "YAVAŞ", "YAVER", "YAVRU", "YAVUZ", "YAY", "YAYA",
        "YAYGI", "YAYIN", "YAYLA", "YAYLIM", "YAZ", "YAZAR", "YAZGI", "YAZI", "YAZIK",
        "YAZIM", "YAZIN", "YEDEK", "YEDİ", "YEĞEN", "YEK", "YELE", "YELEK", "YELKEN", "YEM",
        "YEMEK", "YEMİN", "YEMİŞ", "YEN", "YENGE", "YENGİ", "YENİ", "YER", "YEREL", "YERLİ",
        "YEŞİL", "YETENEK", "YETER", "YETİM", "YETKİ", "YETMİŞ", "YIĞIN", "YIKIM", "YIL",
        "YILAN", "YILDIZ", "YILGI", "YILKI", "YİNE", "YİRMİ", "YİTİK", "YİYECEK", "YOĞUN",
        "YOK", "YOKSA", "YOKUŞ", "YOL", "YOLCU", "YOLDAŞ", "YOLSUZ", "YONCA", "YONGA", "YORGUN",
        "YORUM", "YOSUN", "YÖN", "YÖNTEM", "YUDUM", "YUHA", "YUFKA", "YUMRU", "YUMRUK", "YUMURTA",
        "YUNUS", "YURT", "YUVARLAK", "YUVA", "YÜCE", "YÜK", "YÜKLEM", "YÜKSEK", "YÜN", "YÜREK",
        "YÜRÜ", "YÜZ", "YÜZBAŞI", "YÜZDE", "YÜZEY", "YÜZME", "YÜZÜK", "ZAFER", "ZAHİR",
        "ZAHMET", "ZALİM", "ZAM", "ZAMAN", "ZAMİR", "ZAMK", "ZAN", "ZANAAT", "ZAR", "ZARAR",
        "ZARF", "ZARİF", "ZAT", "ZATEN", "ZAYIF", "ZEBRA", "ZEDE", "ZEHİR", "ZEKA", "ZEKİ",
        "ZELZELE", "ZEMİN", "ZENGİN", "ZERRE", "ZEVK", "ZEYTİN", "ZID", "ZIHIN", "ZIL",
        "ZIMBA", "ZIRH", "ZIT", "ZİYADE", "ZİYAFET", "ZİYAN", "ZİYARET", "ZİHNİ", "ZİL",
        "ZİNCİR", "ZİNDAN", "ZİRA", "ZİRAAT", "ZİRVE", "ZİYA", "ZOR", "ZORBA", "ZORLU",
        "ZUHUR", "ZULÜM", "ZÜMRÜT", "ZÜRAFA"
    )

    private val letterPoints = mapOf(
        'A' to 1, 'E' to 1, 'İ' to 1, 'I' to 2, 'K' to 1, 'L' to 1, 'M' to 2, 'N' to 1,
        'R' to 1, 'T' to 1, 'S' to 2, 'U' to 2, 'Ü' to 3, 'O' to 2, 'Ö' to 4, 'B' to 3,
        'D' to 3, 'Y' to 3, 'Z' to 4, 'C' to 4, 'Ç' to 4, 'G' to 5, 'Ğ' to 8, 'H' to 5,
        'P' to 5, 'Ş' to 4, 'V' to 7, 'F' to 7, 'J' to 10
    )

    private val vowels = listOf('A', 'E', 'İ', 'I', 'O', 'U', 'Ü')
    private val consonants = listOf('K', 'L', 'M', 'N', 'R', 'S', 'T', 'D', 'B', 'Y', 'Z', 'Ç', 'Ş', 'G', 'P')

    fun generateRack(random: Random = Random.Default): List<Char> {
        val rack = mutableListOf<Char>()
        repeat(3) { rack += vowels.random(random) }
        repeat(5) { rack += consonants.random(random) }
        return rack.shuffled(random)
    }

    fun validateAndScore(wordInput: String, rack: List<Char>): Result<Int> {
        val word = wordInput.trim().uppercase(trLocale)
        if (word.length < 3) {
            return Result.failure(IllegalArgumentException("En az 3 harfli bir kelime kurun"))
        }
        val available = rack.groupingBy { it }.eachCount().toMutableMap()
        for (ch in word) {
            val count = available[ch] ?: 0
            if (count <= 0) {
                return Result.failure(IllegalArgumentException("'$ch' harfi havuzda yeterli değil"))
            }
            available[ch] = count - 1
        }
        val isKnown = turkishWords.contains(word)
        if (!isKnown) {
            return Result.failure(IllegalArgumentException("'$word' sözlükte bulunamadı"))
        }
        val base = word.sumOf { letterPoints[it] ?: 2 }
        val lengthBonus = if (word.length >= 5) (word.length - 4) * 15 else 0
        return Result.success(base * 10 + lengthBonus)
    }

    fun findHintWords(rack: List<Char>, limit: Int = 3): List<String> {
        val rackCounts = rack.groupingBy { it }.eachCount()
        return turkishWords.asSequence()
            .filter { it.length in 3..rack.size }
            .filter { word ->
                val needed = word.groupingBy { it }.eachCount()
                needed.all { (ch, cnt) -> (rackCounts[ch] ?: 0) >= cnt }
            }
            .sortedByDescending { it.length }
            .take(limit)
            .toList()
    }
}

enum class MathOp(val symbol: String) {
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷"),
}

data class NumberPuzzle(
    val numbers: List<Int>,
    val target: Int,
)

object NumberDuelEngine {
    private val smallNumbers = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
    private val largeNumbers = listOf(25, 50, 75, 100)

    fun generatePuzzle(random: Random = Random.Default): NumberPuzzle {
        val pool = List(5) { smallNumbers.random(random) } + largeNumbers.random(random)
        val shuffled = pool.shuffled(random)
        val target = random.nextInt(120, 890)
        return NumberPuzzle(numbers = shuffled, target = target)
    }

    fun applyOp(a: Int, b: Int, op: MathOp): Int? {
        return when (op) {
            MathOp.ADD -> a + b
            MathOp.SUB -> if (a > b) a - b else if (b > a) b - a else null
            MathOp.MUL -> a * b
            MathOp.DIV -> when {
                b != 0 && a % b == 0 -> a / b
                a != 0 && b % a == 0 -> b / a
                else -> null
            }
        }
    }

    fun scoreFromDifference(diff: Int, remainingSec: Int): Int {
        val base = when {
            diff == 0 -> 150
            diff <= 5 -> 110
            diff <= 15 -> 75
            diff <= 35 -> 45
            else -> 15
        }
        val speedBonus = if (diff == 0) remainingSec * 2 else remainingSec / 2
        return (base + speedBonus).coerceAtLeast(10)
    }

    fun closenessText(bestValue: Int?, target: Int): String {
        if (bestValue == null) return "Henüz işlem yapılmadı"
        val diff = abs(bestValue - target)
        return if (diff == 0) "Tam isabet! ($bestValue)" else "Hedefe uzaklık: $diff ($bestValue)"
    }
}
