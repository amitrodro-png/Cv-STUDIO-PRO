package com.example.data.model

import java.util.UUID

object CvPresets {

    fun uid(prefix: String = "el"): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    fun amitEnglishCv(
        id: String = "preset_amit_en",
        pageMode: PageMode = PageMode.SINGLE_PAGE,
        templateId: CvTemplateId = CvTemplateId.SIDEBAR_LEFT,
        themeId: CvThemeId = CvThemeId.NAVY
    ): CvDocument {
        val elements = listOf(
            CvElement(
                id = "photo", pageIndex = 0, type = ElementType.PHOTO,
                title = "Photo", isSidebarSlot = true, zIndex = 5
            ),
            CvElement(
                id = "badge", pageIndex = 0, type = ElementType.BADGE,
                title = "STUDENT CV", isSidebarSlot = true, zIndex = 6,
                textAlign = TextAlignMode.CENTER, isBold = true
            ),
            CvElement(
                id = "contact", pageIndex = 0, type = ElementType.CONTACT,
                title = "Contact Info", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("c"), title = "Phone", detail = "01311616423 (Primary)\n01316473560 (Secondary)"),
                    CvEntry(uid("c"), title = "Email", detail = "amitrodro@gmail.com\nrodropaulamit@gmail.com\narodropaul@gmail.com\nsmartwork62433@gmail.com")
                )
            ),
            CvElement(
                id = "address", pageIndex = 0, type = ElementType.ADDRESS,
                title = "Address", isSidebarSlot = true, zIndex = 4,
                body = "Nurjahan Tea Garden\nPost Office: Patrokhola (3222)\nUpazila: Kamalganj\nDistrict: Moulvibazar, Bangladesh"
            ),
            CvElement(
                id = "profiles", pageIndex = 0, type = ElementType.PROFILES,
                title = "Online Profiles", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("p"), title = "GitHub", detail = "github.com/amitrodro-png/mr-cutplay-app"),
                    CvEntry(uid("p"), title = "Facebook", detail = "facebook.com/profile.php?id=61593703275598")
                )
            ),
            CvElement(
                id = "languages", pageIndex = 1, type = ElementType.LANGUAGES,
                title = "Languages", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("l"), title = "Bengali", subtitle = "Native", progress = 100),
                    CvEntry(uid("l"), title = "English", subtitle = "Intermediate", progress = 70),
                    CvEntry(uid("l"), title = "Hindi", subtitle = "Basic", progress = 45)
                )
            ),
            CvElement(
                id = "soft_skills", pageIndex = 1, type = ElementType.SOFT_SKILLS,
                title = "Soft Skills", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("s"), title = "Communication Skills"),
                    CvEntry(uid("s"), title = "Teamwork & Collaboration"),
                    CvEntry(uid("s"), title = "Time Management"),
                    CvEntry(uid("s"), title = "Creative Problem Solving"),
                    CvEntry(uid("s"), title = "Eagerness to Learn")
                )
            ),
            CvElement(
                id = "personal_info", pageIndex = 1, type = ElementType.PERSONAL_INFO,
                title = "Personal Info", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("pi"), title = "Date of Birth", detail = "05 March 2009"),
                    CvEntry(uid("pi"), title = "Blood Group", detail = "Not specified"),
                    CvEntry(uid("pi"), title = "Nationality", detail = "Bangladeshi"),
                    CvEntry(uid("pi"), title = "Gender", detail = "Male"),
                    CvEntry(uid("pi"), title = "Marital Status", detail = "Single")
                )
            ),
            // MAIN COLUMN
            CvElement(
                id = "header_name", pageIndex = 0, type = ElementType.HEADER_NAME,
                title = "AMIT RUDROPAL",
                subtitle = "HSC Student (Business Studies) • Computer Applications, Digital Marketing & Creative Tech",
                isSidebarSlot = false, zIndex = 5, isBold = true
            ),
            CvElement(
                id = "objective", pageIndex = 0, type = ElementType.OBJECTIVE,
                title = "Career Objective",
                body = "Motivated and tech-savvy Business Studies student seeking academic growth, internships, and entry-level opportunities where I can apply my certified computer office skills, digital marketing knowledge, creative multimedia abilities, and emerging web development skills while continuously learning in a professional environment.",
                isSidebarSlot = false, zIndex = 4, textAlign = TextAlignMode.JUSTIFY
            ),
            CvElement(
                id = "summary", pageIndex = 0, type = ElementType.SUMMARY,
                title = "Professional Profile",
                body = "Dedicated Higher Secondary Certificate (HSC) student at Sreemangal Government College with a strong foundation in Business Studies and certified training in Computer Office Applications (BTEB A+) and Digital Marketing. Passionate about combining business understanding with modern digital tools—including graphic design, photo and video editing, AI productivity tools, and foundational web and app development. Recognized for creativity, adaptability, and a proactive mindset toward learning new technologies.",
                isSidebarSlot = false, zIndex = 4, textAlign = TextAlignMode.JUSTIFY
            ),
            CvElement(
                id = "education", pageIndex = 0, type = ElementType.EDUCATION,
                title = "Education", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(
                        uid("ed"),
                        title = "Higher Secondary Certificate (HSC)",
                        date = "Studying • Exp. 2027",
                        subtitle = "Sreemangal Government College",
                        detail = "Academic Group: Business Studies | Expected Examination Year: 2027"
                    ),
                    CvEntry(
                        uid("ed"),
                        title = "Secondary School Certificate (SSC)",
                        date = "Passed 2025",
                        subtitle = "Syad Riyasat Ali High School",
                        detail = "Successfully completed SSC examination. GPA: 3.39 / 5.00"
                    )
                )
            ),
            CvElement(
                id = "certifications", pageIndex = 0, type = ElementType.CERTIFICATIONS,
                title = "Professional Certifications", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(
                        uid("ce"),
                        title = "National Skill Standard Basic Course Examination, 2025",
                        date = "Issued: 21 Apr 2026",
                        subtitle = "Bangladesh Technical Education Board (BTEB)",
                        detail = "Course: Computer Office Application (360 Hours / 6 Months) • E-Zone IT Institute, Moulvibazar • Exam: Jan 2026 • Result: A+"
                    ),
                    CvEntry(
                        uid("ce"),
                        title = "Professional Digital Marketing Free Course",
                        date = "Issued: 13 Jul 2026",
                        subtitle = "Skyline IT Institute",
                        detail = "Duration: 20 May 2026 – 10 July 2026 • Practical training covering digital marketing strategies and social media outreach."
                    )
                )
            ),
            CvElement(
                id = "tech_skills", pageIndex = 1, type = ElementType.TECH_SKILLS,
                title = "Technical & Professional Skills", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("sk"), title = "Office & Computing", pills = listOf("Basic Computer", "MS Word", "MS Excel", "MS PowerPoint", "Internet & Email")),
                    CvEntry(uid("sk"), title = "Design & Multimedia", pills = listOf("Photo Editing", "Graphic Design", "Video Editing")),
                    CvEntry(uid("sk"), title = "Digital Marketing & AI", pills = listOf("Digital Marketing", "Social Media Mgmt", "AI Tools Usage")),
                    CvEntry(uid("sk"), title = "Web & Technical", pills = listOf("Basic Web Dev", "App Prototyping", "GitHub"))
                )
            ),
            CvElement(
                id = "projects", pageIndex = 1, type = ElementType.PROJECTS,
                title = "Projects & Practical Experience", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("pr"), title = "01. Graphic Design & Social Media Post Design", detail = "Designed clean visual graphics, banners, and engaging social media posts with modern typography and color balance."),
                    CvEntry(uid("pr"), title = "02. Photo & Video Editing Projects", detail = "Completed photo retouching, color adjustments, and short-form video editing projects for digital storytelling."),
                    CvEntry(uid("pr"), title = "03. Creative Projects Using AI Tools", detail = "Explored modern AI tools for content ideation, productivity workflows, visual creation, and learning support."),
                    CvEntry(uid("pr"), title = "04. Digital Marketing Practice", detail = "Applied course concepts to audience targeting, content planning, and digital promotion strategies."),
                    CvEntry(uid("pr"), title = "05. Facebook Page Management", detail = "Practiced managing page layout, post scheduling, consistent visual branding, and engagement."),
                    CvEntry(uid("pr"), title = "06. Website Design & Web Development", detail = "Built foundational web layouts and experimented with responsive structures using basic web technologies."),
                    CvEntry(uid("pr"), title = "07. Personal App & Software Projects", detail = "Worked on self-initiated app concepts including mr-cutplay-app repository on GitHub.")
                )
            ),
            CvElement(
                id = "declaration", pageIndex = 1, type = ElementType.DECLARATION,
                title = "Declaration",
                body = "I hereby declare that all the information stated above is true, accurate, and complete to the best of my knowledge and belief.",
                subtitle = "Place: Moulvibazar, Bangladesh",
                entries = listOf(CvEntry(uid("sg"), title = "Amit RudroPal")),
                isSidebarSlot = false, zIndex = 4
            )
        )

        return CvLayoutEngine.applyTemplate(
            CvDocument(
                id = id,
                title = "Amit Rudropal (EN)",
                templateId = templateId,
                themeId = themeId,
                pageMode = pageMode,
                pageCount = 2,
                marginMm = 4.5f,
                elements = elements
            ),
            templateId,
            pageMode
        )
    }

    fun amitBanglaCv(
        id: String = "preset_amit_bn",
        pageMode: PageMode = PageMode.SINGLE_PAGE,
        templateId: CvTemplateId = CvTemplateId.SIDEBAR_LEFT,
        themeId: CvThemeId = CvThemeId.NAVY
    ): CvDocument {
        val elements = listOf(
            CvElement(id = "photo", pageIndex = 0, type = ElementType.PHOTO, title = "ছবি", isSidebarSlot = true, zIndex = 5),
            CvElement(id = "badge", pageIndex = 0, type = ElementType.BADGE, title = "শিক্ষার্থী জীবনবৃত্তান্ত", isSidebarSlot = true, zIndex = 6, textAlign = TextAlignMode.CENTER, isBold = true),
            CvElement(
                id = "contact", pageIndex = 0, type = ElementType.CONTACT,
                title = "যোগাযোগের তথ্য", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("c"), title = "ফোন", detail = "01311616423 (প্রাথমিক)\n01316473560 (বিকল্প)"),
                    CvEntry(uid("c"), title = "ইমেইল", detail = "amitrodro@gmail.com\nrodropaulamit@gmail.com\narodropaul@gmail.com\nsmartwork62433@gmail.com")
                )
            ),
            CvElement(
                id = "address", pageIndex = 0, type = ElementType.ADDRESS,
                title = "স্থায়ী ঠিকানা", isSidebarSlot = true, zIndex = 4,
                body = "নুরজাহান চা বাগান\nডাকঘর: পাত্রখোলা (৩২২২)\nউপজেলা: কমলগঞ্জ\nজেলা: মৌলভীবাজার, বাংলাদেশ"
            ),
            CvElement(
                id = "profiles", pageIndex = 0, type = ElementType.PROFILES,
                title = "অনলাইন প্রোফাইল", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("p"), title = "GitHub", detail = "github.com/amitrodro-png/mr-cutplay-app"),
                    CvEntry(uid("p"), title = "Facebook", detail = "facebook.com/profile.php?id=61593703275598")
                )
            ),
            CvElement(
                id = "languages", pageIndex = 1, type = ElementType.LANGUAGES,
                title = "ভাষাগত দক্ষতা", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("l"), title = "বাংলা", subtitle = "মাতৃভাষা", progress = 100),
                    CvEntry(uid("l"), title = "ইংরেজি", subtitle = "মধ্যম মান", progress = 70),
                    CvEntry(uid("l"), title = "হিন্দি", subtitle = "প্রাথমিক", progress = 45)
                )
            ),
            CvElement(
                id = "soft_skills", pageIndex = 1, type = ElementType.SOFT_SKILLS,
                title = "সফট স্কিল", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("s"), title = "যোগাযোগ দক্ষতা"),
                    CvEntry(uid("s"), title = "দলগত কাজ ও সহযোগিতা"),
                    CvEntry(uid("s"), title = "সময় ব্যবস্থাপনা"),
                    CvEntry(uid("s"), title = "সৃজনশীল সমস্যা সমাধান"),
                    CvEntry(uid("s"), title = "শেখার আগ্রহ")
                )
            ),
            CvElement(
                id = "personal_info", pageIndex = 1, type = ElementType.PERSONAL_INFO,
                title = "ব্যক্তিগত তথ্য", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("pi"), title = "জন্ম তারিখ", detail = "০৫ মার্চ ২০০৯"),
                    CvEntry(uid("pi"), title = "রক্তের গ্রুপ", detail = "উল্লেখ নেই"),
                    CvEntry(uid("pi"), title = "জাতীয়তা", detail = "বাংলাদেশি"),
                    CvEntry(uid("pi"), title = "লিঙ্গ", detail = "পুরুষ"),
                    CvEntry(uid("pi"), title = "বৈবাহিক অবস্থা", detail = "অবিবাহিত")
                )
            ),
            CvElement(
                id = "header_name", pageIndex = 0, type = ElementType.HEADER_NAME,
                title = "অমিত রুদ্রপাল",
                subtitle = "এইচএসসি শিক্ষার্থী (ব্যবসায় শিক্ষা) • কম্পিউটার অ্যাপ্লিকেশন ও ডিজিটাল মার্কেটিং",
                isSidebarSlot = false, zIndex = 5, isBold = true
            ),
            CvElement(
                id = "objective", pageIndex = 0, type = ElementType.OBJECTIVE,
                title = "ক্যারিয়ার লক্ষ্য",
                body = "ব্যবসায় শিক্ষা বিভাগের একজন আগ্রহী ও প্রযুক্তি-সচেতন শিক্ষার্থী হিসেবে এমন শিক্ষামূলক সুযোগ, ইন্টার্নশিপ বা প্রাথমিক পর্যায়ের কাজের সন্ধানে আছি, যেখানে আমি আমার সার্টিফাইড কম্পিউটার অফিস দক্ষতা, ডিজিটাল মার্কেটিং জ্ঞান, ক্রিয়েটিভ মাল্টিমিডিয়া ও ওয়েব ডেভেলপমেন্টের প্রাথমিক দক্ষতা কাজে লাগিয়ে নতুন কিছু শিখতে ও অবদান রাখতে পারব।",
                isSidebarSlot = false, zIndex = 4, textAlign = TextAlignMode.JUSTIFY
            ),
            CvElement(
                id = "summary", pageIndex = 0, type = ElementType.SUMMARY,
                title = "পেশাগত পরিচিতি",
                body = "শ্রীমঙ্গল সরকারি কলেজের উচ্চ মাধ্যমিক (HSC) পর্যায়ের একজন নিয়মিত শিক্ষার্থী। বাংলাদেশ কারিগরি শিক্ষা বোর্ড (BTEB) থেকে কম্পিউটার অফিস অ্যাপ্লিকেশনে A+ সনদপ্রাপ্ত এবং ডিজিটাল মার্কেটিং বিষয়ে প্রশিক্ষণপ্রাপ্ত। গ্রাফিক্স ডিজাইন, ছবি ও ভিডিও এডিটিং, এআই প্রোডাক্টিভিটি টুলস এবং ওয়েব ও অ্যাপ ডেভেলপমেন্ট নিয়ে কাজ করতে আগ্রহী।",
                isSidebarSlot = false, zIndex = 4, textAlign = TextAlignMode.JUSTIFY
            ),
            CvElement(
                id = "education", pageIndex = 0, type = ElementType.EDUCATION,
                title = "শিক্ষাগত যোগ্যতা", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("ed"), title = "উচ্চ মাধ্যমিক সার্টিফিকেট (HSC)", date = "অধ্যয়নরত • ২০২৭", subtitle = "শ্রীমঙ্গল সরকারি কলেজ", detail = "বিভাগ: ব্যবসায় শিক্ষা | সম্ভাব্য পরীক্ষার বছর: ২০২৭"),
                    CvEntry(uid("ed"), title = "মাধ্যমিক স্কুল সার্টিফিকেট (SSC)", date = "উত্তীর্ণ ২০২৫", subtitle = "সৈয়দ রিয়াসত আলী উচ্চ বিদ্যালয়", detail = "এসএসসি পরীক্ষা সফলভাবে সম্পন্ন। জিপিএ: ৩.৩৯ / ৫.০০")
                )
            ),
            CvElement(
                id = "certifications", pageIndex = 0, type = ElementType.CERTIFICATIONS,
                title = "পেশাদার প্রশিক্ষণ ও সনদপত্র", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("ce"), title = "ন্যাশনাল স্কিল স্ট্যান্ডার্ড বেসিক কোর্স পরীক্ষা, ২০২৫", date = "ইস্যু: ২১ এপ্রিল ২০২৬", subtitle = "বাংলাদেশ কারিগরি শিক্ষা বোর্ড (BTEB)", detail = "কোর্স: কম্পিউটার অফিস অ্যাপ্লিকেশন (৩৬০ ঘণ্টা / ৬ মাস) • ই-জোন আইটি ইনস্টিটিউট, মৌলভীবাজার • ফলাফল: A+"),
                    CvEntry(uid("ce"), title = "প্রফেশনাল ডিজিটাল মার্কেটিং ফ্রি কোর্স", date = "ইস্যু: ১৩ জুলাই ২০২৬", subtitle = "স্কাইলাইন আইটি ইনস্টিটিউট", detail = "প্রশিক্ষণকাল: ২০ মে ২০২৬ – ১০ জুলাই ২০২৬ • সোশ্যাল মিডিয়া আউটরিচের ব্যবহারিক প্রশিক্ষণ।")
                )
            ),
            CvElement(
                id = "tech_skills", pageIndex = 1, type = ElementType.TECH_SKILLS,
                title = "কারিগরি ও পেশাদার দক্ষতা", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("sk"), title = "অফিস ও কম্পিউটার", pills = listOf("বেসিক কম্পিউটার", "MS Word", "MS Excel", "MS PowerPoint", "ইন্টারনেট ও ইমেইল")),
                    CvEntry(uid("sk"), title = "ডিজাইন ও মাল্টিমিডিয়া", pills = listOf("ফটো এডিটিং", "গ্রাফিক্স ডিজাইন", "ভিডিও এডিটিং")),
                    CvEntry(uid("sk"), title = "ডিজিটাল মার্কেটিং ও এআই", pills = listOf("ডিজিটাল মার্কেটিং", "সোশ্যাল মিডিয়া", "AI টুলস")),
                    CvEntry(uid("sk"), title = "ওয়েব ও টেকনিক্যাল", pills = listOf("বেসিক ওয়েব ডেভ", "অ্যাপ প্রোটোটাইপিং", "GitHub"))
                )
            ),
            CvElement(
                id = "projects", pageIndex = 1, type = ElementType.PROJECTS,
                title = "প্রজেক্ট ও ব্যবহারিক অভিজ্ঞতা", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("pr"), title = "০১. গ্রাফিক্স ডিজাইন ও সোশ্যাল মিডিয়া পোস্ট", detail = "আধুনিক টাইপোগ্রাফি ও রঙের ভারসাম্য রেখে ব্যানার ও পোস্ট ডিজাইন।"),
                    CvEntry(uid("pr"), title = "০২. ফটো ও ভিডিও এডিটিং প্রজেক্ট", detail = "ছবির কালার অ্যাডজাস্টমেন্ট, রিটাচিং ও শর্ট ভিডিও এডিটিং।"),
                    CvEntry(uid("pr"), title = "০৩. এআই টুলস ব্যবহার করে সৃজনশীল কাজ", detail = "কনটেন্ট আইডিয়া ও ভিজ্যুয়াল তৈরিতে এআই টুলসের ব্যবহার।"),
                    CvEntry(uid("pr"), title = "০৪. ডিজিটাল মার্কেটিং অনুশীলন", detail = "অডিয়েন্স টার্গেটিং ও ডিজিটাল প্রমোশন অনুশীলন।"),
                    CvEntry(uid("pr"), title = "০৫. ফেসবুক পেজ ম্যানেজমেন্ট", detail = "পেজ লেআউট, পোস্ট শিডিউলিং ও ব্র্যান্ডিং ব্যবস্থাপনা।"),
                    CvEntry(uid("pr"), title = "০৬. ওয়েবসাইট ডিজাইন ও ডেভেলপমেন্ট", detail = "রেসপন্সিভ পেজ লেআউট তৈরি।"),
                    CvEntry(uid("pr"), title = "০৭. ব্যক্তিগত অ্যাপ ও সফটওয়্যার প্রজেক্ট", detail = "GitHub-এ mr-cutplay-app রিপোজিটরি নিয়ে ব্যবহারিক কাজ।")
                )
            ),
            CvElement(
                id = "declaration", pageIndex = 1, type = ElementType.DECLARATION,
                title = "অঙ্গীকারনামা",
                body = "আমি এতদ্বারা ঘোষণা করছি যে, উপরে উল্লিখিত সকল তথ্য আমার জানামতে সম্পূর্ণ সত্য ও নির্ভুল।",
                subtitle = "স্থান: মৌলভীবাজার, বাংলাদেশ",
                entries = listOf(CvEntry(uid("sg"), title = "অমিত রুদ্রপাল")),
                isSidebarSlot = false, zIndex = 4
            )
        )

        return CvLayoutEngine.applyTemplate(
            CvDocument(
                id = id,
                title = "অমিত রুদ্রপাল (BN)",
                templateId = templateId,
                themeId = themeId,
                fontId = CvFontId.HIND,
                pageMode = pageMode,
                pageCount = 2,
                marginMm = 4.5f,
                elements = elements
            ),
            templateId,
            pageMode
        )
    }

    fun ghostGuideCv(id: String = "preset_ghost"): CvDocument {
        val elements = listOf(
            CvElement(id = "photo", pageIndex = 0, type = ElementType.PHOTO, title = "Photo", isSidebarSlot = true, zIndex = 5),
            CvElement(id = "badge", pageIndex = 0, type = ElementType.BADGE, title = "YOUR ROLE / CV", isSidebarSlot = true, zIndex = 6, textAlign = TextAlignMode.CENTER, isBold = true),
            CvElement(
                id = "contact", pageIndex = 0, type = ElementType.CONTACT,
                title = "Contact / যোগাযোগ", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("c"), title = "Phone", detail = "+880 1XXX-XXXXXX"),
                    CvEntry(uid("c"), title = "Email", detail = "yourname@gmail.com")
                )
            ),
            CvElement(id = "address", pageIndex = 0, type = ElementType.ADDRESS, title = "Address / ঠিকানা", isSidebarSlot = true, zIndex = 4, body = "Village / Road, Post Office\nUpazila, District, Bangladesh"),
            CvElement(
                id = "profiles", pageIndex = 0, type = ElementType.PROFILES,
                title = "Links / লিংক", isSidebarSlot = true, zIndex = 4,
                entries = listOf(CvEntry(uid("p"), title = "Portfolio", detail = "github.com/username"))
            ),
            CvElement(
                id = "languages", pageIndex = 1, type = ElementType.LANGUAGES,
                title = "Languages / ভাষা", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("l"), title = "বাংলা / Bengali", subtitle = "Native", progress = 100),
                    CvEntry(uid("l"), title = "English", subtitle = "Good", progress = 75)
                )
            ),
            CvElement(
                id = "soft_skills", pageIndex = 1, type = ElementType.SOFT_SKILLS,
                title = "Soft Skills / গুণাবলি", isSidebarSlot = true, zIndex = 4,
                entries = listOf(CvEntry(uid("s"), title = "Communication"), CvEntry(uid("s"), title = "Teamwork"))
            ),
            CvElement(
                id = "personal_info", pageIndex = 1, type = ElementType.PERSONAL_INFO,
                title = "Personal Info / ব্যক্তিগত তথ্য", isSidebarSlot = true, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("pi"), title = "Date of Birth", detail = "DD Month YYYY"),
                    CvEntry(uid("pi"), title = "Blood Group", detail = "O+ / A+ / B+"),
                    CvEntry(uid("pi"), title = "Nationality", detail = "Bangladeshi")
                )
            ),
            CvElement(id = "header_name", pageIndex = 0, type = ElementType.HEADER_NAME, title = "YOUR FULL NAME", subtitle = "আপনার পেশা বা পদবি • Key Specialty", isSidebarSlot = false, zIndex = 5, isBold = true),
            CvElement(id = "objective", pageIndex = 0, type = ElementType.OBJECTIVE, title = "Objective / লক্ষ্য", body = "Write your short career objective here / আপনার ক্যারিয়ার লক্ষ্য এখানে লিখুন।", isSidebarSlot = false, zIndex = 4),
            CvElement(id = "summary", pageIndex = 0, type = ElementType.SUMMARY, title = "Profile / পরিচিতি", body = "Write 2-3 lines summarizing your strengths and experience.", isSidebarSlot = false, zIndex = 4),
            CvElement(
                id = "education", pageIndex = 0, type = ElementType.EDUCATION,
                title = "Education / শিক্ষাগত যোগ্যতা", isSidebarSlot = false, zIndex = 4,
                entries = listOf(CvEntry(uid("ed"), title = "Degree / Exam Name", date = "Year", subtitle = "School / College / University", detail = "GPA / CGPA / Subject"))
            ),
            CvElement(
                id = "certifications", pageIndex = 0, type = ElementType.CERTIFICATIONS,
                title = "Certifications / প্রশিক্ষণ", isSidebarSlot = false, zIndex = 4,
                entries = listOf(CvEntry(uid("ce"), title = "Certificate Title", date = "Year", subtitle = "Institute Name", detail = "Duration & Result"))
            ),
            CvElement(
                id = "tech_skills", pageIndex = 1, type = ElementType.TECH_SKILLS,
                title = "Skills / দক্ষতা", isSidebarSlot = false, zIndex = 4,
                entries = listOf(
                    CvEntry(uid("sk"), title = "Office", pills = listOf("MS Word", "Excel", "PowerPoint")),
                    CvEntry(uid("sk"), title = "Design / Tech", pills = listOf("Skill 1", "Skill 2"))
                )
            ),
            CvElement(
                id = "projects", pageIndex = 1, type = ElementType.PROJECTS,
                title = "Projects / প্রজেক্ট", isSidebarSlot = false, zIndex = 4,
                entries = listOf(CvEntry(uid("pr"), title = "Project Name", detail = "Short description of what you built or achieved."))
            ),
            CvElement(
                id = "declaration", pageIndex = 1, type = ElementType.DECLARATION,
                title = "Declaration / অঙ্গীকারনামা",
                body = "I hereby declare that all information stated above is true and complete.",
                subtitle = "Place & Date",
                entries = listOf(CvEntry(uid("sg"), title = "Your Signature")),
                isSidebarSlot = false, zIndex = 4
            )
        )
        return CvLayoutEngine.applyTemplate(
            CvDocument(
                id = id,
                title = "New Blank Guide CV",
                templateId = CvTemplateId.SIDEBAR_LEFT,
                themeId = CvThemeId.TEAL,
                pageMode = PageMode.SINGLE_PAGE,
                elements = elements
            ),
            CvTemplateId.SIDEBAR_LEFT,
            PageMode.SINGLE_PAGE
        )
    }
}
