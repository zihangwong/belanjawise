package belanjawise.web;

import belanjawise.Category;

/**
 * The web pages in English, Chinese (简体中文) or Malay (Bahasa Melayu). Every text is written in
 * English in the code; this table gives the other two languages, keyed by that English text. A
 * text missing from the table is shown in English, so nothing breaks when a new sentence is added.
 * {0}, {1}... in a text are filled in with the values given to t(). Plain arrays.
 */
public final class I18n {

    /** English. */
    public static final String EN = "en";
    /** Simplified Chinese. */
    public static final String ZH = "zh";
    /** Malay. */
    public static final String MS = "ms";

    /** The languages, in the order the switcher shows them. */
    public static final String[] LANGS = {EN, ZH, MS};
    /** Each language's own name, matching LANGS. */
    public static final String[] NAMES = {"English", "中文", "Bahasa Melayu"};

    private I18n() {
    }

    /** {English, Chinese, Malay}. */
    private static final String[][] TABLE = {
        // navigation and common words
        {"Dashboard", "总览", "Papan Pemuka"},
        {"Add", "添加", "Tambah"},
        {"Transactions", "交易记录", "Transaksi"},
        {"Subscriptions", "订阅", "Langganan"},
        {"Report", "报告", "Laporan"},
        {"Advice", "建议", "Nasihat"},
        {"Settings", "设置", "Tetapan"},
        {"Admin", "管理员", "Pentadbir"},
        {"Log out ({0})", "退出登录（{0}）", "Log keluar ({0})"},
        {"All your payment apps in one ledger.", "所有付款应用，一本账。", "Semua aplikasi pembayaran anda dalam satu lejar."},
        {"Back", "返回", "Kembali"},
        {"Cancel", "取消", "Batal"},
        {"Something went wrong", "出错了", "Sesuatu tidak kena"},
        {"Page not found", "找不到页面", "Halaman tidak dijumpai"},
        {"Category", "类别", "Kategori"},
        {"Amount", "金额", "Jumlah"},
        {"Share", "占比", "Bahagian"},
        {"Date", "日期", "Tarikh"},
        {"Description", "描述", "Keterangan"},
        {"Amount (RM)", "金额 (RM)", "Jumlah (RM)"},
        {"Paid with", "付款方式", "Dibayar dengan"},
        {"Choose a category", "选择类别", "Pilih kategori"},
        {"Edit", "编辑", "Sunting"},
        {"Change", "更改", "Tukar"},
        {"Delete", "删除", "Padam"},
        {"Language", "语言", "Bahasa"},

        // offline and install
        {"Offline", "离线", "Luar talian"},
        {"You are offline", "你目前离线", "Anda di luar talian"},
        {"BelanjaWise needs the internet to load your data. Try again when you are connected.",
            "BelanjaWise 需要网络才能加载你的数据。连上网络后再试一次。",
            "BelanjaWise memerlukan internet untuk memuatkan data anda. Cuba lagi apabila anda disambungkan."},
        {"Try again", "重试", "Cuba lagi"},
        {"Install on your phone", "安装到手机", "Pasang pada telefon anda"},
        {"BelanjaWise can be added to your home screen and opens like an app.",
            "BelanjaWise 可以添加到主屏幕，像应用一样打开。",
            "BelanjaWise boleh ditambah pada skrin utama anda dan dibuka seperti aplikasi."},
        {"Install BelanjaWise", "安装 BelanjaWise", "Pasang BelanjaWise"},
        {"Android (Chrome): menu (three dots) > Install app or Add to Home screen.",
            "Android（Chrome）：菜单（右上角三个点）>“安装应用”或“添加到主屏幕”。",
            "Android (Chrome): menu (tiga titik) > Pasang aplikasi atau Tambah ke skrin utama."},
        {"iPhone (Safari): Share button > Add to Home Screen.",
            "iPhone（Safari）：分享按钮 >“添加到主屏幕”。",
            "iPhone (Safari): butang Kongsi > Tambah ke Skrin Utama."},
        {"On Android you can then share a payment receipt or copied notification to BelanjaWise and it opens the import form.",
            "安装后，在 Android 上可以把付款收据或复制的通知“分享”给 BelanjaWise，它会直接打开导入表单。",
            "Di Android anda kemudian boleh berkongsi resit pembayaran atau notifikasi yang disalin kepada BelanjaWise "
                + "dan ia membuka borang import."},
        {"Paste notifications", "粘贴通知", "Tampal notifikasi"},
        {"Add manually", "手动添加", "Tambah secara manual"},
        {"Automatic import", "自动导入", "Import automatik"},
        {"The app reads the payment notifications of Touch 'n Go, ShopeePay, GrabPay, Boost, MAE, CIMB and other banks, "
            + "and saves each payment for you. Other notifications are ignored.",
            "App 会读取 Touch 'n Go、ShopeePay、GrabPay、Boost、MAE、CIMB 和其他银行的付款通知，自动帮你记下每一笔。其他通知一律不读。",
            "Aplikasi ini membaca notifikasi pembayaran Touch 'n Go, ShopeePay, GrabPay, Boost, MAE, CIMB dan bank lain, "
                + "dan menyimpan setiap pembayaran untuk anda. Notifikasi lain diabaikan."},
        {"On: new payments are saved automatically.", "已开启：新的付款会自动记录。",
            "Hidup: pembayaran baharu disimpan secara automatik."},
        {"Off: allow BelanjaWise to read notifications.", "未开启：请允许 BelanjaWise 读取通知。",
            "Mati: benarkan BelanjaWise membaca notifikasi."},
        {"Allow notification access once. New supported payment notifications are imported after that.",
            "只需授权一次通知读取权限，此后支持的应用发来的新付款通知会自动导入。",
            "Benarkan akses notifikasi sekali. Selepas itu, notifikasi pembayaran baharu yang disokong akan diimport."},
        {"Notification access settings", "通知读取权限设置", "Tetapan akses notifikasi"},

        // login
        {"This is a student project on the public internet. Don't reuse a password from another site and don't enter "
            + "bank card or account numbers.",
            "这是放在公开网络上的学生项目。不要使用你在其他网站用过的密码，也不要输入银行卡号或账户号码。",
            "Ini projek pelajar di internet awam. Jangan guna semula kata laluan dari laman lain dan jangan masukkan "
                + "nombor kad atau akaun bank."},
        {"Everything is deleted when the server restarts.", "服务器重启后所有数据都会被删除。",
            "Semua data dipadam apabila pelayan dimulakan semula."},
        {"Spend wisely", "聪明花钱", "Belanja dengan bijak"},
        {"BelanjaWise combines your Touch 'n Go, ShopeePay, GrabPay, Boost and bank payments in one ledger, sorts every "
            + "payment into a category, and gives you monthly tips.",
            "BelanjaWise 把你的 Touch 'n Go、ShopeePay、GrabPay、Boost 和银行付款合并到一本账里，自动给每笔付款分类，并每月给你理财建议。",
            "BelanjaWise menggabungkan pembayaran Touch 'n Go, ShopeePay, GrabPay, Boost dan bank anda dalam satu lejar, "
                + "mengasingkan setiap pembayaran mengikut kategori, dan memberi tip bulanan."},
        {"Username", "用户名", "Nama pengguna"},
        {"Password", "密码", "Kata laluan"},
        {"Log in", "登录", "Log masuk"},
        {"New here? Register", "第一次来？注册", "Baru di sini? Daftar"},
        {"Username (no spaces)", "用户名（不能有空格）", "Nama pengguna (tanpa ruang)"},
        {"Monthly income in RM (optional)", "每月收入 RM（可不填）", "Pendapatan bulanan dalam RM (pilihan)"},
        {"e.g. 3000", "例如 3000", "cth. 3000"},
        {"With your income you also get your savings rate and savings tips.", "填写收入后，还能看到储蓄率和储蓄建议。",
            "Dengan pendapatan anda, anda juga mendapat kadar simpanan dan tip simpanan."},
        {"Create account", "创建账号", "Cipta akaun"},
        {"Skip to content", "跳到主要内容", "Langkau ke kandungan"},
        {"Log out", "退出登录", "Log keluar"},
        {"BelanjaWise: all your payment apps in one ledger. A student project for a Java hackathon.",
            "BelanjaWise：所有付款应用，一本账。Java 黑客松学生项目。",
            "BelanjaWise: semua aplikasi pembayaran anda dalam satu lejar. Projek pelajar untuk hackathon Java."},
        {"Spend wisely · a student project", "聪明花钱 · 学生项目", "Belanja dengan bijak · projek pelajar"},
        {"RM1,284, a sample month", "RM1,284，一个示例月份", "RM1,284, contoh sebulan"},
        {"A sample month: six apps, one total", "示例月份：六个应用，一个总数", "Contoh sebulan: enam aplikasi, satu jumlah"},
        {"Every payment app in one ledger.", "所有付款应用，一本账。", "Setiap aplikasi pembayaran dalam satu lejar."},
        {"Paste the payment notifications from Touch 'n Go, ShopeePay, GrabPay, Boost and your bank. BelanjaWise sorts "
            + "every payment into a category and shows where the month went.",
            "粘贴 Touch 'n Go、ShopeePay、GrabPay、Boost 和银行的付款通知。BelanjaWise 会把每笔付款分类，告诉你这个月的钱花去了哪里。",
            "Tampal notifikasi pembayaran daripada Touch 'n Go, ShopeePay, GrabPay, Boost dan bank anda. BelanjaWise "
                + "mengasingkan setiap pembayaran mengikut kategori dan menunjukkan ke mana wang bulan ini pergi."},
        {"New here? Create an account", "第一次来？创建账号", "Baru di sini? Cipta akaun"},
        {"Reloads between your own accounts are not counted as spending", "自己账户之间的充值不算作支出",
            "Tambah nilai antara akaun anda sendiri tidak dikira sebagai perbelanjaan"},
        {"Public demo.", "公开演示。", "Demo awam."},
        {"Don't reuse a password from another site and don't enter bank card or account numbers.",
            "不要使用你在其他网站用过的密码，也不要输入银行卡号或账户号码。",
            "Jangan guna semula kata laluan dari laman lain dan jangan masukkan nombor kad atau akaun bank."},
        {"From notification to one picture", "从通知到一张全景图", "Daripada notifikasi kepada satu gambaran"},
        {"Copy one or many notifications from any app, with a blank line between them, and paste them in. BelanjaWise "
            + "reads the app, the amount and the shop.",
            "从任何应用复制一条或多条通知（每条之间空一行），粘贴进来。BelanjaWise 会读出应用、金额和商家。",
            "Salin satu atau banyak notifikasi daripada mana-mana aplikasi, dengan baris kosong di antaranya, dan tampalkan. "
                + "BelanjaWise membaca aplikasi, jumlah dan kedai."},
        {"Your earlier choices", "你以前的选择", "Pilihan anda sebelum ini"},
        {"Malaysian keywords", "马来西亚关键词", "Kata kunci Malaysia"},
        {"Sorted for you", "自动分类", "Diasingkan untuk anda"},
        {"Each payment gets a category: food, shopping, transport, bills and more. If none of the three knows the shop, "
            + "you pick once and it remembers.",
            "每笔付款都会有类别：饮食、购物、交通、账单等。如果三者都认不出这家店，你选一次，它就会记住。",
            "Setiap pembayaran mendapat kategori: makanan, membeli-belah, pengangkutan, bil dan lain-lain. Jika ketiga-tiganya "
                + "tidak mengenali kedai itu, anda pilih sekali dan ia akan ingat."},
        {"Sample month", "示例月份", "Contoh sebulan"},
        {"See the whole month", "看清整个月", "Lihat sebulan penuh"},
        {"Totals by category and by app, a daily chart, budget warnings, subscriptions and monthly tips, all in one place.",
            "按类别和应用的合计、每日图表、预算提醒、订阅和每月建议，全都在一个地方。",
            "Jumlah mengikut kategori dan aplikasi, carta harian, amaran bajet, langganan dan tip bulanan, semuanya di satu "
                + "tempat."},
        {"Wrong username or password.", "用户名或密码错误。", "Nama pengguna atau kata laluan salah."},
        {"Please enter a username and a password.", "请输入用户名和密码。", "Sila masukkan nama pengguna dan kata laluan."},
        {"A username cannot contain spaces or '|'.", "用户名不能包含空格或“|”。", "Nama pengguna tidak boleh mengandungi ruang atau '|'."},
        {"That username is already taken.", "这个用户名已被使用。", "Nama pengguna itu sudah diambil."},
        {"Monthly income: {0}", "每月收入：{0}", "Pendapatan bulanan: {0}"},

        // add page
        {"Add an expense", "添加支出", "Tambah perbelanjaan"},
        {"Merchant or description", "商家或描述", "Peniaga atau keterangan"},
        {"e.g. Restoran Ali Maju", "例如 Restoran Ali Maju", "cth. Restoran Ali Maju"},
        {"Add expense", "添加支出", "Tambah perbelanjaan"},
        {"The category is chosen automatically: your own earlier choices first, then Malaysian keywords, then AI. If none "
            + "of them knows the shop, you pick it.",
            "类别会自动选择：先看你以前的选择，再看马来西亚常见关键词，最后问 AI。如果都认不出这家店，就由你来选。",
            "Kategori dipilih secara automatik: pilihan anda sebelum ini dahulu, kemudian kata kunci Malaysia, kemudian AI. "
                + "Jika tiada yang mengenali kedai itu, anda yang memilih."},
        {"Paste payment notifications", "粘贴付款通知", "Tampal notifikasi pembayaran"},
        {"Shared from another app. Check it, then press Import.", "这是从其他应用分享过来的内容。确认无误后按“导入”。",
            "Dikongsi daripada aplikasi lain. Semak, kemudian tekan Import."},
        {"One or more notifications from any app (blank line between them)", "一条或多条任何应用的通知（每条之间空一行）",
            "Satu atau lebih notifikasi daripada mana-mana aplikasi (baris kosong di antaranya)"},
        {"Import", "导入", "Import"},
        {"Add income", "添加收入", "Tambah pendapatan"},
        {"e.g. Part-time job", "例如 兼职", "cth. Kerja sambilan"},
        {"Monthly budgets", "每月预算", "Bajet bulanan"},
        {"No budgets yet. You get a warning when a category spends faster than the month goes, when it reaches 80%, and when it goes over.",
            "还没有预算。某个类别花得比月份过得快、用到 80%、或超出时，都会提醒你。",
            "Belum ada bajet. Anda diberi amaran apabila sesuatu kategori berbelanja lebih laju daripada bulan berlalu, apabila ia mencapai 80%, dan apabila ia melebihi."},
        {"Limit (RM)", "上限 (RM)", "Had (RM)"},
        {"Enter 0 to remove a budget.", "输入 0 可删除预算。", "Masukkan 0 untuk membuang bajet."},
        {"Save budget", "保存预算", "Simpan bajet"},

        // dashboard
        {"Spent this month", "本月支出", "Dibelanjakan bulan ini"},
        {"last month by this day", "上个月同期", "bulan lepas pada hari yang sama"},
        {"Forecast for this month", "本月预计支出", "Ramalan bulan ini"},
        {"all of last month", "上个月全月", "seluruh bulan lepas"},
        {"at your current pace", "按目前的速度", "pada kadar semasa anda"},
        {"Today", "今天", "Hari ini"},
        {"yesterday", "昨天", "semalam"},
        {"This week", "本周", "Minggu ini"},
        {"last week by this day", "上周同期", "minggu lepas pada hari yang sama"},
        {"Expected savings", "预计储蓄", "Jangkaan simpanan"},
        {"Forecast is {0} over your income", "预计支出比收入多 {0}", "Ramalan melebihi pendapatan anda sebanyak {0}"},
        {"{0}% of your {1} income", "占你 {1} 收入的 {0}%", "{0}% daripada pendapatan {1} anda"},
        {"Received", "收到", "Diterima"},
        {"Set your income to see savings", "设置收入后可看到储蓄", "Tetapkan pendapatan untuk melihat simpanan"},
        {"Welcome to BelanjaWise", "欢迎使用 BelanjaWise", "Selamat datang ke BelanjaWise"},
        {"Paste the payment notifications from your e-wallets and banking apps, or add an expense, and this page fills with "
            + "your charts.",
            "粘贴电子钱包和银行应用的付款通知，或手动添加一笔支出，这一页就会出现你的图表。",
            "Tampal notifikasi pembayaran daripada e-dompet dan aplikasi bank anda, atau tambah perbelanjaan, dan halaman ini "
                + "akan dipenuhi carta anda."},
        {"Spending per day", "每日支出", "Perbelanjaan setiap hari"},
        {"{0} a day on average", "平均每天 {0}", "purata {0} sehari"},
        {"avg {0}/day", "日均 {0}", "purata {0}/hari"},
        {"about {0} at your current pace", "按目前速度约 {0}", "kira-kira {0} pada kadar semasa anda"},
        {"Where the money went", "钱花在哪里", "Ke mana wang pergi"},
        {"No spending this month yet.", "本月还没有支出。", "Belum ada perbelanjaan bulan ini."},
        {"spent", "已花", "dibelanja"},
        {"Payment apps", "付款应用", "Aplikasi pembayaran"},
        {"No payments this month yet.", "本月还没有付款。", "Belum ada pembayaran bulan ini."},
        {"Most money goes through {0}.", "花钱最多的是 {0}。", "Paling banyak wang melalui {0}."},
        {"You pay most often with {0}.", "最常用的是 {0}。", "Anda paling kerap membayar dengan {0}."},
        {"{0} payments - {1}% of spending", "{0} 笔付款 - 占支出 {1}%", "{0} pembayaran - {1}% daripada perbelanjaan"},
        {"{0} moved between your own accounts (reloads, bank to e-wallet) is not counted as spending.",
            "在你自己账户之间转移的 {0}（充值、银行转电子钱包）不算作支出。",
            "{0} yang dipindahkan antara akaun anda sendiri (tambah nilai, bank ke e-dompet) tidak dikira sebagai perbelanjaan."},
        {"Budgets", "预算", "Bajet"},
        {"Change budgets", "修改预算", "Tukar bajet"},
        {"Week by week", "每周对比", "Minggu demi minggu"},
        {"last week {0}", "上周 {0}", "minggu lepas {0}"},
        {"Week of {0}", "{0} 那一周", "Minggu {0}"},
        {"Week of {0} (so far)", "{0} 那一周（到目前）", "Minggu {0} (setakat ini)"},
        // dashboard chapters, landing story, paste preview and transaction filters (merged from main)
        {"Spent in {0}", "{0}支出", "Belanja pada {0}"},
        {"across 1 app", "来自 1 个应用", "melalui 1 aplikasi"},
        {"across {0} apps", "来自 {0} 个应用", "melalui {0} aplikasi"},
        {"No payments yet this month", "本月还没有付款", "Belum ada bayaran bulan ini"},
        {"Each app you pay with becomes one strand of this rosette.", "你用来付款的每个应用都会成为这朵花纹里的一条线。",
            "Setiap aplikasi yang anda guna untuk membayar menjadi satu jalur dalam roset ini."},
        {"Nothing spent yet this month. Paste a notification to begin.", "本月还没有支出。粘贴一条通知开始吧。",
            "Belum ada perbelanjaan bulan ini. Tampal satu pemberitahuan untuk bermula."},
        {"At this pace, the month ends at {0}.", "照这个速度，本月会花到 {0}。", "Pada kadar ini, bulan ini berakhir pada {0}."},
        {"That is {0} over your income.", "比你的收入多 {0}。", "Itu {0} melebihi pendapatan anda."},
        {"You keep about {0}% of your income.", "你能留下约 {0}% 的收入。", "Anda menyimpan kira-kira {0}% daripada pendapatan."},
        {"Get started", "开始使用", "Mula"},
        {"Done", "已完成", "Selesai"},
        {"Paste your own notifications", "粘贴你自己的通知", "Tampal pemberitahuan anda sendiri"},
        {"From Touch 'n Go, ShopeePay, GrabPay, Boost or your bank. You see what will be saved before you import.",
            "来自 Touch 'n Go、ShopeePay、GrabPay、Boost 或你的银行。导入前你会先看到将保存的内容。",
            "Daripada Touch 'n Go, ShopeePay, GrabPay, Boost atau bank anda. Anda nampak apa yang akan disimpan sebelum import."},
        {"Paste", "粘贴", "Tampal"},
        {"Set your monthly income", "设置每月收入", "Tetapkan pendapatan bulanan"},
        {"Unlocks your savings rate and savings tips.", "解锁储蓄率和储蓄建议。", "Membuka kadar simpanan dan tip simpanan."},
        {"Set income", "设置收入", "Tetapkan pendapatan"},
        {"No spending recorded yet this month.", "本月还没有支出记录。", "Belum ada perbelanjaan direkodkan bulan ini."},
        {"Your biggest day so far: {0}.", "目前花得最多的一天：{0}。", "Hari perbelanjaan terbesar setakat ini: {0}."},
        {"Nothing to sort yet.", "还没有可分类的内容。", "Belum ada apa-apa untuk diisih."},
        {"{0} took {1}% of it.", "{0}占了 {1}%。", "{0} mengambil {1}% daripadanya."},
        {"{0} took {1}% of it, and most of it went through {2}.", "{0}占了 {1}%，大部分通过 {2} 支付。",
            "{0} mengambil {1}% daripadanya, dan kebanyakannya melalui {2}."},
        {"This week so far: {0}.", "本周到目前：{0}。", "Minggu ini setakat ini: {0}."},
        {"This week so far: {0}, {1}% more than last week by this day.", "本周到目前：{0}，比上周同期多 {1}%。",
            "Minggu ini setakat ini: {0}, {1}% lebih daripada minggu lepas pada hari yang sama."},
        {"This week so far: {0}, {1}% less than last week by this day.", "本周到目前：{0}，比上周同期少 {1}%。",
            "Minggu ini setakat ini: {0}, {1}% kurang daripada minggu lepas pada hari yang sama."},
        {"Nothing unusual this month.", "本月没有异常。", "Tiada yang luar biasa bulan ini."},
        {"1 thing", "1 件事", "1 perkara"},
        {"{0} things", "{0} 件事", "{0} perkara"},
        {"{0} worth a look.", "{0}值得注意。", "{0} patut diberi perhatian."},
        {"Subscriptions cost {0} a month.", "订阅每月花 {0}。", "Langganan berharga {0} sebulan."},
        {"The month", "本月", "Bulan ini"},
        {"Pace", "速度", "Kadar"},
        {"Day by day", "每日", "Hari demi hari"},
        {"Where it went", "花在哪里", "Ke mana perginya"},
        {"Dashboard chapters", "仪表盘章节", "Bab papan pemuka"},
        {"Hold the note to the light:", "把钞票对着光：", "Suluh nota ini ke cahaya:"},
        {"move your pointer over it", "把指针移到上面", "gerakkan penunjuk di atasnya"},
        {"How it works", "使用方法", "Cara ia berfungsi"},
        {"Six apps. Six inboxes.", "六个应用，六个收件箱。", "Enam aplikasi. Enam peti masuk."},
        {"Touch 'n Go, ShopeePay, GrabPay, Boost, MAE and CIMB each tell you a little. None of them tells you the month.",
            "Touch 'n Go、ShopeePay、GrabPay、Boost、MAE 和 CIMB 各自只告诉你一点点，没有一个告诉你整个月。",
            "Touch 'n Go, ShopeePay, GrabPay, Boost, MAE dan CIMB masing-masing memberitahu sedikit. Tiada satu pun memberitahu "
                + "keseluruhan bulan."},
        {"Paste them. They sort themselves.", "粘贴进来，自动分类。", "Tampalkan. Ia mengisih sendiri."},
        {"BelanjaWise reads the app, the shop and the amount, files each payment under a category, and sets aside reloads "
            + "between your own accounts, because those are not spending.",
            "BelanjaWise 读取应用、商家和金额，把每笔付款归入类别，并把你自己账户之间的充值另外放着，因为那不算支出。",
            "BelanjaWise membaca aplikasi, kedai dan jumlah, memfailkan setiap bayaran di bawah kategori, dan mengasingkan "
                + "tambah nilai antara akaun anda sendiri, kerana itu bukan perbelanjaan."},
        {"Every app becomes a strand.", "每个应用都成为一条线。", "Setiap aplikasi menjadi satu jalur."},
        {"Your payments are printed into one note. Each app's strand is as thick as its share of what you spent.",
            "你的付款被印在同一张钞票上。每个应用的线条粗细等于它占你支出的比例。",
            "Bayaran anda dicetak pada satu nota. Ketebalan jalur setiap aplikasi sama dengan bahagiannya dalam perbelanjaan anda."},
        {"The month, in one picture.", "一张图看懂整个月。", "Sebulan, dalam satu gambar."},
        {"One total, where it went, and what the rest of the month looks like at this pace.",
            "一个总数、钱花在哪里，以及照这个速度本月剩下的日子会怎样。",
            "Satu jumlah, ke mana perginya, dan bagaimana baki bulan ini pada kadar sekarang."},
        {"Create your ledger", "创建你的账本", "Cipta lejar anda"},
        {"Sample month · six apps", "示例月份 · 六个应用", "Bulan contoh · enam aplikasi"},
        {"Food & Drinks", "餐饮", "Makanan & Minuman"},
        {"Shopping", "购物", "Membeli-belah"},
        {"Own transfer, not spending", "自己账户间转账，不算支出", "Pindahan sendiri, bukan perbelanjaan"},
        {"Try three sample notifications", "试试三条示例通知", "Cuba tiga pemberitahuan contoh"},
        {"New shop: the AI or you will pick the category", "新商家：由 AI 或你来选类别",
            "Kedai baharu: AI atau anda akan pilih kategori"},
        {"Money in", "收入", "Wang masuk"},
        {"Between your own accounts, not spending", "自己账户之间，不算支出", "Antara akaun anda sendiri, bukan perbelanjaan"},
        {"1 payment found", "找到 1 笔付款", "1 bayaran dijumpai"},
        {"{0} payments found", "找到 {0} 笔付款", "{0} bayaran dijumpai"},
        {"{0} spending", "支出 {0}", "{0} perbelanjaan"},
        {"1 needs a look", "1 条需要检查", "1 perlu disemak"},
        {"{0} need a look", "{0} 条需要检查", "{0} perlu disemak"},
        {"Search shop or description", "搜索商家或描述", "Cari kedai atau keterangan"},
        {"Search transactions", "搜索交易", "Cari transaksi"},
        {"All categories", "所有类别", "Semua kategori"},
        {"All apps", "所有应用", "Semua aplikasi"},
        {"{0} transactions", "{0} 笔交易", "{0} transaksi"},
        {"{0} of {1} shown", "显示 {0} / {1}", "{0} daripada {1} dipaparkan"},
        {"Category for {0}", "{0} 的类别", "Kategori untuk {0}"},
        {"Own transfer", "自己账户转账", "Pindahan sendiri"},
        {"No transactions match. Clear the search or choose All apps.", "没有符合的交易。清空搜索或选择“所有应用”。",
            "Tiada transaksi sepadan. Kosongkan carian atau pilih Semua aplikasi."},
        {"Worth a look", "值得注意", "Patut diberi perhatian"},
        {"Over income", "超出收入", "Melebihi pendapatan"},
        {"At this pace you will spend {0} this month, {1} more than your income.",
            "按这个速度，你本月会花 {0}，比收入多 {1}。",
            "Pada kadar ini anda akan membelanjakan {0} bulan ini, {1} lebih daripada pendapatan anda."},
        {"{0} is getting expensive: {1} so far, you usually spend about {2} by this day.",
            "{0} 花得越来越多：目前已花 {1}，你平时到这一天大约只花 {2}。",
            "{0} semakin mahal: {1} setakat ini, biasanya anda membelanjakan kira-kira {2} menjelang hari ini."},
        {"Nothing unusual: no category is clearly above your usual spending.", "没有异常：没有哪个类别明显高于平时。",
            "Tiada yang luar biasa: tiada kategori yang jelas melebihi perbelanjaan biasa anda."},
        {"{0} a month", "每月 {0}", "{0} sebulan"},
        {"{0} - next charge around {1}", "{0} - 下次扣款约在 {1}", "{0} - caj seterusnya sekitar {1}"},
        {"No subscriptions found yet. Netflix, Spotify, iCloud and anything that charges the same amount every month will "
            + "show up here.",
            "还没发现订阅。Netflix、Spotify、iCloud 以及每月扣同样金额的服务都会显示在这里。",
            "Belum ada langganan dijumpai. Netflix, Spotify, iCloud dan apa-apa yang mengecaj jumlah yang sama setiap bulan "
                + "akan dipaparkan di sini."},
        {"All subscriptions", "全部订阅", "Semua langganan"},
        {"nothing to compare with {0}", "{0}没有可比较的数据", "tiada perbandingan dengan {0}"},
        {"no spending yet", "还没有支出", "belum ada perbelanjaan"},
        {"same as {0}", "与{0}相同", "sama seperti {0}"},
        {"{0}% more than {1}", "比{1}多 {0}%", "{0}% lebih daripada {1}"},
        {"{0}% less than {1}", "比{1}少 {0}%", "{0}% kurang daripada {1}"},

        // budgets
        {"Over budget", "超出预算", "Melebihi bajet"},
        {"Almost used up", "快用完了", "Hampir habis"},
        {"{0} left", "剩 {0}", "baki {0}"},
        {"{0} over", "超出 {0}", "lebih {0}"},
        {"{0} of {1}", "{0} / {1}", "{0} daripada {1}"},
        {"Over budget: {0} is at {1} of {2} ({3}%) this month, {4} more than planned.",
            "超出预算：本月{0}已花 {1}，预算 {2}（{3}%），比计划多 {4}。",
            "Melebihi bajet: {0} telah mencapai {1} daripada {2} ({3}%) bulan ini, {4} lebih daripada yang dirancang."},
        {"Almost at your budget: {0} is at {1} of {2} ({3}%) this month, {4} left.",
            "快到预算了：本月{0}已花 {1}，预算 {2}（{3}%），还剩 {4}。",
            "Hampir mencapai bajet: {0} telah mencapai {1} daripada {2} ({3}%) bulan ini, baki {4}."},
        {"Please choose a category for the budget.", "请为预算选择一个类别。", "Sila pilih kategori untuk bajet."},
        {"Budget removed: {0}", "已删除预算：{0}", "Bajet dibuang: {0}"},
        {"Budget saved: {0} {1} a month.", "已保存预算：{0} 每月 {1}。", "Bajet disimpan: {0} {1} sebulan."},

        // subscriptions page
        {"Still charging, per month", "仍在扣款，每月", "Masih dicaj, sebulan"},
        {"Per year", "每年", "Setahun"},
        {"if nothing changes", "如果不做改变", "jika tiada perubahan"},
        {"No subscriptions found yet. BelanjaWise lists well-known services (Netflix, Spotify, iCloud, ChatGPT, gyms...) "
            + "and anything that charges about the same amount every month.",
            "还没发现订阅。BelanjaWise 会列出常见服务（Netflix、Spotify、iCloud、ChatGPT、健身房……）以及每月扣差不多金额的项目。",
            "Belum ada langganan dijumpai. BelanjaWise menyenaraikan perkhidmatan terkenal (Netflix, Spotify, iCloud, ChatGPT, "
                + "gim...) dan apa-apa yang mengecaj jumlah yang hampir sama setiap bulan."},
        {"Service", "服务", "Perkhidmatan"},
        {"Monthly", "每月", "Bulanan"},
        {"Yearly", "每年", "Tahunan"},
        {"Charged", "已扣款", "Dicaj"},
        {"Last charge", "上次扣款", "Caj terakhir"},
        {"Next expected", "预计下次", "Dijangka seterusnya"},
        {"Status", "状态", "Status"},
        {"{0} months", "{0} 个月", "{0} bulan"},
        {"Charging", "扣款中", "Masih dicaj"},
        {"Stopped", "已停止", "Berhenti"},
        {"Tip: cancel what you no longer use. Every RM10 a month is RM120 a year.",
            "提示：取消不再使用的订阅。每月 RM10 就是每年 RM120。",
            "Tip: batalkan apa yang tidak lagi digunakan. Setiap RM10 sebulan ialah RM120 setahun."},

        // adding
        {"Please enter a description.", "请输入描述。", "Sila masukkan keterangan."},
        {"That is not a valid date.", "日期无效。", "Tarikh itu tidak sah."},
        {"The AI was not sure. Please choose a category.", "AI 不确定。请选择一个类别。", "AI tidak pasti. Sila pilih kategori."},
        {"AI suggests: {0}. Keep it or choose another.", "AI 建议：{0}。可以保留，也可以选别的。",
            "AI mencadangkan: {0}. Kekalkan atau pilih yang lain."},
        {"AI is unavailable right now. Please choose a category yourself.", "AI 暂时不可用。请自己选择类别。",
            "AI tidak tersedia sekarang. Sila pilih kategori sendiri."},
        {"Which category?", "哪个类别？", "Kategori mana?"},
        {"BelanjaWise remembers your choice for this shop next time.", "BelanjaWise 会记住你为这家店选的类别，下次自动使用。",
            "BelanjaWise akan mengingati pilihan anda untuk kedai ini pada masa akan datang."},
        {"Save expense", "保存支出", "Simpan perbelanjaan"},
        {"Please choose a category.", "请选择一个类别。", "Sila pilih kategori."},
        {"Expense saved: {0}", "已保存支出：{0}", "Perbelanjaan disimpan: {0}"},
        {"Please enter a description and choose a category.", "请输入描述并选择类别。", "Sila masukkan keterangan dan pilih kategori."},
        {"Income saved: {0}", "已保存收入：{0}", "Pendapatan disimpan: {0}"},
        {"Import result", "导入结果", "Keputusan import"},
        {"Skipped", "已跳过", "Dilangkau"},
        {"check the category", "请检查类别", "semak kategori"},
        {"category from AI", "类别由 AI 判断", "kategori daripada AI"},
        {"Imported {0}, skipped {1}", "导入 {0} 条，跳过 {1} 条", "{0} diimport, {1} dilangkau"},
        {"See transactions", "查看交易记录", "Lihat transaksi"},
        {"Please enter an amount, for example 12.50", "请输入金额，例如 12.50", "Sila masukkan jumlah, contohnya 12.50"},
        {"\"{0}\" is not a valid amount. Use a positive number with at most 2 decimals, for example 12.50",
            "“{0}”不是有效金额。请输入正数，最多 2 位小数，例如 12.50",
            "\"{0}\" bukan jumlah yang sah. Gunakan nombor positif dengan paling banyak 2 titik perpuluhan, contohnya 12.50"},
        {"The amount must be more than RM0.00", "金额必须大于 RM0.00", "Jumlah mesti lebih daripada RM0.00"},
        {"The notification text is empty.", "通知内容是空的。", "Teks notifikasi kosong."},
        {"This payment did not go through, so it was not saved.", "这笔付款没有成功，所以没有保存。",
            "Pembayaran ini tidak berjaya, jadi ia tidak disimpan."},
        {"Unknown app: paste a notification from Touch 'n Go, ShopeePay, GrabPay, Boost or a bank that shows an amount like "
            + "RM12.50.",
            "无法识别的应用：请粘贴来自 Touch 'n Go、ShopeePay、GrabPay、Boost 或银行、带有金额（如 RM12.50）的通知。",
            "Aplikasi tidak dikenali: tampal notifikasi daripada Touch 'n Go, ShopeePay, GrabPay, Boost atau bank yang "
                + "menunjukkan jumlah seperti RM12.50."},

        // transactions
        {"No transactions in this month.", "这个月没有交易记录。", "Tiada transaksi dalam bulan ini."},
        {"For money moved between your own bank and e-wallet accounts: it then counts as neither spending nor income",
            "用于在你自己的银行和电子钱包账户之间转移的钱：之后既不算支出也不算收入",
            "Untuk wang yang dipindahkan antara akaun bank dan e-dompet anda sendiri: ia tidak dikira sebagai perbelanjaan "
                + "atau pendapatan"},
        {"Between my own accounts", "自己账户之间转账", "Antara akaun saya sendiri"},
        {"Delete this transaction? This cannot be undone.", "删除这笔交易？删除后无法恢复。",
            "Padam transaksi ini? Ia tidak boleh dibatalkan."},
        {"Edit transaction", "编辑交易", "Sunting transaksi"},
        {"Expense", "支出", "Perbelanjaan"},
        {"Income", "收入", "Pendapatan"},
        {"Transfer between my own accounts", "自己账户之间的转账", "Pindahan antara akaun saya sendiri"},
        {"Save changes", "保存修改", "Simpan perubahan"},
        {"Transaction updated: {0}", "已更新交易：{0}", "Transaksi dikemas kini: {0}"},
        {"Category changed: {0}", "已更改类别：{0}", "Kategori ditukar: {0}"},
        {"Now counted as a transfer between your own accounts (not spending or income): {0}",
            "现在算作你自己账户之间的转账（不算支出或收入）：{0}",
            "Kini dikira sebagai pindahan antara akaun anda sendiri (bukan perbelanjaan atau pendapatan): {0}"},
        {"Transaction deleted.", "交易已删除。", "Transaksi dipadam."},

        // report and advice
        {"Advice from AI, based on your spending in {0}.", "AI 根据你 {0} 的支出给出的建议。",
            "Nasihat daripada AI, berdasarkan perbelanjaan anda pada {0}."},
        {"AI advice is unavailable right now. Here are basic tips instead.", "AI 建议暂时不可用。以下是基本建议。",
            "Nasihat AI tidak tersedia sekarang. Berikut ialah tip asas."},
        {"Tip: set your monthly income in Settings to see your savings rate and savings tips.",
            "提示：在“设置”里填写每月收入，就能看到储蓄率和储蓄建议。",
            "Tip: tetapkan pendapatan bulanan anda dalam Tetapan untuk melihat kadar simpanan dan tip simpanan."},
        {"This text is only available in English for now.", "这部分内容目前只有英文。", "Teks ini hanya tersedia dalam bahasa Inggeris buat masa ini."},

        // settings
        {"Monthly income", "每月收入", "Pendapatan bulanan"},
        {"Monthly income in RM (blank = not set)", "每月收入 RM（留空 = 不设置）", "Pendapatan bulanan dalam RM (kosong = tidak ditetapkan)"},
        {"Save income", "保存收入", "Simpan pendapatan"},
        {"Used only for your savings rate and savings tips.", "只用来计算储蓄率和给储蓄建议。",
            "Digunakan hanya untuk kadar simpanan dan tip simpanan anda."},
        {"AI", "AI", "AI"},
        {"AI is set up.", "AI 已设置。", "AI telah disediakan."},
        {"AI is not set up. BelanjaWise still works: you choose categories yourself and advice uses built-in rules.",
            "AI 未设置。BelanjaWise 仍然可以使用：类别由你自己选，建议使用内置规则。",
            "AI tidak disediakan. BelanjaWise masih berfungsi: anda memilih kategori sendiri dan nasihat menggunakan "
                + "peraturan terbina dalam."},
        {"Monthly income cleared.", "已清除每月收入。", "Pendapatan bulanan dikosongkan."},
        {"Monthly income saved: {0}", "已保存每月收入：{0}", "Pendapatan bulanan disimpan: {0}"},

        // admin
        {"System report", "系统报告", "Laporan sistem"},
        {"Users", "用户", "Pengguna"},
        {"Deleting users and editing keywords: use the console version.", "删除用户和编辑关键词：请使用控制台版本。",
            "Memadam pengguna dan menyunting kata kunci: gunakan versi konsol."},
        {"AI log", "AI 日志", "Log AI"},

        // category names (Category.label)
        {"Food", "饮食", "Makanan"},
        {"Shopping & Daily", "购物与日常", "Membeli-belah & Harian"},
        {"Transport", "交通", "Pengangkutan"},
        {"Bills", "账单", "Bil"},
        {"Entertainment", "娱乐", "Hiburan"},
        {"Transfer to People", "转账给他人", "Pindahan kepada Orang Lain"},
        {"Other", "其他", "Lain-lain"},
        {"Transfer In", "转入", "Pindahan Masuk"},
        {"Refund/Cashback", "退款/返现", "Bayaran Balik/Pulangan Tunai"},
        {"Other Income", "其他收入", "Pendapatan Lain"},
        {"Internal Transfer", "内部转账", "Pindahan Dalaman"},

        // report, advice and subscription charts
        {"No spending in this month.", "这个月没有支出。", "Tiada perbelanjaan bulan ini."},
        {"Spending by category", "按类别的支出", "Perbelanjaan mengikut kategori"},
        {"Nothing to compare yet.", "还没有可比较的数据。", "Belum ada apa-apa untuk dibandingkan."},
        {"This month", "本月", "Bulan ini"},
        {"Last month", "上个月", "Bulan lepas"},
        {"new", "新", "baharu"},
        {"same", "持平", "sama"},
        {"{0}: {1} this month, {2} last month", "{0}：本月 {1}，上个月 {2}", "{0}: {1} bulan ini, {2} bulan lepas"},
        {"Spending per day in {0}, darker is more", "{0} 每日支出，颜色越深花得越多", "Perbelanjaan harian {0}, lebih gelap lebih banyak"},
        {"Mon", "一", "Isn"},
        {"Tue", "二", "Sel"},
        {"Wed", "三", "Rab"},
        {"Thu", "四", "Kha"},
        {"Fri", "五", "Jum"},
        {"Sat", "六", "Sab"},
        {"Sun", "日", "Ahd"},
        {"still to come", "还没到", "belum tiba"},
        {"nothing spent", "没有支出", "tiada perbelanjaan"},
        {"Less", "少", "Kurang"},
        {"More", "多", "Lebih"},
        {"Biggest day", "花得最多的一天", "Hari paling banyak"},
        {"of the budget", "的预算", "daripada bajet"},
        {"Over by {0}", "超出 {0}", "Melebihi {0}"},
        {"{0}: about {1} around {2}", "{0}：约 {1}，{2} 左右", "{0}: kira-kira {1} sekitar {2}"},
        {"No charges expected in the next 30 days.", "接下来 30 天没有预计的扣款。", "Tiada caj dijangka dalam 30 hari akan datang."},
        {"Spent in {0} so far", "{0} 到目前为止的支出", "Dibelanjakan pada {0} setakat ini"},
        {"Nothing to compare with last month.", "没有上个月的数据可比较。", "Tiada data bulan lepas untuk dibandingkan."},
        {"Per day", "每天", "Sehari"},
        {"over {0} days", "共 {0} 天", "dalam {0} hari"},
        {"income received", "已收到的收入", "pendapatan diterima"},
        {"Between my accounts", "自己账户之间", "Antara akaun sendiri"},
        {"not counted as spending", "不算支出", "tidak dikira sebagai perbelanjaan"},
        {"Nothing spent yet.", "还没有支出。", "Belum ada perbelanjaan."},
        {"{0} took the most: {1}% of the month.", "{0} 花得最多：占本月 {1}%。", "{0} paling banyak: {1}% bulan ini."},
        {"No spending last month to compare with.", "上个月没有支出可比较。", "Tiada perbelanjaan bulan lepas untuk dibandingkan."},
        {"Up {0} on last month.", "比上个月多 {0}。", "Naik {0} berbanding bulan lepas."},
        {"Down {0} on last month.", "比上个月少 {0}。", "Turun {0} berbanding bulan lepas."},
        {"{0} against {1}", "{0} 对比 {1}", "{0} berbanding {1}"},
        {"This month has not started.", "这个月还没开始。", "Bulan ini belum bermula."},
        {"Money went out on {0} days.", "有 {0} 天花了钱。", "Wang keluar pada {0} hari."},
        {"{0} payments", "{0} 笔付款", "{0} bayaran"},
        {"No payments yet.", "还没有付款。", "Belum ada bayaran."},
        {"Paid through {0} apps.", "通过 {0} 个应用付款。", "Dibayar melalui {0} aplikasi."},
        {"Which app paid", "用哪个应用付款", "Aplikasi mana yang membayar"},
        {"No payments in this month.", "这个月没有付款。", "Tiada bayaran bulan ini."},
        {"No budgets set.", "还没设置预算。", "Tiada bajet ditetapkan."},
        {"Every budget held.", "所有预算都守住了。", "Semua bajet terkawal."},
        {"{0} budgets went over.", "{0} 个预算超支了。", "{0} bajet terlebih."},
        {"No budgets yet.", "还没有预算。", "Belum ada bajet."},
        {"Set one and it shows here as a meter.", "设置一个，这里就会显示进度条。", "Tetapkan satu dan ia dipaparkan di sini sebagai meter."},
        {"Read it as text", "以文字阅读", "Baca sebagai teks"},
        {"Also saved to {0}.", "也已保存到 {0}。", "Juga disimpan ke {0}."},
        {"Against last month", "对比上个月", "Berbanding bulan lepas"},
        {"Which app", "哪个应用", "Aplikasi mana"},
        {"Income against spending", "收入与支出", "Pendapatan berbanding perbelanjaan"},
        {"Left of your income", "收入还剩", "Baki pendapatan anda"},
        {"Spent beyond your income", "超出收入的支出", "Perbelanjaan melebihi pendapatan"},
        {"Savings rate {0}%", "储蓄率 {0}%", "Kadar simpanan {0}%"},
        {"Spent", "已花", "Dibelanjakan"},
        {"of your income", "的收入", "daripada pendapatan anda"},
        {"What to try", "可以试试", "Apa yang boleh dicuba"},
        {"No tips for this month yet.", "这个月还没有建议。", "Belum ada tip untuk bulan ini."},
        {"{0} a year", "每年 {0}", "{0} setahun"},
        {"Next 30 days", "接下来 30 天", "30 hari akan datang"},
        {"What each costs a year", "每项一年的花费", "Kos setahun setiap satu"},
        {"Nothing is still charging.", "没有仍在扣款的订阅。", "Tiada yang masih dicaj."},
        {"Safe to spend", "还能安心花", "Selamat dibelanjakan"},
        {"estimate", "估算", "anggaran"},
        {"Spending and bills are {0} past your income this month", "本月支出加账单已超出收入 {0}",
            "Perbelanjaan dan bil melebihi pendapatan anda sebanyak {0} bulan ini"},
        {"All of it is for today, the last day of the month", "今天是本月最后一天，全部都可以用在今天",
            "Semuanya untuk hari ini, hari terakhir bulan ini"},
        {"About {0} a day for the next {1} days", "接下来 {1} 天，每天约 {0}", "Kira-kira {0} sehari untuk {1} hari lagi"},
        {"Bills still to come", "待扣账单", "Bil akan datang"},
        {"So far you spend about {0} a day", "目前你每天花约 {0}", "Setakat ini anda belanja kira-kira {0} sehari"},
        {"Left", "剩余", "Baki"},
        {"From your {0} monthly income and the payments captured so far", "根据你每月 {0} 的收入和目前记录的付款估算",
            "Daripada pendapatan bulanan {0} anda dan bayaran yang direkodkan setakat ini"},
        {"past your income, bills included", "已超出收入（含账单）", "melebihi pendapatan, termasuk bil"},
        {"about {0} a day, {1} days left", "每天约 {0}，还剩 {1} 天", "kira-kira {0} sehari, {1} hari lagi"},
        {"On pace for {0}", "照此速度将达 {0}", "Mengikut kadar ini {0}"},
        {"{0}% of the month gone", "本月已过 {0}%", "{0}% bulan telah berlalu"},
        {"Spending too fast: {0} has used {1}% of its {2} budget with {3}% of the month gone. At this pace it ends near {4}.",
            "花得太快了：{0} 已用掉 {2} 预算的 {1}%，而本月才过了 {3}%。照这个速度，月底会到 {4} 左右。",
            "Berbelanja terlalu laju: {0} telah menggunakan {1}% daripada bajet {2} sedangkan baru {3}% bulan berlalu. Mengikut kadar ini ia berakhir sekitar {4}."},
        {"At this pace it ends near {0}.", "照这个速度，月底会到 {0} 左右。", "Mengikut kadar ini ia berakhir sekitar {0}."},
        {"At this pace you stay within it.", "照这个速度，你不会超出预算。", "Mengikut kadar ini anda kekal dalam bajet."},
        // the Android app's liquid glass home
        {"Home", "主页", "Utama"},
        {"Subs", "订阅", "Langganan"},
        {"Me", "我的", "Saya"},
        {"Good morning, {0}", "早上好，{0}", "Selamat pagi, {0}"},
        {"Good afternoon, {0}", "下午好，{0}", "Selamat petang, {0}"},
        {"Good evening, {0}", "晚上好，{0}", "Selamat malam, {0}"},
        {"Every payment app, one calm ledger.", "所有支付应用，一本清楚的账。", "Semua aplikasi pembayaran, satu lejar yang tenang."},
        {"Month ends near", "月底预计", "Hujung bulan sekitar"},
        {"Quick actions", "快捷操作", "Tindakan pantas"},
        {"BelanjaWise suggests", "BelanjaWise 建议", "Cadangan BelanjaWise"},
        {"Slow down to stay within your income", "放慢一点，才不会超过收入", "Perlahankan sedikit supaya tidak melebihi pendapatan"},
        {"At this pace the month ends at", "照这个速度，月底会花到", "Pada kadar ini, bulan ini berakhir pada"},
        {"{0} is above your usual", "{0}比平时多", "{0} melebihi kebiasaan"},
        {"So far this month, usually {0} by now", "本月到目前为止，平时这时大约 {0}", "Setakat ini bulan ini, biasanya {0} pada masa ini"},
        {"You are on track this month", "这个月控制得不错", "Bulan ini anda di landasan yang betul"},
        {"Expected savings by month end", "月底预计能存下", "Jangkaan simpanan pada hujung bulan"},
        {"Set your income to see what is safe to spend", "设置收入，看看还能安心花多少", "Tetapkan pendapatan untuk melihat jumlah selamat dibelanjakan"},
        {"Takes a few seconds in Settings", "在设置里几秒就好", "Hanya beberapa saat di Tetapan"},
        {"Just captured", "刚刚记录", "Baru direkod"},
        {"auto", "自动", "auto"},
        {"See all", "查看全部", "Lihat semua"},
        {"Yesterday", "昨天", "Semalam"},
        {"No payments captured yet. New payment notifications appear here.", "还没有记录到付款。新的付款通知会出现在这里。",
            "Belum ada pembayaran direkod. Notifikasi pembayaran baharu akan muncul di sini."},
        // 2.0: records to check, login limit, savings goals
        {"Too many wrong passwords. Please wait 5 minutes and try again.", "密码错误次数太多。请等 5 分钟后再试。",
            "Terlalu banyak kata laluan salah. Sila tunggu 5 minit dan cuba lagi."},
        {"Based on", "依据", "Berdasarkan"},
        {"Impact", "影响", "Kesan"},
        {"What you can do", "你可以怎么做", "Apa yang anda boleh buat"},
        {"Needs a look", "需要确认", "Perlu disemak"},
        {"These records may be wrong. Nothing changes until you choose.", "这些记录可能有误。在你选择之前，什么都不会改。",
            "Rekod ini mungkin salah. Tiada apa-apa berubah sehingga anda memilih."},
        {"Delete #{0}", "删除 #{0}", "Padam #{0}"},
        {"Keep both", "两笔都保留", "Simpan kedua-duanya"},
        {"Count as spending", "算作支出", "Kira sebagai perbelanjaan"},
        {"Keep as transfer", "保留为转账", "Kekalkan sebagai pindahan"},
        {"Make it a transfer", "改为转账", "Jadikan pindahan"},
        {"Keep as income", "保留为收入", "Kekalkan sebagai pendapatan"},
        {"Now counted as spending: {0}", "现在算作支出：{0}", "Kini dikira sebagai perbelanjaan: {0}"},
        {"Kept as it is. BelanjaWise will not ask about it again.", "已保持不变。BelanjaWise 不会再问这一条。",
            "Dikekalkan. BelanjaWise tidak akan bertanya mengenainya lagi."},
        {"Possible duplicate: {0} at {1}", "可能重复：{1} 的 {0}", "Mungkin berganda: {0} di {1}"},
        {"Recorded twice: #{0} on {1} ({2}) and #{3} on {4} ({5}).", "记录了两次：#{0}（{1}，{2}）和 #{3}（{4}，{5}）。",
            "Direkod dua kali: #{0} pada {1} ({2}) dan #{3} pada {4} ({5})."},
        {"If you paid once, your spending is {0} too high.", "如果你只付了一次，支出就多算了 {0}。",
            "Jika anda bayar sekali sahaja, perbelanjaan anda terlebih {0}."},
        {"Delete the extra one, or keep both if you really paid twice.", "删除多出来的一笔；如果你确实付了两次，就两笔都保留。",
            "Padam yang berlebihan, atau simpan kedua-duanya jika anda memang bayar dua kali."},
        {"Was this spending? {0} at {1}", "这是一笔支出吗？{1} 的 {0}", "Adakah ini perbelanjaan? {0} di {1}"},
        {"#{0} on {1} is saved as a move between your own accounts, so it is not counted as spending.", "#{0}（{1}）被记为你自己账户之间的转账，所以没有算进支出。",
            "#{0} pada {1} disimpan sebagai pindahan antara akaun anda sendiri, jadi ia tidak dikira sebagai perbelanjaan."},
        {"If it was a payment, your spending is {0} too low.", "如果这是一笔付款，支出就少算了 {0}。",
            "Jika ia satu bayaran, perbelanjaan anda terkurang {0}."},
        {"Count it as spending, or keep it as a transfer.", "把它算作支出，或保留为转账。",
            "Kira sebagai perbelanjaan, atau kekalkan sebagai pindahan."},
        {"Was this a card payment? {0} from {1}", "这是信用卡还款吗？来自 {1} 的 {0}", "Adakah ini bayaran kad? {0} daripada {1}"},
        {"#{0} on {1} is saved as money received.", "#{0}（{1}）被记为收到的钱。", "#{0} pada {1} disimpan sebagai wang diterima."},
        {"Paying off your own card is not income: your income looks {0} too high.", "还自己的信用卡不是收入：你的收入多算了 {0}。",
            "Membayar kad anda sendiri bukan pendapatan: pendapatan anda kelihatan terlebih {0}."},
        {"Make it a transfer between your own accounts, or keep it as income.", "改为你自己账户之间的转账，或保留为收入。",
            "Jadikan pindahan antara akaun anda sendiri, atau kekalkan sebagai pendapatan."},
        {"Please give the goal a name.", "请给目标起个名字。", "Sila beri nama kepada matlamat."},
        {"Please keep the goal's name to 40 characters.", "目标名称请不要超过 40 个字。", "Sila hadkan nama matlamat kepada 40 aksara."},
        {"The target must be more than RM0.00.", "目标金额必须大于 RM0.00。", "Sasaran mesti lebih daripada RM0.00."},
        {"You can have up to 10 goals. Finish or delete one first.", "最多可以有 10 个目标。请先完成或删除一个。",
            "Anda boleh ada sehingga 10 matlamat. Selesaikan atau padam satu dahulu."},
        {"The deadline is in the past.", "截止日期已经过了。", "Tarikh akhir sudah berlalu."},
        {"The deadline must be a date like 2027-06-30.", "截止日期必须是像 2027-06-30 这样的日期。",
            "Tarikh akhir mesti tarikh seperti 2027-06-30."},
        {"That goal does not exist.", "这个目标不存在。", "Matlamat itu tidak wujud."},
        // 2.0: home, insights, planning, unified money
        {"Set your monthly income to see how much you can still spend this month. Without it, BelanjaWise uses the average money you received in the last three months, and none is recorded yet.", "设置每月收入，就能看到本月还能花多少。没有设置时，BelanjaWise 会用过去三个月平均收到的钱，但目前还没有任何记录。",
            "Tetapkan pendapatan bulanan anda untuk melihat berapa banyak lagi yang boleh dibelanjakan bulan ini. Tanpanya, BelanjaWise menggunakan purata wang yang anda terima dalam tiga bulan lepas, dan belum ada yang direkodkan."},
        {"Over", "超支", "Melebihi"},
        {"Tight", "偏紧", "Ketat"},
        {"On track", "正常", "Terkawal"},
        {"Spending, bills and goal savings are {0} past your income this month.", "本月支出、账单和目标储蓄已超出收入 {0}。",
            "Perbelanjaan, bil dan simpanan matlamat melebihi pendapatan anda sebanyak {0} bulan ini."},
        {"All of it is for today, the last day of the month.", "全部都可以今天用，今天是本月最后一天。",
            "Semuanya untuk hari ini, hari terakhir bulan ini."},
        {"About {0} a day for the next {1} days.", "接下来 {1} 天，每天约 {0}。", "Kira-kira {0} sehari untuk {1} hari akan datang."},
        {"You usually spend about {0} a day.", "你平时每天约花 {0}。", "Biasanya anda berbelanja kira-kira {0} sehari."},
        {"Spent so far", "目前已花", "Dibelanjakan setakat ini"},
        {"Bills still due", "待付账单", "Bil belum dibayar"},
        {"Goal savings this month", "本月目标储蓄", "Simpanan matlamat bulan ini"},
        {"Monthly income (from Settings)", "每月收入（来自设置）", "Pendapatan bulanan (dari Tetapan)"},
        {"Average received a month (last 3 months)", "每月平均收到（近 3 个月）", "Purata diterima sebulan (3 bulan lepas)"},
        {"Set your real income in Settings", "在设置中填写真实收入", "Tetapkan pendapatan sebenar dalam Tetapan"},
        {"for a more exact number.", "数字会更准确。", "untuk angka yang lebih tepat."},
        {"Spending forecast", "支出预测", "Ramalan perbelanjaan"},
        {"The forecast starts after your first payments this month.", "本月有第一笔付款后就会开始预测。",
            "Ramalan bermula selepas bayaran pertama anda bulan ini."},
        {"This month will likely end near", "本月预计结束时约为", "Bulan ini dijangka berakhir sekitar"},
        {"Likely between {0} and {1}", "大概在 {0} 到 {1} 之间", "Mungkin antara {0} dan {1}"},
        {"Everyday spending: {0} a day for {1} days", "日常支出：每天 {0}，共 {1} 天",
            "Perbelanjaan harian: {0} sehari selama {1} hari"},
        {"The daily pace mixes this month ({0} a day) with last month ({1} a day).", "每日速度综合了本月（每天 {0}）和上个月（每天 {1}）。",
            "Kadar harian menggabungkan bulan ini ({0} sehari) dengan bulan lepas ({1} sehari)."},
        {"The daily pace mixes this month ({0} a day) with your last {2} months ({1} a day).", "每日速度综合了本月（每天 {0}）和过去 {2} 个月（每天 {1}）。",
            "Kadar harian menggabungkan bulan ini ({0} sehari) dengan {2} bulan lepas anda ({1} sehari)."},
        {"The daily pace comes from this month only: there is no earlier month yet.", "每日速度只来自本月：还没有更早的月份。",
            "Kadar harian hanya dari bulan ini: belum ada bulan sebelumnya."},
        {"Big one-off payments are not repeated: {0}.", "大额一次性付款不会重复计算：{0}。",
            "Bayaran besar sekali sahaja tidak diulang: {0}."},
        {"That is {0} more than your income.", "比你的收入多 {0}。", "Itu {0} lebih daripada pendapatan anda."},
        {"That leaves about {0} of your income.", "收入还会剩下约 {0}。",
            "Itu meninggalkan kira-kira {0} daripada pendapatan anda."},
        {"Smart alerts", "智能提醒", "Amaran pintar"},
        {"Nothing needs your attention right now: no budget is running out, nothing looks duplicated and no category is above your usual.", "目前没有需要处理的事：没有预算快用完，没有疑似重复，也没有类别高于平常。",
            "Tiada apa yang perlu perhatian sekarang: tiada bajet hampir habis, tiada yang kelihatan berganda dan tiada kategori melebihi biasa."},
        {"1 more alert", "还有 1 条提醒", "1 amaran lagi"},
        {"{0} more alerts", "还有 {0} 条提醒", "{0} amaran lagi"},
        {"Nothing needs your attention right now.", "目前没有需要处理的事。", "Tiada apa yang perlu perhatian sekarang."},
        {"{0} needs your attention.", "{0}需要你注意。", "{0} perlu perhatian anda."},
        {"{0} need your attention.", "{0}需要你注意。", "{0} perlu perhatian anda."},
        {"You are {0} past your income this month.", "本月你已超出收入 {0}。",
            "Anda telah melebihi pendapatan sebanyak {0} bulan ini."},
        {"You can still spend {0} this month, about {1} a day.", "本月还能安心花 {0}，每天约 {1}。",
            "Anda masih boleh berbelanja {0} bulan ini, kira-kira {1} sehari."},
        {"this month, refunds included", "本月，含退款", "bulan ini, termasuk bayaran balik"},
        {"Spending analytics and blind spots", "消费分析与盲点", "Analisis perbelanjaan dan titik buta"},
        {"Budgets and goals", "预算与目标", "Bajet dan matlamat"},
        {"Got it. This alert is hidden.", "好的，这条提醒已隐藏。", "Baik. Amaran ini disembunyikan."},
        {"Got it", "知道了", "Faham"},
        {"Main", "主导航", "Utama"},
        {"Goals", "目标", "Matlamat"},
        {"Insights", "洞察", "Wawasan"},
        {"No blind spots found in your recent spending.", "近期支出中没有发现盲点。",
            "Tiada titik buta ditemui dalam perbelanjaan terkini anda."},
        {"{0} you may not have noticed.", "有{0}你可能没注意到。", "{0} yang mungkin anda tidak perasan."},
        {"BelanjaWise looks for small payments that add up, payments far above your usual, and categories that keep growing. Nothing stands out right now.", "BelanjaWise 会找出积少成多的小额付款、远高于平常的付款，以及持续增长的类别。目前没有发现异常。",
            "BelanjaWise mencari bayaran kecil yang terkumpul, bayaran jauh melebihi biasa, dan kategori yang terus meningkat. Tiada yang menonjol sekarang."},
        {"Blind spots: patterns in your own payments that are easy to miss. Each one shows the payments behind it.", "盲点：你自己付款中容易忽略的规律。每一条都附上背后的付款数据。",
            "Titik buta: corak dalam bayaran anda yang mudah terlepas pandang. Setiap satu menunjukkan bayaran di sebaliknya."},
        {"Monthly report", "月度报告", "Laporan bulanan"},
        {"Blind spots", "盲点", "Titik buta"},
        {"Small payments add up: {0} at {1}", "小额付款积少成多：在 {1} 花了 {0}", "Bayaran kecil terkumpul: {0} di {1}"},
        {"{0} payments of {1} or less in the last 30 days, about {2} each.", "过去 30 天有 {0} 笔不超过 {1} 的付款，每笔约 {2}。",
            "{0} bayaran {1} atau kurang dalam 30 hari lepas, kira-kira {2} setiap satu."},
        {"That is about {0} a year.", "一年大约 {0}。", "Itu kira-kira {0} setahun."},
        {"Skip one in three and you keep about {0} a month.", "每三次省一次，每月可留下约 {0}。",
            "Langkau satu daripada tiga dan anda simpan kira-kira {0} sebulan."},
        {"Unusual payment: {0} at {1}", "异常付款：在 {1} 花了 {0}", "Bayaran luar biasa: {0} di {1}"},
        {"On {0}, #{1}. Your usual {2} payment is about {3}.", "{0}，#{1}。你平常一笔{2}付款约 {3}。",
            "Pada {0}, #{1}. Bayaran {2} biasa anda kira-kira {3}."},
        {"{0} more than a usual {1} payment.", "比一笔平常的{1}付款多 {0}。", "{0} lebih daripada bayaran {1} biasa."},
        {"Check that it was you and that the amount is right. If it was planned, nothing to do.", "确认是你本人付的、金额也正确。如果是计划内的，就不用处理。",
            "Pastikan ia dibuat oleh anda dan jumlahnya betul. Jika dirancang, tiada apa perlu dibuat."},
        {"Check it", "查看", "Semak"},
        {"{0} has gone up 3 months in a row", "{0}已连续 3 个月上涨", "{0} telah meningkat 3 bulan berturut-turut"},
        {"{0} a month more than three months ago.", "比三个月前每月多 {0}。", "{0} sebulan lebih daripada tiga bulan lalu."},
        {"A {0} budget of about {1} (your 3-month average) would hold it there.", "设定约 {1} 的{0}预算（你近 3 个月的平均）就能稳住。",
            "Bajet {0} kira-kira {1} (purata 3 bulan anda) akan mengekalkannya."},
        {"Set a budget", "设置预算", "Tetapkan bajet"},
        {"{0} is {1}% above your usual", "{0}比平常高 {1}%", "{0} {1}% melebihi biasa"},
        {"{0} so far this month. By this day you usually spend about {1} (average of earlier months).", "本月目前 {0}。到这一天你通常约花 {1}（之前月份的平均）。",
            "{0} setakat ini bulan ini. Menjelang hari ini biasanya anda berbelanja kira-kira {1} (purata bulan sebelumnya)."},
        {"{0} more than usual so far; about {1} more by the end of the month at this pace.", "目前比平常多 {0}；照这个速度，月底会多约 {1}。",
            "{0} lebih daripada biasa setakat ini; kira-kira {1} lebih menjelang hujung bulan pada kadar ini."},
        {"Look at this month's {0} payments and pick one to cut.", "看看本月的{0}付款，挑一项来减少。",
            "Lihat bayaran {0} bulan ini dan pilih satu untuk dikurangkan."},
        {"See payments", "查看付款", "Lihat bayaran"},
        {"Over budget: {0}", "超出预算：{0}", "Melebihi bajet: {0}"},
        {"{0} spent of your {1} budget ({2}%).", "{1} 的预算已花 {0}（{2}%）。", "{0} dibelanjakan daripada bajet {1} anda ({2}%)."},
        {"{0} more than you planned for {1}.", "比你为{1}计划的多 {0}。", "{0} lebih daripada yang anda rancang untuk {1}."},
        {"Pause {0} spending for the rest of the month, or raise the budget if it was too low.", "本月剩下的时间暂停{0}支出，或者如果预算定得太低就调高。",
            "Hentikan perbelanjaan {0} untuk baki bulan ini, atau naikkan bajet jika terlalu rendah."},
        {"{0} budget runs out around {1}", "{0}预算约在 {1} 用完", "Bajet {0} habis sekitar {1}"},
        {"{0} left of {1}. You spend about {2} a day on {3}.", "{1} 还剩 {0}。你每天在{3}上约花 {2}。",
            "Baki {0} daripada {1}. Anda berbelanja kira-kira {2} sehari untuk {3}."},
        {"At this pace you go over by about {0}.", "照这个速度会超出约 {0}。", "Pada kadar ini anda melebihi kira-kira {0}."},
        {"It runs out before the month ends.", "会在月底前用完。", "Ia habis sebelum hujung bulan."},
        {"Keep {0} to about {1} a day to make it last.", "把{0}控制在每天约 {1}，才能撑到月底。",
            "Hadkan {0} kepada kira-kira {1} sehari supaya bertahan."},
        {"At this pace you will spend more than your income", "照这个速度，你会花得比收入多",
            "Pada kadar ini anda akan berbelanja lebih daripada pendapatan"},
        {"Expected {0} this month (likely {1} to {2}), plus {3} for your goals, against {4} income.", "本月预计支出 {0}（大概 {1} 至 {2}），加上目标储蓄 {3}，而收入是 {4}。",
            "Dijangka {0} bulan ini (mungkin {1} hingga {2}), ditambah {3} untuk matlamat anda, berbanding pendapatan {4}."},
        {"Expected {0} this month (likely {1} to {2}), against {3} income.", "本月预计支出 {0}（大概 {1} 至 {2}），而收入是 {3}。",
            "Dijangka {0} bulan ini (mungkin {1} hingga {2}), berbanding pendapatan {3}."},
        {"About {0} more than you have for the month.", "比你本月拥有的多约 {0}。",
            "Kira-kira {0} lebih daripada yang anda ada untuk bulan ini."},
        {"Spend at most {0} a day for the next {1} days to stay within it.", "接下来 {1} 天每天最多花 {0}，才能不超支。",
            "Belanja paling banyak {0} sehari untuk {1} hari akan datang supaya kekal dalam had."},
        {"Spending and bills already use up the month's income: pause what can wait.", "支出和账单已用完本月收入：能缓的先缓一缓。",
            "Perbelanjaan dan bil sudah menghabiskan pendapatan bulan ini: tangguhkan apa yang boleh ditunggu."},
        {"Plan", "规划", "Rancang"},
        {"Your everyday spending is above what is safe", "你的日常支出高于安全水平", "Perbelanjaan harian anda melebihi tahap selamat"},
        {"Safe to spend: {0} a day for {1} days. You usually spend {2} a day.", "还能安心花：{1} 天内每天 {0}。你平常每天花 {2}。",
            "Selamat dibelanjakan: {0} sehari untuk {1} hari. Biasanya anda berbelanja {2} sehari."},
        {"At your usual pace you would run short by about {0}.", "按平常的速度，你会短缺约 {0}。",
            "Pada kadar biasa anda akan kekurangan kira-kira {0}."},
        {"Keep each day under {0}.", "每天控制在 {0} 以下。", "Hadkan setiap hari di bawah {0}."},
        {"Planning", "规划", "Perancangan"},
        {"Budgets, savings goals and what-if, worked out from your own spending.", "预算、储蓄目标和假设分析，全部根据你自己的支出计算。",
            "Bajet, matlamat simpanan dan bagaimana-jika, dikira daripada perbelanjaan anda sendiri."},
        {"Smart budgets", "智能预算", "Bajet pintar"},
        {"Over by {0}. Anything more in {1} this month adds to it.", "已超出 {0}。本月在{1}上再花的钱都会继续增加超支。",
            "Melebihi {0}. Apa-apa lagi dalam {1} bulan ini menambahnya."},
        {"At {0} a day it runs out on {1}. To make it last, keep to about {2} a day.", "按每天 {0} 的速度，会在 {1} 用完。想撑到月底，每天控制在约 {2}。",
            "Pada {0} sehari ia habis pada {1}. Untuk bertahan, hadkan kira-kira {2} sehari."},
        {"{0} left: about {1} a day for {2} days.", "剩余 {0}：{2} 天内每天约 {1}。",
            "Baki {0}: kira-kira {1} sehari untuk {2} hari."},
        {"Your usual month: {0}.", "你平常一个月：{0}。", "Bulan biasa anda: {0}."},
        {"No budgets yet. Set one below, or take a suggestion from your own spending.", "还没有预算。可在下方设置，或采用根据你支出给出的建议。",
            "Belum ada bajet. Tetapkan di bawah, atau ambil cadangan daripada perbelanjaan anda."},
        {"Suggested from your last 3 months", "根据近 3 个月的建议", "Cadangan dari 3 bulan lepas"},
        {"You usually spend {0} a month; {1} so far this month.", "你平常每月花 {0}；本月目前 {1}。",
            "Biasanya anda berbelanja {0} sebulan; {1} setakat ini bulan ini."},
        {"Set {0}", "设为 {0}", "Tetapkan {0}"},
        {"Savings goals", "储蓄目标", "Matlamat simpanan"},
        {"{0}% saved", "已存 {0}%", "{0}% disimpan"},
        {"Reached. Well done!", "已达成，做得好！", "Tercapai. Syabas!"},
        {"{0}% saved, {1} to go. No deadline.", "已存 {0}%，还差 {1}。没有截止日期。", "{0}% disimpan, {1} lagi. Tiada tarikh akhir."},
        {"{0} to go by {1}: put aside {2} a month ({3} months).", "{1} 前还差 {0}：每月存 {2}（共 {3} 个月）。",
            "{0} lagi menjelang {1}: simpan {2} sebulan ({3} bulan)."},
        {"This month's part is done.", "本月的部分已完成。", "Bahagian bulan ini sudah selesai."},
        {"Still {0} this month.", "本月还需 {0}。", "Masih {0} bulan ini."},
        {"Put aside", "存入", "Simpan"},
        {"Take out", "取出", "Keluarkan"},
        {"Delete this goal?", "删除这个目标？", "Padam matlamat ini?"},
        {"Delete goal", "删除目标", "Padam matlamat"},
        {"No goals yet. A goal with a deadline tells you how much to put aside each month, and Safe to Spend keeps that money out.", "还没有目标。设定截止日期的目标会告诉你每月该存多少，“还能安心花”也会把这笔钱留出来。",
            "Belum ada matlamat. Matlamat dengan tarikh akhir memberitahu berapa perlu disimpan setiap bulan, dan Selamat Dibelanjakan mengasingkan wang itu."},
        {"Safe to Spend keeps {0} out this month for your goals.", "本月“还能安心花”已为目标留出 {0}。",
            "Selamat Dibelanjakan mengasingkan {0} bulan ini untuk matlamat anda."},
        {"New goal", "新目标", "Matlamat baharu"},
        {"e.g. Laptop", "例如：笔记本电脑", "cth. Komputer riba"},
        {"Target (RM)", "目标金额 (RM)", "Sasaran (RM)"},
        {"Deadline (optional)", "截止日期（可选）", "Tarikh akhir (pilihan)"},
        {"Add goal", "添加目标", "Tambah matlamat"},
        {"What if?", "如果……会怎样？", "Bagaimana jika?"},
        {"See what spending less on one thing would change. Based on your usual month.", "看看在某一项少花一点会带来什么变化。以你平常的一个月为准。",
            "Lihat apa yang berubah jika anda kurang berbelanja pada satu perkara. Berdasarkan bulan biasa anda."},
        {"If I spend less on", "如果我少花在", "Jika saya kurangkan perbelanjaan untuk"},
        {"by", "减少", "sebanyak"},
        {"Show me", "看看结果", "Tunjukkan"},
        {"There is no {0} spending in your last three months or this month, so there is nothing to cut.", "过去三个月和本月都没有{0}支出，所以没有可以减少的。",
            "Tiada perbelanjaan {0} dalam tiga bulan lepas atau bulan ini, jadi tiada apa untuk dikurangkan."},
        {"About {0} a month", "每月约 {0}", "Kira-kira {0} sebulan"},
        {"{0} less on {1}: from {2} to {3} a month, {4} a year.", "{1}少花 {0}：每月从 {2} 降到 {3}，一年省 {4}。",
            "{0} kurang untuk {1}: dari {2} ke {3} sebulan, {4} setahun."},
        {"{0} is your average {1} month over the last three months.", "{0} 是你过去三个月{1}的月平均。",
            "{0} ialah purata bulanan {1} anda dalam tiga bulan lepas."},
        {"{0} is this month's {1} forecast (no earlier months yet).", "{0} 是本月{1}的预测（还没有更早的月份）。",
            "{0} ialah ramalan {1} bulan ini (belum ada bulan sebelumnya)."},
        {"That is enough for the {0} a month your goals need.", "这足够支付目标每月需要的 {0}。",
            "Itu cukup untuk {0} sebulan yang diperlukan matlamat anda."},
        {"That covers {0}% of the {1} a month your goals need.", "这能覆盖目标每月所需 {1} 的 {0}%。",
            "Itu meliputi {0}% daripada {1} sebulan yang diperlukan matlamat anda."},
        {"Saved every month, it would reach your goal {0} in about {1} months.", "每月存下来，大约 {1} 个月就能达成目标“{0}”。",
            "Jika disimpan setiap bulan, matlamat {0} anda tercapai dalam kira-kira {1} bulan."},
        {"That is {0}% of your monthly income.", "相当于你月收入的 {0}%。", "Itu {0}% daripada pendapatan bulanan anda."},
        {"Goal added: {0}", "已添加目标：{0}", "Matlamat ditambah: {0}"},
        {"Taken out of the goal.", "已从目标中取出。", "Dikeluarkan daripada matlamat."},
        {"Put aside for the goal.", "已存入目标。", "Disimpan untuk matlamat."},
        {"Goal deleted.", "目标已删除。", "Matlamat dipadam."},
        {"Money", "资金", "Wang"},
        {"Cash", "现金", "Tunai"},
        {"Bank account", "银行账户", "Akaun bank"},
        {"E-wallet", "电子钱包", "E-dompet"},
        {"Estimated", "估算", "Anggaran"},
        {"Confirmed", "已确认", "Disahkan"},
        {"Your money", "我的资金", "Wang anda"},
        {"See every bank account, e-wallet and your cash in one total. You enter each balance once; payment notifications keep it up to date.", "把所有银行账户、电子钱包和现金合成一个总数。每个余额只需输入一次，之后由付款通知自动更新。",
            "Lihat setiap akaun bank, e-dompet dan tunai anda dalam satu jumlah. Anda masukkan setiap baki sekali; notifikasi pembayaran mengemas kininya."},
        {"Add your accounts", "添加账户", "Tambah akaun anda"},
        {"Estimated from your confirmed balances and the notifications since.", "根据你确认的余额和之后的通知估算。",
            "Dianggar daripada baki yang anda sahkan dan notifikasi sejak itu."},
        {"As you confirmed them.", "与你确认的一致。", "Seperti yang anda sahkan."},
        {"Accounts", "账户", "Akaun"},
        {"Banks, e-wallets and cash in one place.", "银行、电子钱包和现金，一处看全。", "Bank, e-dompet dan tunai di satu tempat."},
        {"See all your money in one place", "一处看全你的所有资金", "Lihat semua wang anda di satu tempat"},
        {"Add each bank account, e-wallet and your cash.", "添加每个银行账户、电子钱包和现金。",
            "Tambah setiap akaun bank, e-dompet dan tunai anda."},
        {"Enter what each one holds today (check the bank or wallet app).", "输入每个账户今天的余额（请查看银行或钱包应用）。",
            "Masukkan baki setiap satu hari ini (semak aplikasi bank atau dompet)."},
        {"Payment notifications then keep the balances up to date, marked Estimated until you check them again.", "之后由付款通知更新余额，在你再次核对前会标为“估算”。",
            "Notifikasi pembayaran kemudian mengemas kini baki, ditanda Anggaran sehingga anda menyemaknya semula."},
        {"Total money", "资金总额", "Jumlah wang"},
        {"Your confirmed balances plus 1 payment notification since.", "你确认的余额，加上之后的 1 条付款通知。",
            "Baki yang anda sahkan dan 1 notifikasi pembayaran sejak itu."},
        {"Your confirmed balances plus {0} payment notifications since.", "你确认的余额，加上之后的 {0} 条付款通知。",
            "Baki yang anda sahkan dan {0} notifikasi pembayaran sejak itu."},
        {"Exactly the balances you confirmed: no notifications since.", "正是你确认的余额：之后没有新通知。",
            "Tepat seperti baki yang anda sahkan: tiada notifikasi sejak itu."},
        {"BelanjaWise can't read your bank's live balance.", "BelanjaWise 无法读取银行的实时余额。",
            "BelanjaWise tidak boleh membaca baki langsung bank anda."},
        {"Where it is", "资金分布", "Di mana ia berada"},
        {"Last 30 days", "近 30 天", "30 hari lepas"},
        {"estimated from your transactions", "根据交易记录估算", "dianggar daripada transaksi anda"},
        {"{0} transfers came from or went to an account you haven't added, so they change the total.", "有 {0} 笔转账来自或转去你未添加的账户，所以会改变总额。",
            "{0} pindahan datang dari atau pergi ke akaun yang belum anda tambah, jadi ia mengubah jumlah."},
        {"1 transfer came from or went to an account you haven't added, so it changes the total.", "有 1 笔转账来自或转去你未添加的账户，所以会改变总额。",
            "1 pindahan datang dari atau pergi ke akaun yang belum anda tambah, jadi ia mengubah jumlah."},
        {"Where your money is", "你的资金在哪里", "Di mana wang anda"},
        {"Total money from {0} to {1}: from {2} to {3} (lowest {4}, highest {5}).", "{0} 至 {1} 的资金总额：从 {2} 到 {3}（最低 {4}，最高 {5}）。",
            "Jumlah wang dari {0} hingga {1}: dari {2} ke {3} (terendah {4}, tertinggi {5})."},
        {"payments you add by hand", "手动添加的付款", "bayaran yang anda tambah sendiri"},
        {"no notifications", "没有通知", "tiada notifikasi"},
        {"Confirmed {0} on {1}, plus 1 notification since.", "{1} 确认为 {0}，之后有 1 条通知。",
            "Disahkan {0} pada {1}, dan 1 notifikasi sejak itu."},
        {"Confirmed {0} on {1}, plus {2} notifications since.", "{1} 确认为 {0}，之后有 {2} 条通知。",
            "Disahkan {0} pada {1}, dan {2} notifikasi sejak itu."},
        {"You confirmed this balance on {0}.", "你在 {0} 确认了这个余额。", "Anda mengesahkan baki ini pada {0}."},
        {"What changed", "变动明细", "Apa yang berubah"},
        {"own-account transfer", "自己账户间转账", "pindahan akaun sendiri"},
        {"from {0}", "来自 {0}", "dari {0}"},
        {"to {0}", "转到 {0}", "ke {0}"},
        {"Update balance", "更新余额", "Kemas kini baki"},
        {"Real balance now (RM)", "当前实际余额 (RM)", "Baki sebenar sekarang (RM)"},
        {"Name", "名称", "Nama"},
        {"Save balance", "保存余额", "Simpan baki"},
        {"Remove this account from Unified Money? Your transactions stay.", "从统一资金总览中移除这个账户？你的交易记录会保留。",
            "Buang akaun ini daripada Wang Bersatu? Transaksi anda kekal."},
        {"Remove account", "移除账户", "Buang akaun"},
        {"Add your first account", "添加第一个账户", "Tambah akaun pertama anda"},
        {"Add an account", "添加账户", "Tambah akaun"},
        {"Your payments come from:", "你的付款来自：", "Bayaran anda datang dari:"},
        {"Add them to follow their balances.", "添加它们即可追踪余额。", "Tambahnya untuk mengikuti baki."},
        {"Where", "存放位置", "Lokasi"},
        {"E-wallets", "电子钱包", "E-dompet"},
        {"Other e-wallet (no notifications)", "其他电子钱包（无通知）", "E-dompet lain (tiada notifikasi)"},
        {"Banks", "银行", "Bank"},
        {"Other bank (no notifications)", "其他银行（无通知）", "Bank lain (tiada notifikasi)"},
        {"Cash in hand", "手头现金", "Tunai di tangan"},
        {"Name (optional)", "名称（可选）", "Nama (pilihan)"},
        {"e.g. Maybank savings", "例如：Maybank 储蓄", "cth. Simpanan Maybank"},
        {"Balance now (RM)", "当前余额 (RM)", "Baki sekarang (RM)"},
        {"Add account", "添加账户", "Tambah akaun"},
        {"Check the amount in your bank or wallet app. Only payments after this moment change it.", "请在银行或钱包应用里核对金额。只有此刻之后的付款会改变它。",
            "Semak jumlah dalam aplikasi bank atau dompet anda. Hanya bayaran selepas saat ini mengubahnya."},
        {"How the balances work", "余额怎么计算", "Cara baki dikira"},
        {"is the amount you entered after checking your bank or wallet app.", "是你核对银行或钱包应用后输入的金额。",
            "ialah jumlah yang anda masukkan selepas menyemak aplikasi bank atau dompet."},
        {"adds the payments, money received and refunds from that app's notifications since then.", "会加上该应用之后通知里的付款、收款和退款。",
            "menambah bayaran, wang diterima dan bayaran balik daripada notifikasi aplikasi itu sejak itu."},
        {"Moving money between your own accounts never changes the total, and when both apps notify, it is counted once.", "在自己的账户之间转钱不会改变总额；两个应用都发通知时，只算一次。",
            "Memindahkan wang antara akaun sendiri tidak mengubah jumlah, dan jika kedua-dua aplikasi memberi notifikasi, ia dikira sekali."},
        {"Payments with a credit card change no balance until you pay the card bill.", "用信用卡付款不会改变余额，直到你还卡账。",
            "Bayaran dengan kad kredit tidak mengubah baki sehingga anda membayar bil kad."},
        {"Deleting a duplicate on the Transactions page fixes the balance too. If an estimate looks wrong, open the account and enter the real balance: the difference is kept in the history.", "在交易记录页删除重复记录，余额也会跟着修正。如果估算看起来不对，打开账户输入实际余额：差额会保存在历史中。",
            "Memadam pendua di halaman Transaksi turut membetulkan baki. Jika anggaran kelihatan salah, buka akaun dan masukkan baki sebenar: perbezaannya disimpan dalam sejarah."},
        {"Balance history", "余额历史", "Sejarah baki"},
        {"When", "时间", "Bila"},
        {"Account", "账户", "Akaun"},
        {"Estimate", "估算", "Anggaran"},
        {"Real", "实际", "Sebenar"},
        {"Difference", "差额", "Perbezaan"},
        {"Added", "已添加", "Ditambah"},
        {"Balance corrected", "余额已校正", "Baki dibetulkan"},
        {"Please choose where the money is.", "请选择资金所在的位置。", "Sila pilih di mana wang itu berada."},
        {"Account added: {0}", "已添加账户：{0}", "Akaun ditambah: {0}"},
        {"Balance confirmed: {0}. The estimate was right.", "余额已确认：{0}。估算是正确的。",
            "Baki disahkan: {0}. Anggaran adalah tepat."},
        {"Balance set to {0}. The estimate was {1} off; the difference is kept in the history.", "余额已设为 {0}。估算相差 {1}，差额已保存在历史中。",
            "Baki ditetapkan kepada {0}. Anggaran tersasar {1}; perbezaannya disimpan dalam sejarah."},
        {"Account removed. Your transactions are unchanged.", "账户已移除，交易记录不受影响。",
            "Akaun dibuang. Transaksi anda tidak berubah."},
        {"Please give the account a name.", "请为账户取个名字。", "Sila beri nama kepada akaun."},
        {"Please keep the account's name to 40 characters.", "账户名称请不要超过 40 个字符。",
            "Sila hadkan nama akaun kepada 40 aksara."},
        {"The balance cannot be below RM0.00.", "余额不能低于 RM0.00。", "Baki tidak boleh kurang daripada RM0.00."},
        {"Choose a bank for a bank account.", "银行账户请选择一家银行。", "Pilih bank untuk akaun bank."},
        {"Choose an e-wallet for an e-wallet account.", "电子钱包账户请选择一个电子钱包。", "Pilih e-dompet untuk akaun e-dompet."},
        {"You already have an account for this app.", "这个应用你已经有账户了。", "Anda sudah mempunyai akaun untuk aplikasi ini."},
        {"You can have up to 12 accounts.", "最多可以有 12 个账户。", "Anda boleh mempunyai sehingga 12 akaun."},
        {"That account does not exist.", "该账户不存在。", "Akaun itu tidak wujud."},
    };

