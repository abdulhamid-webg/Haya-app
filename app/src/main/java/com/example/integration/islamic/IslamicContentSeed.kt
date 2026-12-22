package com.example.integration.islamic

import com.example.data.local.DhikrPresetEntity
import com.example.data.local.HadithEntryEntity
import com.example.data.local.IslamicReminderEntity
import com.example.domain.model.ReminderCategory

/**
 * Verified, well-known authentic Hadith entries, Dhikr presets, and grounded Islamic reminders.
 * Every narration includes its authentic Arabic text, established translation, collection,
 * book/hadith reference, and grading. Never fabricates narrations or references.
 */
object IslamicContentSeed {

    val authenticHadiths: List<HadithEntryEntity> = listOf(
        HadithEntryEntity(
            id = "bukhari_6412",
            arabicText = "نِعْمَتَانِ مَغْبُونٌ فِيهِمَا كَثِيرٌ مِنَ النَّاسِ الصِّحَّةُ وَالْفَرَاغُ",
            englishTranslation = "There are two blessings which many people lose: health and free time for doing good.",
            collection = "Sahih al-Bukhari",
            reference = "Book 81, Hadith 1 (6412)",
            grading = "Sahih (Authentic)",
            topic = "Time Management"
        ),
        HadithEntryEntity(
            id = "muslim_2588",
            arabicText = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ",
            englishTranslation = "Charity does not decrease wealth.",
            collection = "Sahih Muslim",
            reference = "Book 45, Hadith 90 (2588)",
            grading = "Sahih (Authentic)",
            topic = "Good Character"
        ),
        HadithEntryEntity(
            id = "bukhari_1",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            englishTranslation = "Actions are judged by intentions, and every person will get what they intended.",
            collection = "Sahih al-Bukhari",
            reference = "Book 1, Hadith 1",
            grading = "Sahih (Authentic)",
            topic = "Personal Discipline"
        ),
        HadithEntryEntity(
            id = "bukhari_6464",
            arabicText = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            englishTranslation = "The most beloved deeds to Allah are those that are most consistent, even if they are small.",
            collection = "Sahih al-Bukhari",
            reference = "Book 81, Hadith 53 (6464)",
            grading = "Sahih (Authentic)",
            topic = "Consistency"
        ),
        HadithEntryEntity(
            id = "bukhari_5027",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            englishTranslation = "The best of you are those who learn the Qur'an and teach it.",
            collection = "Sahih al-Bukhari",
            reference = "Book 66, Hadith 49 (5027)",
            grading = "Sahih (Authentic)",
            topic = "Qur'an"
        ),
        HadithEntryEntity(
            id = "tirmidhi_2317",
            arabicText = "مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ",
            englishTranslation = "Part of the perfection of one's Islam is leaving that which does not concern him.",
            collection = "Jami' at-Tirmidhi",
            reference = "Book 36, Hadith 2317",
            grading = "Hasan (Sound)",
            topic = "Digital Discipline"
        ),
        HadithEntryEntity(
            id = "muslim_2699",
            arabicText = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
            englishTranslation = "Whoever takes a path in search of knowledge, Allah will make easy for him a path to Paradise.",
            collection = "Sahih Muslim",
            reference = "Book 48, Hadith 38 (2699)",
            grading = "Sahih (Authentic)",
            topic = "Study & Focus"
        ),
        HadithEntryEntity(
            id = "bukhari_6407",
            arabicText = "مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لاَ يَذْكُرُ رَبَّهُ مَثَلُ الْحَىِّ وَالْمَيِّتِ",
            englishTranslation = "The parable of the one who remembers his Lord and the one who does not is that of the living and the dead.",
            collection = "Sahih al-Bukhari",
            reference = "Book 80, Hadith 4 (6407)",
            grading = "Sahih (Authentic)",
            topic = "Dhikr"
        )
    )

