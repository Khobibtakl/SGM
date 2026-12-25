package com.example.model

enum class ItemStatus(
    val code: String,
    val titleEn: String,
    val titlePs: String,
    val titleFa: String
) {
    ITEM_RETURNED(
        "ITEM_RETURNED",
        "Item Returned",
        "توکی بیرته راکړل شو",
        "کالا برگشت داده شد"
    ),
    PAYMENT_RECEIVED(
        "PAYMENT_RECEIVED",
        "Payment Received",
        "پیسې ترلاسه شوې",
        "وجه دریافت شد"
    ),
    ISSUE_PROBLEM(
        "ISSUE_PROBLEM",
        "Issue / Problem",
        "ستونزه / مشکل",
        "مشکل دار / نقض"
    ),
    NOT_FOUND(
        "NOT_FOUND",
        "Not Found",
        "پیدا نشو",
        "یافت نشد"
    ),
    PENDING_FIFTH(
        "PENDING_FIFTH",
        "Fifth Status (Under Review)",
        "پنځم حالت (په تمه)",
        "حالت پنجم (در حال بررسی)"
    ),
    DID_NOT_WORK(
        "DID_NOT_WORK",
        "Did Not Work",
        "کار ونکړ",
        "کار نکرد"
    );

    fun getTitle(lang: AppLanguage): String {
        return when (lang) {
            AppLanguage.PASHTO -> titlePs
            AppLanguage.DARI -> titleFa
            AppLanguage.ENGLISH -> titleEn
        }
    }

    companion object {
        fun fromCode(code: String): ItemStatus? {
            return entries.firstOrNull { it.code == code }
        }
    }
}