    private static final String[] MONTHS_MS = {
        "Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai", "Ogos", "September", "Oktober", "November", "Disember",
    };
    private static final String[] MONTHS_EN = {
        "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November",
        "December",
    };

    /** True for en, zh and ms. */
    public static boolean isKnown(String lang) {
        for (int i = 0; i < LANGS.length; i++) {
            if (LANGS[i].equals(lang)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The language to use: the one chosen with the switcher (cookie), otherwise the first of ours the
     * browser asks for (Accept-Language, e.g. "zh-CN,zh;q=0.9,en;q=0.8"), otherwise English.
     */
    public static String pick(String cookie, String acceptLanguage) {
        if (isKnown(cookie)) {
            return cookie;
        }
        if (acceptLanguage != null) {
            String[] parts = acceptLanguage.toLowerCase().split(",");
            for (int i = 0; i < parts.length; i++) {
                String code = parts[i].trim();
                int cut = code.indexOf(';');
                code = cut < 0 ? code : code.substring(0, cut);
                cut = code.indexOf('-');
                code = cut < 0 ? code : code.substring(0, cut);
                if (code.equals("zh")) {
                    return ZH;
                }
                if (code.equals("ms") || code.equals("id")) {
                    return MS;
                }
                if (code.equals("en")) {
                    return EN;
                }
            }
        }
        return EN;
    }

    /** The value for the html lang attribute. */
    public static String htmlLang(String lang) {
        return ZH.equals(lang) ? "zh-Hans" : MS.equals(lang) ? "ms" : "en";
    }

    /**
     * The text in this language with {0}, {1}... filled in. Unknown texts stay in English.
     * Two messages from other classes that contain a value are recognised too: an invalid amount
     * ("\"abc\" is not a valid amount. ...") and "Monthly income: &lt;problem&gt;".
     */
    public static String t(String lang, String english, Object... args) {
        if (english == null) {
            return "";
        }
        String text = lookup(lang, english);
        if (text == null) {
            String amountEnd = "\" is not a valid amount. Use a positive number with at most 2 decimals, for example 12.50";
            String incomeStart = "Monthly income: ";
            if (english.startsWith("\"") && english.endsWith(amountEnd) && args.length == 0) {
                String value = english.substring(1, english.length() - amountEnd.length());
                return t(lang, "\"{0}\" is not a valid amount. Use a positive number with at most 2 decimals, for example 12.50",
                        value);
            }
            if (english.startsWith(incomeStart) && args.length == 0) {
                return t(lang, "Monthly income: {0}", t(lang, english.substring(incomeStart.length())));
            }
            text = english;
        }
        return fill(text, args);
    }

    /** A category's name in this language. */
    public static String category(String lang, String code) {
        return t(lang, Category.label(code));
    }

    /** "December 2026", "2026年12月" or "Disember 2026" for a yyyy-MM month. */
    public static String monthName(String lang, String yearMonth) {
        int year = Integer.parseInt(yearMonth.substring(0, 4));
        int month = Integer.parseInt(yearMonth.substring(5, 7));
        if (ZH.equals(lang)) {
            return year + "年" + month + "月";
        }
        return (MS.equals(lang) ? MONTHS_MS : MONTHS_EN)[month - 1] + " " + year;
    }

    /** A short month name for a yyyy-MM month: "Sep", "9月" or "Sep". */
    public static String shortMonth(String lang, String yearMonth) {
        int month = Integer.parseInt(yearMonth.substring(5, 7));
        if (ZH.equals(lang)) {
            return month + "月";
        }
        return (MS.equals(lang) ? MONTHS_MS : MONTHS_EN)[month - 1].substring(0, 3);
    }

    /** A short day and month: "7 Dec", "12月7日" or "7 Dis". */
    public static String dayMonth(String lang, int month, int day) {
        if (ZH.equals(lang)) {
            return month + "月" + day + "日";
        }
        return day + " " + (MS.equals(lang) ? MONTHS_MS : MONTHS_EN)[month - 1].substring(0, 3);
    }

    /** How many texts the table has (for tests). */
    static int size() {
        return TABLE.length;
    }

    /** One row of the table: {English, Chinese, Malay} (for tests). */
    static String[] row(int i) {
        return new String[] {TABLE[i][0], TABLE[i][1], TABLE[i][2]};
    }

    private static String lookup(String lang, String english) {
        int column = ZH.equals(lang) ? 1 : MS.equals(lang) ? 2 : 0;
        for (int i = 0; i < TABLE.length; i++) {
            if (TABLE[i][0].equals(english)) {
                return TABLE[i][column];
            }
        }
        return null;
    }

    private static String fill(String text, Object[] args) {
        String result = text;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