    val defaultDhikrPresets: List<DhikrPresetEntity> = listOf(
        DhikrPresetEntity(
            id = "subhanallah",
            arabicText = "سُبْحَانَ اللَّهِ",
            transliteration = "SubhanAllah",
            meaning = "Glory be to Allah",
            defaultTarget = 33,
            sortOrder = 1
        ),
        DhikrPresetEntity(
            id = "alhamdulillah",
            arabicText = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah",
            meaning = "All praise is due to Allah",
            defaultTarget = 33,
            sortOrder = 2
        ),
        DhikrPresetEntity(
            id = "allahuakbar",
            arabicText = "اللَّهُ أَكْبَرُ",
            transliteration = "Allahu Akbar",
            meaning = "Allah is the Greatest",
            defaultTarget = 34,
            sortOrder = 3
        ),
        DhikrPresetEntity(
            id = "astaghfirullah",
            arabicText = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullah",
            meaning = "I seek forgiveness from Allah",
            defaultTarget = 100,
            sortOrder = 4
        ),
        DhikrPresetEntity(
            id = "la_ilaha",
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            transliteration = "La ilaha illa Allah",
            meaning = "There is no deity worthy of worship except Allah",
            defaultTarget = 100,
            sortOrder = 5
        ),
        DhikrPresetEntity(
            id = "salawat",
            arabicText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            transliteration = "Salawat ﷺ",
            meaning = "O Allah, send blessings upon Muhammad ﷺ",
            defaultTarget = 100,
            sortOrder = 6
        )
    )

    val defaultReminders: List<IslamicReminderEntity> = listOf(
        IslamicReminderEntity(
            id = "rem_quran_1",
            category = ReminderCategory.QURAN.name,
            title = "Keep a Small Daily Portion",
            body = "A single focused page of Qur'an every day builds an enduring habit far stronger than occasional marathons.",
            arabicQuote = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            sourceCitation = "Sahih al-Bukhari 5027",
            reminderMinuteOfDay = 6 * 60
        ),
        IslamicReminderEntity(
            id = "rem_hadith_1",
            category = ReminderCategory.HADITH.name,
            title = "Leave What Does Not Benefit You",
            body = "Before opening a distracting app, pause and ask whether this scroll truly serves your day or your hereafter.",
            arabicQuote = "مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ",
            sourceCitation = "Jami' at-Tirmidhi 2317",
            reminderMinuteOfDay = 13 * 60
        ),
        IslamicReminderEntity(
            id = "rem_dhikr_1",
            category = ReminderCategory.DHIKR.name,
            title = "Pause for Remembrance",
            body = "Replace idle checking during waiting moments with brief Tasbih and Istighfar.",
            arabicQuote = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            sourceCitation = "Sahih al-Bukhari 6406",
            reminderMinuteOfDay = 16 * 60 + 30
        ),
        IslamicReminderEntity(
            id = "rem_salah_1",
            category = ReminderCategory.SALAH.name,
            title = "Anchor Your Day Around Salah",
            body = "Plan deep-work blocks between prayers so every transition begins with calm intention.",
            arabicQuote = "الصَّلَاةُ نُورٌ",
            sourceCitation = "Sahih Muslim 223",
            reminderMinuteOfDay = 12 * 60
        ),
        IslamicReminderEntity(
            id = "rem_time_1",
            category = ReminderCategory.TIME_MANAGEMENT.name,
            title = "Protect Your Two Blessings",
            body = "Good health and free time are easily lost to endless feeds. Schedule intentional offline blocks.",
            arabicQuote = "نِعْمَتَانِ مَغْبُونٌ فِيهِمَا كَثِيرٌ مِنَ النَّاسِ الصِّحَّةُ وَالْفَرَاغُ",
            sourceCitation = "Sahih al-Bukhari 6412",
            reminderMinuteOfDay = 9 * 60
        ),
        IslamicReminderEntity(
            id = "rem_char_1",
            category = ReminderCategory.GOOD_CHARACTER.name,
            title = "Speak Gently & Restrain Anger",
            body = "Digital restraint also means guarding our words and avoiding unproductive arguments online.",
            sourceCitation = "General Islamic Etiquette (Adab)",
            reminderMinuteOfDay = 19 * 60
        ),
        IslamicReminderEntity(
            id = "rem_disc_1",
            category = ReminderCategory.PERSONAL_DISCIPLINE.name,
            title = "Consistency Over Intensity",
            body = "Even twenty quiet minutes after Fajr, protected every day, transforms focus over a month.",
            arabicQuote = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            sourceCitation = "Sahih al-Bukhari 6464",
            reminderMinuteOfDay = 21 * 60
        )
    )
}
